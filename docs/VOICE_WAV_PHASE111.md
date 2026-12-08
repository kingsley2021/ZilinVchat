# Phase 11.1 — WAV voice export

Same opt-in menu and exact selected-message source validation as Phase 11. Only the output changes. SILK v3 (including Tencent prefix) is decoded by libjitsi's Java SILK SDK, 24 kHz mono 16-bit PCM. AMR/AMR-WB use Android MediaExtractor and MediaCodec. WAV files are committed through MediaStore Downloads after complete decode; temporary PCM is deleted. No runtime network access or extra permissions. Decode failure does not publish mislabeled audio.

## Dependency

Gradle resolves org.jitsi:libjitsi:1.1-50-g6c95bf22 from Maven Central, with transitive dependencies disabled, extracts the SILK package into a local generated JAR, excludes JMF JavaEncoder/JavaDecoder, and retains upstream license/notice resources where present. The small adapter uses package-private SDK methods. No Jitsi media services are initialized. Upstream https://github.com/jitsi/libjitsi (Apache-2.0; retain third-party notices before public release). First build needs Maven Central access. The dependency could not be retrieved in the development sandbox; actual Gradle compilation, core dependency closure and decoding with real WeChat samples remain unverified. Do not treat this development build as release-ready until verified.
