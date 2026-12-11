# tool-networkproxy-okhttp-no-op

This module is the release stub for [`tool-networkproxy-okhttp`](../tool-networkproxy-okhttp/AGENTS.md). It uses the same namespace and FQCN, and the two modules are never on the same classpath. User-facing docs: [README.md](README.md).

- `NetworkProxyInterceptor(context)` just calls `chain.proceed(request)`.
- There is no manifest and no resources. Dependencies are `kotlin.core` and `compileOnly(libs.okhttp)`. It does **not** depend on `sentinel`.
- `NetworkProxyTool`'s stub is in `sentinel-no-op`, not here.
- Any public signature change in the real module must be mirrored here. Then run `./gradlew apiDump` and keep `api/tool-networkproxy-okhttp-no-op.api` consistent with the real module's dump. The interceptor is kept in `proguard-rules.txt`.
- Verify with `./gradlew :tool-networkproxy-okhttp-no-op:lintRelease :tool-networkproxy-okhttp-no-op:detekt :tool-networkproxy-okhttp-no-op:apiCheck`.
- There are no tests.
