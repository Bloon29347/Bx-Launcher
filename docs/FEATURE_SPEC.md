# Bx Launcher — feature specification

This document records the product requirements for Bx Launcher. Items in this document are targets, not claims that the feature is already implemented or validated.

## Project identity and source

- Product name: **Bx Launcher**.
- Base: **Zalith Launcher 1**, pinned to the 1.4.1.4 source line.
- Do not use Zalith Launcher 2 as the base.
- Preserve original launcher capabilities, native libraries, runtime assets, dependency notices and applicable GPL-3.0 obligations.
- Keep Bx branding, application ID and release signing independent from upstream.
- Never commit private signing keys, passwords or API tokens.

## Liquid Glass interface

- Provide a master enable/disable switch.
- Let users adjust blur strength and panel transparency.
- Provide panel appearance/style choices while keeping text and controls readable.
- Provide a reduced-effects mode for devices where blur or transparency is slow or unsupported.
- Detect unsupported rendering paths safely and fall back to a usable opaque interface.
- Avoid making blur a mandatory dependency for navigation or core launcher functions.

## Performance goals

Measure before and after each optimization. Prioritize:
- Cold and warm startup time.
- Memory use and memory growth during navigation and game launch.
- UI frame pacing, dropped frames and input responsiveness.
- Time to load launcher pages, assets, libraries and game profiles.
- Background work and unnecessary repeated I/O.
- Recovery from failed downloads, renderer initialization and game startup.

Do not label a change as an optimization unless it has a measurable result and does not regress correctness or compatibility.

## Compatibility targets

Compatibility must be validated by representative device tests, not assumed from a successful compile.

- Android OS versions supported by the source project's minimum SDK and tested newer releases.
- ABIs: armeabi-v7a, arm64-v8a, x86 and x86_64 where the required native payload exists.
- Rendering paths: OpenGL ES, Vulkan and Zink where the device/driver supports them.
- Java runtime selection: 8, 17, 21 and 25, subject to Minecraft version requirements and availability of the matching runtime payload.
- GPUs and drivers from multiple vendors and Android device classes.

A missing Vulkan loader, unsupported renderer or unavailable ABI must produce a clear fallback/error rather than an uncontrolled crash.

## Validation gates

1. Source checkout and patch validation.
2. Successful Android debug build and APK artifact inspection.
3. Install, first launch, storage permissions and launcher navigation.
4. Account/session, download and profile workflows.
5. Java runtime selection and game launch for representative Minecraft versions.
6. OpenGL ES and Vulkan/Zink initialization and fallback behavior.
7. Liquid Glass on/off, blur/transparency controls and reduced-effects fallback.
8. Startup, memory and UI frame-pacing measurements on physical devices.
9. Regression checks for existing Zalith Launcher 1 functionality.

A passing CI build is only a compile check. It does not prove device, GPU, Minecraft-version or renderer compatibility.
