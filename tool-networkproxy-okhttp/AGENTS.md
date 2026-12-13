# tool-networkproxy-okhttp

This module modifies or mocks HTTP responses through an OkHttp interceptor, using rules edited in a Sentinel screen. Namespace `com.infinum.sentinel.tool.networkproxy`, with `resourcePrefix = "sentinel_"` and ViewBinding. User-facing docs: [README.md](README.md).

## Key files (`src/main/kotlin/com/infinum/sentinel/`)

- `ui/tools/NetworkProxyTool.kt`: `NetworkProxyTool(name, listener)` is a `data class` that implements `Sentinel.NetworkTool` and opens `NetworkProxyActivity`.
- `domain/networkproxy/NetworkProxyInterceptor.kt`: `NetworkProxyInterceptor(context)`. It is the only public class besides the tool.
  - It finds the first enabled rule that matches the method and the URL path (`RuleMatcher`). The host and the query string are ignored.
  - **Mock** mode returns the rule's response without calling `chain.proceed`.
  - **Modify** mode calls `chain.proceed` once, then replaces the status code and, optionally, the body. A replaced body drops `Content-Encoding` and `Transfer-Encoding`.
  - Every call is recorded in `RecentCallStore`, even while the proxy is off. Text bodies up to 256 KB are captured through `CapturingSource`, a tee that doesn't block streaming bodies. SSE and other streaming types are not captured.
  - It must be added with `addInterceptor()`. As a network interceptor (`chain.connection() != null`) it passes every call through and logs a warning.
- `domain/networkproxy/NetworkProxyPreferences.kt` is the SharedPreferences file `sentinel_network_proxy`, holding the global enabled flag and the rules as JSON (`RuleJson`). `RuleSource` is the interface the interceptor reads rules through.
- `domain/networkproxy/RecentCallStore.kt`: an in-memory, synchronized ring of the last 50 calls. It is process-wide and never persisted.
- `domain/networkproxy/models/`: `ProxyRule`, `RuleMode`, `HttpMethod` and `RecentCall`.
- `ui/networkproxy/`: one `NetworkProxyActivity` with three Fragments: the rule and recent-call list (`NetworkProxyFragment`), the rule editor (`NetworkProxyRuleFragment`) and the body editor (`NetworkProxyBodyFragment`, sharing `NetworkProxyBodyViewModel` with the rule editor).

## Rules

- OkHttp is `compileOnly`, so the app supplies it. Don't change it to `api` or `implementation`.
- The interceptor runs on OkHttp dispatcher threads, concurrently. Keep it stateless, and keep `RecentCallStore` and `NetworkProxyPreferences` thread-safe.
- Public API parity:
  - `NetworkProxyInterceptor` is mirrored in [`tool-networkproxy-okhttp-no-op`](../tool-networkproxy-okhttp-no-op/AGENTS.md).
  - `NetworkProxyTool` is mirrored in `sentinel-no-op`, as a `data class` with the same `name` and `listener` constructor parameters.
  - Update the stubs and re-run `apiDump` for all three modules.
- The activity uses `Sentinel.Theme.Leaf`, `adjustResize` and the `sentinel_infinum_monitored=false` meta-data.
- If you change matching, capture limits or modes, update `README.md` too.

## Tests

- JVM tests are in `src/test` and use OkHttp's `MockWebServer`: `./gradlew :tool-networkproxy-okhttp:testDebugUnitTest`. They cover the interceptor, `RuleMatcher`, `RuleJson`, `RecentCallStore` and `JsonFormatter`.
- Maestro flows for the sample app are in `../.maestro/flows/networkproxy/`. Some of them call the live `https://httpbin.org`.
- Verify with `./gradlew :tool-networkproxy-okhttp:testDebugUnitTest :tool-networkproxy-okhttp:lintRelease :tool-networkproxy-okhttp:detekt :tool-networkproxy-okhttp:apiCheck`.
