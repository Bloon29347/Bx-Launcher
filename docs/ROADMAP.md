# Bx Launcher roadmap

## Foundation
- [x] Pin the project to Zalith Launcher 1.4.1.4 (Zalith Launcher 1, not Zalith Launcher 2).
- [x] Keep the upstream source reproducible through a pinned Git submodule.
- [x] Add a reviewable Bx patch overlay.
- [x] Establish a separate Bx Android application ID and display name.
- [x] Remove reliance on upstream release-signing material.
- [x] Preserve Java 25 runtime assets in ABI packaging.
- [x] Add defensive Vulkan-loader diagnostics.
- [ ] Obtain a successful Android CI build and inspect the APK.

## Product work
- [ ] Replace remaining upstream-facing branding and add Bx visual assets.
- [x] Add the first Liquid Glass material layer: on/off, transparency/intensity, panel styles and reduced-effects fallback.
- [ ] Add true backdrop blur on supported Android versions and a measured no-blur fallback.
- [ ] Profile startup, memory use, UI frame pacing and component loading.
- [ ] Implement measured optimizations without changing Minecraft behavior unexpectedly.
- [ ] Validate OpenGL ES, Vulkan/Zink and renderer fallbacks by device/GPU/driver.
- [ ] Test supported Android versions and ABI targets.
- [ ] Test representative Minecraft releases, including Java 8/17/21/25 selection.

## Release readiness
- [ ] Run CI successfully for the pinned source and patch.
- [ ] Install and launch the debug APK on physical devices.
- [ ] Verify game download, account flow, Java runtime selection and game launch.
- [ ] Verify renderer selection, logs, crash reporting and recovery.
- [ ] Publish a release only after tests pass and source/license notices are complete.
