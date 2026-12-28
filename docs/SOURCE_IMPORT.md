# Source import blocker

The supplied Zalith Launcher 1.4.1.4 archive contains 1,194 entries and is about 260 MiB compressed / 430 MiB expanded. It includes native libraries, runtime payloads, and other binary assets.

The GitHub Contents API used for this repository can create UTF-8 text files, but it cannot upload the local archive as a normal source tree in one operation. GitHub also rejects individual regular Git files over 100 MB. Do not omit native libraries or JRE runtime payloads blindly: the launcher depends on them.

Before importing the full source, split the work into:
- ordinary source and small resources tracked in Git;
- large binary assets handled with a deliberate Git LFS/release-artifact strategy or reproducible downloads;
- signing credentials kept out of the repository.

The current repository branch is therefore a documentation bootstrap, not a complete source import and not buildable yet.