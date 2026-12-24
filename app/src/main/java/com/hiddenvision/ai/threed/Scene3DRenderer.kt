package com.hiddenvision.ai.threed

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.hiddenvision.ai.core.model.Scene3DData
import com.hiddenvision.ai.core.model.Scene3DObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Real OpenGL ES 2.0 renderer for visualizing point clouds derived from captured frames
 * and estimated 3D wireframe bounding volumes for detected objects / dice.
 */
class Scene3DRenderer : GLSurfaceView.Renderer {

    @Volatile var yawDeg: Float = -22f
    @Volatile var pitchDeg: Float = 18f
    @Volatile var zoomDistance: Float = 4.0f
    @Volatile var panX: Float = 0f
    @Volatile var panY: Float = 0f

    @Volatile var showPoints: Boolean = true
    @Volatile var showObjects: Boolean = true
    @Volatile var showGrid: Boolean = true
    @Volatile var selectedObjectId: String? = null

    @Volatile private var sceneData: Scene3DData? = null
    @Volatile private var dirtyBuffers: Boolean = false

    private var programHandle = 0
    private var mvpHandle = 0
    private var posHandle = 0
    private var colorHandle = 0
    private var pointSizeHandle = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var pointPosBuffer: FloatBuffer? = null
    private var pointColorBuffer: FloatBuffer? = null
    private var pointCount: Int = 0

    private var gridPosBuffer: FloatBuffer? = null
    private var gridColorBuffer: FloatBuffer? = null
    private var gridVertexCount: Int = 0

    private val vertexShaderCode = """
        uniform mat4 uMVPMatrix;
        uniform float uPointSize;
        attribute vec4 aPosition;
        attribute vec4 aColor;
        varying vec4 vColor;
        void main() {
            gl_Position = uMVPMatrix * aPosition;
            gl_PointSize = uPointSize;
            vColor = aColor;
        }
    """.trimIndent()

    private val fragmentShaderCode = """
        precision mediump float;
        varying vec4 vColor;
        void main() {
            gl_FragColor = vColor;
        }
    """.trimIndent()

    fun updateScene(data: Scene3DData?) {
        sceneData = data
        dirtyBuffers = true
    }

    fun resetCamera() {
        yawDeg = -22f
        pitchDeg = 18f
        zoomDistance = 4.0f
        panX = 0f
        panY = 0f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.027f, 0.051f, 0.102f, 1.0f) // Deep Navy #070D1A
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexShaderCode)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderCode)
        programHandle = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vShader)
            GLES20.glAttachShader(it, fShader)
            GLES20.glLinkProgram(it)
        }
        mvpHandle = GLES20.glGetUniformLocation(programHandle, "uMVPMatrix")
        pointSizeHandle = GLES20.glGetUniformLocation(programHandle, "uPointSize")
        posHandle = GLES20.glGetAttribLocation(programHandle, "aPosition")
        colorHandle = GLES20.glGetAttribLocation(programHandle, "aColor")

        buildReferenceGrid()
        dirtyBuffers = true
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 48f, aspect, 0.2f, 30f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (dirtyBuffers) {
            rebuildPointBuffers()
            dirtyBuffers = false
        }

        val clampedZoom = zoomDistance.coerceIn(1.4f, 10f)
        val radYaw = Math.toRadians(yawDeg.toDouble())
        val radPitch = Math.toRadians(pitchDeg.coerceIn(-75f, 75f).toDouble())
        val eyeX = (clampedZoom * Math.cos(radPitch) * Math.sin(radYaw)).toFloat() + panX
        val eyeY = (clampedZoom * Math.sin(radPitch)).toFloat() + panY
        val eyeZ = (clampedZoom * Math.cos(radPitch) * Math.cos(radYaw)).toFloat()

        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX, eyeY, eyeZ,
            panX, panY, 0f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(programHandle)
        GLES20.glUniformMatrix4fv(mvpHandle, 1, false, mvpMatrix, 0)

        if (showGrid && gridPosBuffer != null && gridColorBuffer != null) {
            drawVertexArray(gridPosBuffer!!, gridColorBuffer!!, gridVertexCount, GLES20.GL_LINES, 1f)
        }

        if (showPoints && pointCount > 0 && pointPosBuffer != null && pointColorBuffer != null) {
            drawVertexArray(pointPosBuffer!!, pointColorBuffer!!, pointCount, GLES20.GL_POINTS, 6.5f)
        }

        if (showObjects) {
            sceneData?.objects?.forEach { obj ->
                val isSelected = obj.id == selectedObjectId
                drawWireBox(obj, isSelected)
            }
        }
    }

    private fun drawVertexArray(
        pos: FloatBuffer,
        colors: FloatBuffer,
        count: Int,
        mode: Int,
        pointSize: Float
    ) {
        GLES20.glUniform1f(pointSizeHandle, pointSize)
        pos.position(0)
        colors.position(0)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 0, pos)
        GLES20.glEnableVertexAttribArray(colorHandle)
        GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 0, colors)
        GLES20.glDrawArrays(mode, 0, count)
        GLES20.glDisableVertexAttribArray(posHandle)
        GLES20.glDisableVertexAttribArray(colorHandle)
    }

    private fun drawWireBox(obj: Scene3DObject, selected: Boolean) {
        val hw = obj.width / 2f
        val hh = obj.height / 2f
        val hd = obj.depth / 2f
        val cx = obj.centerX
        val cy = obj.centerY
        val cz = obj.centerZ

        val x0 = cx - hw; val x1 = cx + hw
        val y0 = cy - hh; val y1 = cy + hh
        val z0 = cz - hd; val z1 = cz + hd

        val verts = floatArrayOf(
            // Front face
            x0, y0, z1, x1, y0, z1,  x1, y0, z1, x1, y1, z1,
            x1, y1, z1, x0, y1, z1,  x0, y1, z1, x0, y0, z1,
            // Back face
            x0, y0, z0, x1, y0, z0,  x1, y0, z0, x1, y1, z0,
            x1, y1, z0, x0, y1, z0,  x0, y1, z0, x0, y0, z0,
            // Connectors
            x0, y0, z0, x0, y0, z1,  x1, y0, z0, x1, y0, z1,
            x1, y1, z0, x1, y1, z1,  x0, y1, z0, x0, y1, z1
        )
        val (r, g, b, a) = when {
            selected -> floatArrayOf(0.0f, 0.90f, 1.0f, 1.0f)
            obj.isDice -> floatArrayOf(0.06f, 0.73f, 0.51f, 0.95f)
            else -> floatArrayOf(0.18f, 0.53f, 1.0f, 0.9f)
        }
        val colorArr = FloatArray(24 * 4)
        for (i in 0 until 24) {
            colorArr[i * 4] = r
            colorArr[i * 4 + 1] = g
            colorArr[i * 4 + 2] = b
            colorArr[i * 4 + 3] = a
        }
        drawVertexArray(toFloatBuffer(verts), toFloatBuffer(colorArr), 24, GLES20.GL_LINES, 1f)
    }

    private fun buildReferenceGrid() {
        val lines = mutableListOf<Float>()
        val colors = mutableListOf<Float>()
        val half = 1.6f
        val steps = 8
        val step = (half * 2f) / steps
        val y = -0.9f
        for (i in 0..steps) {
            val v = -half + i * step
            // X-parallel line
            lines.addAll(listOf(-half, y, v, half, y, v))
            colors.addAll(listOf(0.12f, 0.25f, 0.45f, 0.5f, 0.12f, 0.25f, 0.45f, 0.5f))
            // Z-parallel line
            lines.addAll(listOf(v, y, -half, v, y, half))
            colors.addAll(listOf(0.12f, 0.25f, 0.45f, 0.5f, 0.12f, 0.25f, 0.45f, 0.5f))
        }
        // Origin axes
        lines.addAll(listOf(0f, y, 0f, 0.8f, y, 0f))
        colors.addAll(listOf(1f, 0.3f, 0.35f, 0.9f, 1f, 0.3f, 0.35f, 0.9f))
        lines.addAll(listOf(0f, y, 0f, 0f, y + 0.8f, 0f))
        colors.addAll(listOf(0.1f, 0.9f, 0.55f, 0.9f, 0.1f, 0.9f, 0.55f, 0.9f))
        lines.addAll(listOf(0f, y, 0f, 0f, y, 0.8f))
        colors.addAll(listOf(0.2f, 0.65f, 1f, 0.9f, 0.2f, 0.65f, 1f, 0.9f))

        gridPosBuffer = toFloatBuffer(lines.toFloatArray())
        gridColorBuffer = toFloatBuffer(colors.toFloatArray())
        gridVertexCount = lines.size / 3
    }

    private fun rebuildPointBuffers() {
        val pts = sceneData?.points.orEmpty()
        pointCount = pts.size
        if (pts.isEmpty()) {
            pointPosBuffer = null
            pointColorBuffer = null
            return
        }
        val pos = FloatArray(pts.size * 3)
        val col = FloatArray(pts.size * 4)
        pts.forEachIndexed { idx, p ->
            pos[idx * 3] = p.x
            pos[idx * 3 + 1] = p.y
            pos[idx * 3 + 2] = p.z
            col[idx * 4] = p.r
            col[idx * 4 + 1] = p.g
            col[idx * 4 + 2] = p.b
            col[idx * 4 + 3] = 0.92f
        }
        pointPosBuffer = toFloatBuffer(pos)
        pointColorBuffer = toFloatBuffer(col)
    }

    private fun compileShader(type: Int, code: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, code)
            GLES20.glCompileShader(shader)
        }
    }

    private fun toFloatBuffer(data: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
    }
}
