# Bx Launcher — Roadmap

Base project: Zalith Launcher 1.4.1.4 (not Zalith Launcher 2).

## Goals

1. **Minecraft compatibility**
   - Keep version metadata handling and Java runtime selection aligned with each Minecraft release.
   - Validate each new Minecraft release against supported Android ABIs and graphics paths before declaring it compatible.
2. **Reliability**
   - Fix reproducible startup, download, account, renderer, and world-launch failures.
   - Add diagnostics and regression checks; do not mask errors with silent fallbacks.
3. **Liquid Glass**
   - Add a master enable/disable switch.
   - Expose blur strength, surface transparency, and a low-effects mode.
   - Keep a no-blur fallback for devices where blur is unsupported or expensive.
   - Do not label a preference as functional until it is wired to actual UI rendering.
4. **Performance**
   - Profile startup, memory, scrolling, image loading, and renderer setup.
   - Cache only where it reduces repeated work without unbounded memory growth.
5. **Device compatibility**
   - Validate arm64-v8a, armeabi-v7a, x86, and x86_64 separately where supported.
   - Test Android API levels, GPU drivers, OpenGL ES, Vulkan/Zink paths, and Java 8/17/21/25 runtime selection.

## Release gates

- Source compiles in GitHub Actions.
- No upstream core functionality is removed.
- License and third-party notices remain intact.
- Each compatibility claim is backed by a device/ABI test matrix.
- Performance changes include before/after measurements.

## Current status

This is a roadmap only. It does not claim that Liquid Glass, new Minecraft versions, or performance fixes have already been implemented or tested.