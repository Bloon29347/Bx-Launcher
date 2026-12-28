# Source import and reproducible base

The original Zalith Launcher 1 source archive supplied for this project was inspected. It corresponds to the upstream 1.4.1.4 release commit:

`6550846bb8e9496d8c83ed8b3b8d924a1e7b3e1d`

Instead of copying approximately 450 MB of source, native libraries and Java runtime payloads into the Bx repository as individual Git blobs, the repository pins that exact public upstream commit as a submodule:

- Path: `vendor/zalith-launcher-1`
- URL: `https://github.com/ZalithLauncher/ZalithLauncher.git`
- Pinned commit: `6550846bb8e9496d8c83ed8b3b8d924a1e7b3e1d`

The Bx overlay is stored in `patches/0001-bx-launcher-base.patch`. CI checks out the submodule recursively, validates and applies the patch, removes upstream signing-key files from the build workspace, then builds the debug APK.

The patch changes the app display name, Android application ID, root Gradle project name, optional signing configuration, Java 25 ABI packaging, and native Vulkan diagnostics. The upstream namespace is deliberately retained to avoid breaking source-level references and plugin compatibility.

## Security

- No upstream private signing key is copied into the Bx repository.
- Release builds are unsigned unless the builder supplies a separate Bx keystore.
- Do not commit signing keys, passwords, API keys, or local SDK paths.

## Validation status

- The Bx patch applies cleanly to the supplied 1.4.1.4 source archive.
- The Android build has not yet been confirmed successful in GitHub Actions.
- No APK has been tested on an emulator or physical device.
- Vulkan behavior still requires device logs and tests across GPU/driver combinations.
