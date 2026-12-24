package com.hiddenvision.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Navy = Color(0xFF14233B)
private val Blue = Color(0xFF2563EB)
private val Pale = Color(0xFFF4F7FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Pale)) {
                HiddenVisionHome()
            }
        }
    }
}

@Composable
private fun HiddenVisionHome() {
    var status by remember { mutableStateOf("No imaging device connected") }
    Scaffold(containerColor = Pale) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("HIDDENVISION AI", color = Blue, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("See the evidence. Not guesses.", color = Navy, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Closed-container dice imaging companion")
            }
            item {
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Scanner connection", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(status, color = Blue)
                        Button(onClick = { status = "Demo only — connect a validated imaging device to scan." }) {
                            Text("Start scan session")
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F0FF))) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Important", fontWeight = FontWeight.Bold, color = Navy)
                        Text("A phone camera cannot see through an opaque box. This starter does not detect hidden dice. Real scans require compatible external imaging hardware and validated reconstruction.")
                    }
                }
            }
            item {
                Text("Planned pipeline", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("External scanner → scan data → reconstruction → dice localization → face-orientation analysis → visual result with confidence.")
            }
        }
    }
}
