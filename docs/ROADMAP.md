# Development roadmap

## Phase 0 — feasibility (current)
- Define exact container, dice count, dice dimensions, and required scan time.
- Consult qualified imaging and safety specialists.
- Compare commercially available, compliant imaging options.
- Prove that the chosen modality can identify the upward face, not just locate dice.

## Phase 1 — Android foundation
- Native Kotlin + Jetpack Compose application.
- Device connection and capability screen.
- Scan session lifecycle and progress.
- Secure scan transfer and local session history.
- Demo mode clearly marked as simulated.

## Phase 2 — reconstruction and vision
- Dataset capture with ground-truth labels.
- Dice segmentation and pose estimation.
- Face/pip recognition and upward-face determination.
- Confidence calibration and inconclusive outcomes.
- Evaluation on held-out container and dice configurations.

## Phase 3 — hardware integration
- Implement adapter for the selected certified device.
- Calibration workflow and health checks.
- End-to-end latency, repeatability, and failure testing.

## Phase 4 — release readiness
- Privacy and threat review.
- Device compatibility matrix.
- Safety and regulatory review for the selected imaging modality.
- User testing and documented limitations.

## Not in scope yet
No real hidden-dice recognition is implemented in this starter. No scanner hardware has been selected or validated. The UI scan action is a placeholder, not a functioning scan.
