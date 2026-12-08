# 第三方组件声明 / Third-party notices

项目原创代码使用根目录 MIT LICENSE；第三方组件保留各自许可，不因本项目许可而重新授权。

## libjitsi Java SILK core

- Pinned dependency: `org.jitsi:libjitsi:1.1-50-g6c95bf22`.
- Source revision: https://github.com/jitsi/libjitsi/tree/6c95bf2236610e0d2c47109a73501b2078963f9f
- Local modified sources: `CorrMatrixFLP.java`, `ResidualEnergyFLP.java`; companion numerical helper `ZilinResidualCovariance.java`. Local changes: complete Gram matrix and finite covariance handling, documented in `docs/VOICE_SILK_PHASE116.md`.
- Copyright @ 2015 Atlassian Pty Ltd (as recorded in local replacement headers); retain upstream copyright and any additional SILK contributor notices and applicable license terms. Apache-2.0 text: `docs/LICENSE-libjitsi-Apache-2.0.txt`; local notice and license also in `app/src/main/resources/META-INF/zilinvchat-silk/`.
- Gradle extracts the pinned SILK package, excludes desktop encoder/decoder and the two replaced classes, retains upstream META-INF/LICENSE* and NOTICE* where present. Before public distribution, inspect the actual resolved JAR and APK for all applicable upstream notices (including any SILK-specific notices); ensure they are retained and not overridden by packaging. This has not been independently verified in this environment.

## libxposed

`io.github.libxposed:api:102.0.0` (compileOnly) and `io.github.libxposed:service:102.0.0` (implementation). See https://github.com/libxposed/api and https://github.com/libxposed/service. Verify the exact resolved artifacts and transitive runtime dependencies, their license texts and required notices before distribution. No claim that the entire APK is MIT-licensed.
