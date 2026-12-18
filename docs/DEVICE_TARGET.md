# SKYREN — Target Device Profile

Primary development and performance target supplied by the user:
- Device family: Xiaomi Redmi 12 (exact variant still to be confirmed)
- Storage: 256 GB
- RAM: 8 GB
- Android: 15
- SoC: MediaTek; previous identification as Helio G88 is provisional until exact model is confirmed

## Engineering implications
- Keep image analysis local and asynchronous; never run inference on the UI thread.
- Use bounded image decoding and avoid loading full-resolution images into memory unnecessarily.
- Cache inference results to avoid repeat work during scrolling.
- Benchmark CPU inference first, then evaluate GPU acceleration on the device. Do not assume the Mali GPU delegate is faster or compatible without measurement.
- Evaluate a small anime-oriented detector separately from a photo-oriented detector.
- Prefer a placeholder or covered image while analysis is pending to avoid briefly displaying an unfiltered image when protection is enabled.
- Measure latency, dropped frames, memory, battery, false positives and false negatives on this exact device.

## Acceptance tests
- Test common image sizes and very large images.
- Test scrolling galleries and infinite-scroll pages.
- Test repeat images to verify cache hits.
- Test airplane mode to confirm local inference works offline after model installation.
- Verify browser responsiveness while inference runs.

## Status
This is a target profile, not a performance result. No model has yet been integrated or benchmarked on the device. Confirm exact Redmi 12 variant and chipset before locking model/delegate choices.