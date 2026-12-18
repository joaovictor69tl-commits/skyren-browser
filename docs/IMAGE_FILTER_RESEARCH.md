# SKYREN — Image Privacy Filter Research

Research date: 2026-12-18

## Goal
Add an opt-in, on-device image filter to the SKYREN Android browser. The feature is a protective censor: detect configured sensitive regions and cover only those regions with blur or mosaic. It must not reconstruct, remove, or reveal obscured content.

## Findings

### 1. Safe Vision (Android reference implementation)
Repository: https://github.com/jedzqer/safe-vision

The project describes a Kotlin Android application using ONNX Runtime, YOLO-based local inference, separate standard and anime-oriented detectors, configurable per-label masking, and real-time screen detection via an accessibility overlay. It is a useful architectural reference. Its repository page did not expose a clear license in the reviewed material; do not copy or redistribute its source/assets until the license is verified.

### 2. BlurGuard model collection
Model card: https://huggingface.co/enaser/blurguard-models

The collection documents small on-device LiteRT models:
- NudeNet 320n: 6.2 MB, AGPL-3.0-derived weights.
- Anime censor detector (small): 6.1 MB, MIT-derived weights.
- Anime censor detector (medium): 22.4 MB, MIT-derived weights.
- MediaPipe selfie segmenter: 16.4 MB, Apache-2.0.

The anime detector labels include nipple_f, penis and pussy and are described as intended for anime, cartoons and illustrations. NudeNet includes multiple exposed/covered body-part classes. These detectors return bounding boxes, not pixel-accurate segmentation masks. A rectangle with padding can be mosaiced, but it may cover more than the exact anatomy.

The model card explicitly warns of missed detections for small, blurry, partly hidden or drawn content and false positives on harmless content. Do not claim perfect coverage.

### 3. Moderator SDK
Documentation: https://desertant.com/docs/moderator/

The SDK offers on-device Android inference and per-region scores (nipples, genitals, buttocks, nudity and sexual activity). Its documented evaluation reports 87.8% recall and 93.7% specificity on a 464-image held-out set using its accurate setting. This is a classifier/region-scoring API; verify whether its region outputs include usable coordinates before considering it for selective overlays. It downloads model weights on first use. Review SDK terms, model license, pricing and offline behavior before adoption.

### 4. Consumer app references
- PixelBlocker: https://play.google.com/store/apps/details?id=com.pixelblocker.android — built-in browser, local detection and real-time filtering; current description says it can cover the entire media rather than selectively masking only a region.
- Ninja Mosaic: https://ninja-mosaic.com/ — Japanese mosaic workflow that detects target regions, including genitals, but it is not a ready-made Android browser SDK.

## Recommended SKYREN approach

1. Keep all analysis on-device. Do not upload page images, screenshots or browsing content to an AI service.
2. Build a dedicated imagefilter module with interfaces such as SensitiveRegionDetector and RegionMaskRenderer.
3. Evaluate an anime-specific detector and a photographic detector separately. Do not assume one model handles both well.
4. For a first proof of concept, intercept image responses in the browser, decode locally, run inference off the UI thread, and cache results by stable image identity. Render the original image only after the filter decision; where possible, show a neutral placeholder while analysis runs to avoid a brief uncensored flash.
5. Apply mosaic/blur only to detected boxes with adjustable padding. If confidence is low or the image cannot be analyzed, use a user-configurable fail-closed policy (cover the image) rather than silently showing it unfiltered.
6. Add settings for enable/disable, anime/photo model selection, effect (mosaic/blur/solid), strength, sensitivity, and an allowlist.
7. Test dynamic images, lazy loading, CSS backgrounds, srcset, SVG, canvas, cross-origin resources, infinite scroll, large images, and image galleries. WebView request interception alone may not cover every rendering path; an accessibility overlay is an alternative but requires sensitive Android accessibility permission and broader screen access, so it should not be the default.

## Performance and acceptance criteria

- Run inference off the main/UI thread.
- Prefer GPU acceleration where supported, with CPU fallback.
- Cache by content hash or safe URL identity to avoid repeated inference while scrolling.
- Measure cold-start, warm inference latency, memory, battery, missed detections and false positives on the actual target phone.
- Do not promise zero delay. A practical goal is no visible unfiltered flash and no noticeable scrolling jank on the target device.
- Build a labeled test set of licensed, synthetic or otherwise lawfully usable examples; include both anime-style illustrations and photographs. Review every false negative and false positive.
- Do not treat a model's benchmark as a guarantee for SKYREN's web pages or target phone.

## License gate

Before bundling any weights or source code, preserve the exact upstream license and notices. The BlurGuard model card identifies the anime detector as MIT, NudeNet-derived weights as AGPL-3.0, and MediaPipe as Apache-2.0. Prefer beginning the anime proof of concept with the MIT-licensed anime detector, subject to checking the actual upstream license file and model terms. Personal use does not justify ignoring license conditions.

## Current status

Research and proposed design only. No detection model has been downloaded or bundled, and no censorship pipeline has been integrated or tested yet. Next required input: exact Android phone model and Android version, followed by a local performance proof of concept.