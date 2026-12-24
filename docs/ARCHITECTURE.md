# System architecture

## Product goal
HiddenVision AI is an Android companion for a separately engineered imaging system. The intended experiment is to reconstruct dice inside a closed, opaque container and display each die and its upward-facing number when captured evidence supports that conclusion.

## Critical physical constraint
A phone camera, microphone, accelerometer, gyroscope, or ordinary machine-learning model cannot directly observe the interior of an opaque container. Software cannot recover information that the sensor never captured. The Android app is the controller, transport client, and visualization layer; it is not the penetrating sensor.

## Proposed data flow
1. A compatible, professionally engineered imaging device acquires calibrated measurements.
2. A device adapter transfers raw scan data and calibration metadata to the Android app or a trusted reconstruction service.
3. Reconstruction produces a volume or multi-view representation.
4. Computer vision segments dice, estimates each die pose, and evaluates the face normal and pip pattern.
5. A result is returned with per-die number, confidence, evidence overlay, and quality flags.
6. The app shows an inconclusive state when data cannot establish the top face.

## Interfaces to implement
- ImagingDevice: connection state, capability discovery, start/stop acquisition, progress, and disconnect handling.
- ScanPayload: immutable scan identifier, sensor type, calibration identifier, timestamps, dimensions, encoding, and integrity checksum.
- ReconstructionResult: volume or projection references, geometry, coordinate frame, and quality metrics.
- DiceDetection: object bounds/pose, face candidates, selected top face, confidence, and evidence references.

## Key engineering decisions
- Keep hardware-specific protocols behind adapters.
- Do not hardcode a sensor type before feasibility tests select it.
- Keep scan data encrypted at rest and in transit.
- Make raw-data retention configurable and explicit.
- Separate measured evidence from model inference.
- Never convert low-confidence guesses into definite dice values.

## Validation gates
- Demonstrate visibility of all dice in the intended container geometry.
- Demonstrate unambiguous upward-face orientation, not merely detection of dice-shaped objects.
- Test multiple dice, overlap, container materials, orientations, and repeatability.
- Establish scan time, safety requirements where applicable, and operating cost before promising an instant result.
