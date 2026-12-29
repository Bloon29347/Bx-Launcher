# Bx Launcher

**Bx Launcher** is an independent Android launcher project based specifically on **Zalith Launcher 1.4.1.4**, pinned to upstream commit `6550846bb8e9496d8c83ed8b3b8d924a1e7b3e1d`. It is **not** based on Zalith Launcher 2.

The pinned upstream project is maintained as a Git submodule at `vendor/zalith-launcher-1`. Bx-specific changes are kept as a reviewable patch in `patches/0001-bx-launcher-base.patch`. This avoids duplicating hundreds of megabytes of upstream native libraries and Java runtimes while keeping the exact source revision reproducible.

## Current foundation

- Separate Bx display name and Android application ID: `com.bxlauncher.launcher`.
- Original Java/Kotlin namespace retained where needed for compatibility with upstream classes and plugin interfaces.
- Java 8, 17, 21 and 25 runtime assets preserved by the ABI packaging step.
- Release signing is optional and uses only a keystore supplied by the Bx builder.
- No upstream signing key is used by the Bx build.
- Vulkan loader diagnostics and defensive handling for missing renderer/VSync environment variables.
- Android CI builds a debug APK and uploads it as a workflow artifact.

The first Bx Liquid Glass layer is now integrated into the launcher and settings UI, with an enable switch, transparency/intensity controls, panel styles and a reduced-effects fallback. It uses lightweight translucent native drawables; true backdrop blur is not yet implemented. Performance tuning, broad device compatibility and physical-device validation remain in the roadmap. A successful compile is not proof that every Minecraft version or GPU driver works.

## Clone the complete source

Use recursive cloning so Git also downloads the pinned Zalith Launcher 1 source:

```bash
git clone --recurse-submodules https://github.com/Bloon29347/Bx-Launcher.git
cd Bx-Launcher
git submodule status
```

If the repository was cloned already without submodules:

```bash
git submodule update --init --recursive
```

## Build locally

Requirements:
- JDK 17
- Android SDK Platform 34 and Build Tools 34.0.0
- Android NDK 25.2.9519653

Apply the Bx patch once to a clean submodule checkout, then build:

```bash
git -C vendor/zalith-launcher-1 apply ../../patches/0001-bx-launcher-base.patch
rm -f vendor/zalith-launcher-1/ZalithLauncher/movtery-key.jks
rm -f vendor/zalith-launcher-1/ZalithLauncher/debug.keystore
cd vendor/zalith-launcher-1
chmod +x gradlew
mkdir -p out
./gradlew jre_lwjgl3glfw:build ZalithLauncher:assembleDebug -Darch=all --no-daemon
```

The APK is written under `ZalithLauncher/build/outputs/apk/debug/`.

## Release signing

Release builds are unsigned unless you provide your own signing keystore. Configure `BX_KEYSTORE_PATH`, `BX_KEYSTORE_PASSWORD` and `BX_KEY_ALIAS`; optionally set `BX_KEY_PASSWORD`. Never commit a keystore or its passwords.

## License

Zalith Launcher 1 is GPL-3.0 licensed. Bx Launcher retains the upstream license and copyright notices. See the root `LICENSE` and the upstream source notices. When distributing modified binaries, provide the corresponding source and required notices.
