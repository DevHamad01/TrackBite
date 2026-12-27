# Decisions

1. **Toolchain.** JDK 21 and the SDK live in `D:\Android`; Gradle is pinned to 9.7.1 with a checksum. JDK 21 is what Robolectric needs for API 36. SDK licences were accepted during installation.
2. **Signing.** The project expects `debug.keystore`, which was missing, so a new one was created. It is not in git. An app already on the phone that was signed with another key cannot be updated by this build.
