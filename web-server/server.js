const express = require('express');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const app = express();
const PORT = process.env.PORT || 3000;
const DATA_DIR = path.join(__dirname, 'data');
const DATA_FILE = path.join(DATA_DIR, 'scans.json');

if (!fs.existsSync(DATA_DIR)) {
  fs.mkdirSync(DATA_DIR, { recursive: true });
}

function loadScans() {
  try {
    if (!fs.existsSync(DATA_FILE)) return [];
    const raw = fs.readFileSync(DATA_FILE, 'utf8');
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function saveScans(scans) {
  fs.writeFileSync(DATA_FILE, JSON.stringify(scans.slice(0, 200), null, 2));
}

app.use(express.json({ limit: '6mb' }));
app.use(express.static(path.join(__dirname, 'public')));

app.get('/api/health', (_req, res) => {
  res.json({
    status: 'ok',
    service: 'HiddenVision AI Companion Server',
    version: '1.0.0',
    timestamp: new Date().toISOString()
  });
});

app.get('/api/metrics', (_req, res) => {
  const scans = loadScans();
  const objectsDetected = scans.reduce((acc, s) => acc + (Array.isArray(s.objects) ? s.objects.length : 0), 0);
  const diceRecognized = scans.reduce(
    (acc, s) => acc + (Array.isArray(s.diceResults) ? s.diceResults.filter(d => d.value !== null && d.value !== undefined).length : 0),
    0
  );
  const successfulScans = scans.filter(
    s => s.capabilityState === 'VISIBLE_OBJECT_DETECTED' || s.capabilityState === 'TRANSPARENT_OBJECT_ANALYSIS'
  ).length;
  res.json({
    totalScans: scans.length,
    objectsDetected,
    diceRecognized,
    successfulScans
  });
});

app.get('/api/scans', (_req, res) => {
  res.json(loadScans());
});

app.get('/api/scans/:id', (req, res) => {
  const scan = loadScans().find(s => s.id === req.params.id);
  if (!scan) return res.status(404).json({ error: 'Scan not found' });
  res.json(scan);
});

app.post('/api/scans', (req, res) => {
  const body = req.body || {};
  const mode = String(body.mode || 'LIVE_CAMERA');
  const isClosedBox = mode === 'CLOSED_BOX_RESEARCH';

  // Enforce strict optical honesty server-side as well
  const capabilityState = isClosedBox
    ? 'UNSUPPORTED_SCANNING_METHOD'
    : String(body.capabilityState || 'INSUFFICIENT_VISUAL_EVIDENCE');

  const record = {
    id: crypto.randomUUID(),
    title: String(body.title || `${mode.replace(/_/g, ' ')} Scan`).slice(0, 120),
    mode,
    capabilityState,
    timestampMs: Date.now(),
    processingTimeMs: Number(body.processingTimeMs) || 1,
    quality: body.quality || {
      width: 0, height: 0, sharpnessScore: 0, brightnessScore: 0, contrastScore: 0, overallScore: 0, isAcceptable: false, issues: []
    },
    objects: isClosedBox ? [] : (Array.isArray(body.objects) ? body.objects.slice(0, 20) : []),
    diceResults: isClosedBox ? [] : (Array.isArray(body.diceResults) ? body.diceResults.slice(0, 20) : []),
    transparentMetrics: body.transparentMetrics || null,
    closedBoxObservation: isClosedBox ? (body.closedBoxObservation || {}) : null,
    warnings: isClosedBox
      ? ['An ordinary smartphone camera cannot image objects through an opaque closed box.']
      : (Array.isArray(body.warnings) ? body.warnings.slice(0, 20) : []),
    summary: isClosedBox
      ? 'An ordinary smartphone camera cannot image objects through an opaque closed box.'
      : String(body.summary || 'Scan recorded.').slice(0, 400)
  };

  const scans = loadScans();
  scans.unshift(record);
  saveScans(scans);
  res.status(201).json(record);
});

app.delete('/api/scans/:id', (req, res) => {
  const scans = loadScans();
  const next = scans.filter(s => s.id !== req.params.id);
  if (next.length === scans.length) return res.status(404).json({ error: 'Scan not found' });
  saveScans(next);
  res.json({ deleted: req.params.id });
});

app.delete('/api/scans', (_req, res) => {
  saveScans([]);
  res.json({ cleared: true });
});

app.get('/api/apk-info', (_req, res) => {
  res.json({
    appName: 'HiddenVision AI (Android)',
    version: '1.0.0',
    repository: 'https://github.com/gopalakrishnaeerothu-sudo/HiddenVisionAI',
    latestCommit: '08f2b33156ad7204e98b894e28e915d1c9f089af',
    minSdk: 26,
    targetSdk: 35,
    buildCommand: './gradlew assembleDebug'
  });
});

app.get('*', (_req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'index.html'));
});

app.listen(PORT, '0.0.0.0', () => {
  console.log(`HiddenVision AI companion server listening on port ${PORT}`);
});
