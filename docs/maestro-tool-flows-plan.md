# Plan: Maestro flows for every Sentinel tool in the sample app

This plan extends the existing Maestro workspace in `.maestro/`. That workspace already has 10 Network Proxy flows, 9 subflows,
and a README with the conventions:

- appId `com.infinum.sentinel.sample.debug`
- API 35, en-US
- tags `smoke`, `regression`, `network`, `wip` and `quarantine`

## 0. What we're working with

- **The Sentinel sheet opens on every cold start.** It also opens every time the app returns to the foreground. On emulators,
  `SentinelViewModel.checkIfEmulator()` forces the foreground trigger on.
  - After `launch_clean` you are on the Tools list.
  - After any trip to an external app, `back` lands on the sheet again.
- **Tool buttons share one id.** Every tool button is `id: buttonView`, with the tool name as its text
  (`sentinel_view_item_button.xml`, `ToolsFragment.kt:42-50`).
  - Select a tool with `id: buttonView` plus `text: "<label>"`.
  - The list is a `NestedScrollView` (`nestedScrollView`) inside a 460dp sheet. Items from about "Huawei AppGallery" down need
    scrolling.
- **There are 16 buttons**, in insertion order (`SampleApplication.kt:33-57`, `LibraryComponents.kt:22-40`). The first column is
  the exact button text, which is what `open_tool` takes. The library in brackets is only a note.

  | # | Button text | # | Button text |
  |---|---|---|---|
  | 1 | `Annotations` | 9 | `Google Play` |
  | 2 | `Network` (Chucker) | 10 | `Logger` (Timber) |
  | 3 | `Analytics` (Collar) | 11 | `Showkase` |
  | 4 | `Database` (DbInspector) | 12 | `Deep links` |
  | 5 | `Memory` (LeakCanary) | 13 | `Certificates` (API 26+) |
  | 6 | `Network Emulator` | 14 | `Crash monitor` |
  | 7 | `Network Proxy` | 15 | `Bundle monitor` |
  | 8 | `Huawei AppGallery` | 16 | `App info` |
- **Selectors:**
  - All Sentinel and tool screens are XML views, so `id:` works.
  - `tool-deeplinks` is Compose, but it already sets `testTagsAsResourceId` (`SentinelScaffold.kt:52`). Its tags are exposed as ids.
  - Showkase and the sample's Compose screen expose no tags. Select by text there.
  - **Empty states are layouts, not text views.** `emptyStateLayout` is a `LinearLayout` (crash, bundle, certificate, logger and
    log-file screens), and the text view inside it has no id. `{id: emptyStateLayout, text: "..."}` never matches. Use
    `{text: "...", childOf: {id: emptyStateLayout}}`.
  - **Toolbar titles repeat button labels.** "Logger", "Bundle monitor" and others are also tool buttons on the sheet. Anchor a title
    with `childOf: {id: toolbar}`, or assert an id that only exists on the tool's screen.
- **Crash or ANR kills the sample.** The sample's handlers call `exitProcess` (`MainActivity.kt:66-74`). A crash or ANR shows up as
  the app disappearing, with no dialog.
- **The crash and ANR monitors are off by default.** `CrashMonitorEntity.kt:13,15` defaults `notifyExceptions` and `notifyAnrs` to
  `false`, so after `launch_clean` neither the exception handler nor the ANR watchdog runs.
- **The Java screen replaces the tool set.** `JavaMainActivity` calls `Sentinel.watch()` again with a smaller tool set
  (`JavaMainActivity.java:37-50`). That set stays until the next cold start. Its `new TimberTool()` also resets Timber's
  `allowedTags` to empty, because `TimberTool.init` writes a global (`TimberTool.kt:37-39`).

## 1. Groundwork (first, everything else depends on it)

### `subflows/open_tool.yaml`

- Takes env `TOOL_NAME`: the exact button text from section 0 (`Network`, not `Network (Chucker)`).
- Scrolls inside the sheet until `{id: buttonView, text: ${TOOL_NAME}}` is visible, then taps it.
- **Scroll both ways.** After `back` from a tool, the sheet can still be scrolled down, and a scroll that only goes down never finds
  a tool above. Scroll up to the top first (or look `UP`, then `DOWN`).
- **Risk:** `scrollUntilVisible` swipes from the screen center, which may hit the scrim above the sheet and dismiss it.
  - Fallback: `swipe: from: {id: nestedScrollView}, direction: UP`.
- **Exit check:** it reaches "App info", the last item, 3× in a row, and reaches "Annotations", the first item, after a tool deep
  in the list was opened and closed.

### Other subflows

| Item | What |
|---|---|
| `subflows/launch_warm.yaml` | `launchApp` without `clearState`, then waits for `bottomNavigation`. Needed after crash journeys. |
| `subflows/assert_sheet_open.yaml` | `assertVisible: {id: bottomNavigation}`. Don't check for the "Sentinel" title, because many screens use it. |
| `subflows/record_crash.yaml` | From the open sheet: Settings, turn `uncaughtExceptionSwitch` on, go to the main screen, tap `generateException` (the process exits), `launch_warm`. Every crash-monitor flow calls it, so no flow depends on another. |

`launch_clean` stays as it is. Maestro's `launchApp` already grants all permissions by default, so POST_NOTIFICATIONS (requested by
Chucker and by Sentinel's crash settings on API 33+) is granted. Add `permissions: { all: allow }` only if a permission dialog shows
up in a run.

### Checks and rules

- **Check the "Network" selector.** Maestro matches the whole text, so `text: "Network"` shouldn't match "Network Emulator" or
  "Network Proxy". Confirm it with `maestro hierarchy`, and anchor it if it does.
- **Add a README rule:** no flow may open the sample's Java screen before using another tool (see section 0).

## 2. Tier 1: one flow per tool (opens it and asserts its screen)

All of these work offline. Each lives in `flows/<tool>/opens.yaml`.

**Tags:** every Tier 1 flow is `regression`. `smoke` is for a few minutes of critical checks, and about 14 cold starts with cleared
data don't fit, so only these are also `smoke`: Showkase (guards a real past crash), Deep links, Logger, Network Emulator and Crash
monitor. Network Proxy already has smoke flows.

**Prove each one can fail by skipping the tap** (README step 6). The flow must then fail at its screen assertion. That is why every
assertion below uses an id or an anchored text that only exists on the tool's own screen, never a bare label that is also on the
sheet.

| Tool (button text) | Folder | Assert after tap |
|---|---|---|
| `Network` (Chucker) | `chucker/` | `id: tutorialTitle` = "Setup" |
| `Analytics` (Collar) | `collar/` | `id: instructionsLabel` = "No analytics have been collected." |
| `Database` (DbInspector) | `dbinspector/` | `id: importButton`, and an `id: name` row matching `sentinel_com_infinum_sentinel_sample_debug_v\d+.*`. Don't hard-code `v5`: the name follows `LibraryComponents.DATABASE_VERSION`. Don't assume a single row (WorkManager has its own database). |
| `Network Emulator` | `networkemulator/` | `enableSwitch` unchecked, `delayValueText` = "1000 ms" |
| `Network Proxy` | existing | already covered: `networkproxy/mock_rule_returns_body` is tagged smoke |
| `Logger` (Timber) | `timber/` | `{text: "Logger", childOf: {id: toolbar}}` and `{text: "No new logs collected.", childOf: {id: emptyStateLayout}}` |
| `Showkase` | `showkase/` | text `Buttons.*`, then tap it and assert "Primary button". Guards the Showkase browser crash fixed in commit 851d730 (missing `material-icons-core`). |
| `Deep links` | `deeplinks/` | `titleView` "Product 123" and the section "Declared in the app's manifest" |
| `Certificates` | `certificates/` | `countView` = `2` **below** the "User certificates" header (the sample's two asset certificates). `countView` is in both headers, so anchor it with `below: {text: "User certificates"}` or `childOf` the header row. User certificates come first (`CertificatesFragment.kt:58`), so no scrolling. Not the system count, which depends on the device. |
| `Crash monitor` | `crashmonitor/` | `{text: "No crashes detected.", childOf: {id: emptyStateLayout}}` |
| `Bundle monitor` | `bundlemonitor/` | `{text: "Bundle monitor", childOf: {id: toolbar}}` and `id: callClassNameView` (at least one row) |
| `Annotations` | `annotations/` | `enableButton` "Enable annotations" |
| `Memory` (LeakCanary) | `leakcanary/` | `leak_canary_navigation_button_leaks`. Start as **`wip`** (section 4). |
| `Google Play`, `Huawei AppGallery` | `external/` | `assertVisible` the button, tap it, `assertNotVisible` the same button (the app was left), `back`, then `assert_sheet_open`. Start as **`wip`** until green on the CI image. |
| `App info` | `external/` | same steps as the store tools. It opens system Settings, not a browser, so it doesn't need to start as `wip`. |

The Bundle monitor flow must not assert the empty state. In debug, Sentinel records its own bundles, so the list is never empty.

The third-party ids (`tutorialTitle`, `instructionsLabel`, `importButton`, `name`, `leak_canary_navigation_button_leaks`) are not
checked against the libraries yet. Confirm them with `maestro hierarchy` before writing those flows.

## 3. Tier 2: `regression` journeys for tools with their own behavior

### Timber (Logger)

| Flow | Steps | Outcome assertion |
|---|---|---|
| `timber/tagged_logs_shown` | `dismiss_sentinel`, check `tagView`, tap `generateInfo` and `generateError`, tap `showSentinel`, open Logger | `messageView` shows "Some info message" and "Some message" |
| `timber/search_filters` | same as above, then search "info" | "Some info message" is visible. "Some message" is not visible (paired with an earlier `assertVisible`). |
| `timber/untagged_logs_hidden` | `dismiss_sentinel`, leave `tagView` off, tap `generateInfo`, then check `tagView`, tap `generateError`, open Logger | "Some message" (tagged) is visible, and "Some info message" (untagged) is not. Guards the `allowedTags = ["Main"]` filter, and fails if logging is broken, which an empty-state assertion would not. |
| `timber/log_file_delete` | `dismiss_sentinel`, tap `generateInfo` (with no log there is no file), open Logger, then `logs`, then `deleteButton` | first `messageView` matches `\d{2}-\d{2}-\d{4}\.log`, then `{text: "No new logs collected.", childOf: {id: emptyStateLayout}}` |

### Network Emulator

| Flow | Steps | Outcome assertion |
|---|---|---|
| `networkemulator/full_failure_rate` | enable, drag `failPercentageSlider` to max, assert "100%", go to the main screen, run `fetch_httpbin` | `networkResultText` matches `.*Simulated failure.*` |
| `networkemulator/reset_defaults` | change the sliders, tap `resetButton` | "1000 ms", "0%", switch off |

`full_failure_rate` works offline. At 100%, the interceptor returns a fake 500 before calling `chain.proceed`. The emulator
interceptor is outside the proxy (`ApiClient.kt:26-27`), so the sample shows
`❌ Failed\n\nIOException: HTTP 500: Network Emulator: Simulated failure`. The text has newlines. Confirm on the first run that `.`
matches them in Maestro's text regex. If it doesn't, use `(?s).*Simulated failure.*`.

### Deep links

| Flow | Steps | Outcome assertion |
|---|---|---|
| `deeplinks/launch_example` | `launchButton` below "Product 123" | sample screen: `link` = `sentinelsample://catalog/product/123\?ref=sentinel`, `parameters` = "ref = sentinel" |
| `deeplinks/unhandled_web_link` | Promo row's `launchButton`, then "Open in this app" | `snackbar_text` "This app doesn't handle this link." |
| `deeplinks/template_variant` | `addVariantButton` on the catalog row, `pathInput` `/product/42`, add a parameter, `saveAndLaunchButton` | the sample shows the link and the parameter. After `back`, `variantCountView` shows "1 variant". |

`text:` is a regex, so escape the `?` in links (`\?`). An exact match also passes, but don't rely on that.

### Crash monitor, Bundle monitor, Annotations, Certificates

| Flow | Steps | Outcome assertion |
|---|---|---|
| `crashmonitor/uncaught_exception_recorded` | `launch_clean`, `record_crash`, open Crash monitor | `exceptionView` shows `java.lang.RuntimeException`. Tap the row: `stackTraceView` starts with "java.lang.RuntimeException: This is a test exception!" |
| `crashmonitor/clear` | `launch_clean`, `record_crash`, open Crash monitor, assert the row is there, tap `clear` | `{text: "No crashes detected.", childOf: {id: emptyStateLayout}}` |
| `bundlemonitor/activity_extras_recorded` | `showBundleScreen`, `back`, open Bundle monitor | a row with `callClassNameView` "BundleActivity" and `typeView` "Activity Intent extras" (scroll if needed: `MainActivity` and Sentinel's own screens also have rows). Tap it: `nameView` rows are listed. |
| `annotations/arm_overlay` | tap `enableButton` | the overlay's "Stop annotating" control is visible |
| `certificates/details` | tap the first user certificate | title "Certificate", `sha256View` visible |

**The crash flows turn on the ANR watchdog.** Because of the bug in section 6, the cold start in `launch_warm` starts the ANR observer
once `notifyExceptions` is on. The sample's ANR listener calls `exitProcess`, so one slow frame on the emulator kills the app in the
middle of the flow. Fix that bug before writing the crash flows. Until then, keep them `wip`.

**Prove each flow can fail:** skip the action step, for example leave `tagView` off or don't turn on crash notifications. The flow
must then fail at its outcome assertion.

## 4. Device-dependent and known risks

- **Google Play and AppGallery:**
  - On an emulator they always fall back to an `https://` intent.
  - With no browser installed, `ActivityNotFoundException` is not caught (`GooglePlayTool.kt:59`, `AppGalleryTool.kt:65`), and the
    app dies.
  - Keep these flows `wip` until a fixed CI emulator image is chosen.
- **LeakCanary:**
  - The tool forces a heap dump, which pauses the app.
  - The ANR watchdog is off after `launch_clean` (section 0), so the sample's `exitProcess` ANR listener can't kill the app here.
    The pause can still show the system's "isn't responding" dialog on a slow emulator.
  - Use a long `extendedWaitUntil`, and don't assert analysis results.
- **Shake and proximity triggers:** emulator virtual sensors may open the sheet unexpectedly. If that causes flakiness, add a
  `disable_sensor_triggers` subflow that turns off `shakeTriggerView` and `proximityTriggerView` in Settings.
- **Release (no-op) flow, optional:**
  - It uses a different appId, `com.infinum.sentinel.sample`, so keep it out of `flows/**`, for example in `.maestro/release/`.
  - If release and debug are installed together, both handle `sentinelsample://`, and the deep-link flows get a chooser. Run it
    separately.

## 5. Decisions needed (sample code changes)

The flows should fix the source rather than work around it. These changes need a decision first:

1. **Chucker:** `ApiClient` has no `ChuckerInterceptor`, so only the "Setup" tutorial can be asserted.
   - Option: add the interceptor as the **outermost** one, then use a Network Proxy mock rule. A request then shows up in Chucker
     without internet.
2. **Collar:** the sample sends no events.
   - Option: add a "Track event" button, so the flow can assert a row instead of only the empty state.
3. **DbInspector:** the sample has no database of its own. Only Sentinel's database and WorkManager's (Sentinel uses WorkManager for
   the certificate checks) are there.
   - Option: add a small sample database.
4. **Compose test tags:** the sample's Compose screen and Showkase don't set `testTagsAsResourceId`.
   - Adding it to `ComposeSampleActivity` is cheap.
   - Showkase is third-party, so its flows keep using text selectors.
5. **Scope:** the Device, Application, Permissions and Preferences tabs and Settings are not tools, so they are out of scope.
   - Preferences also isn't deterministic: the encrypted prefs hold ciphertext, and `randomizePrefs` writes random values.

## 6. Bugs found while exploring

Flows must **not** treat these as expected behavior. Fix them or file tickets.

- The crash notification uses the ANR text "Tap here to see ANR details." (`SystemNotificationFactory.kt:93`).
- On cold start, the ANR observer follows `notifyExceptions` instead of `notifyAnrs` (`DomainComponent.kt:234-235`). This blocks the
  crash flows (section 3).
- Google Play and AppGallery don't catch `ActivityNotFoundException` in their browser fallback.
- Google Play isn't detected on adb-installed builds. targetSdk is 37 and the manifest has no `<queries>` entry for `market:`, so
  package visibility hides the Play Store. An app can always see the store that installed it, so a build installed from Google Play
  would still detect it. Not verified on a device.
- `tool-chucker/AGENTS.md` implies the sample adds a `ChuckerInterceptor`, but it doesn't.

## 7. Order of work and definition of done

1. Groundwork from section 1, with `open_tool` proven to reach "App info" and to scroll back up to "Annotations".
2. Tier 1 flows:
   - hermetic flows first;
   - the store-intent and LeakCanary flows as `wip`.
3. Fix the ANR observer bug from section 6.
4. Tier 2, in this order: Timber, Network Emulator, Deep links, Crash monitor, Bundle monitor, Annotations, Certificates.
5. The sample changes from section 5, once decided, then the Chucker and Collar data flows.
6. Update `.maestro/README.md`: the flow table, the layout section, the new subflows, the Java-screen rule and the empty-state
   selector rule.

**A flow is done when it:**

- passes 3× in a row on API 35 with en-US;
- has been proven to fail by skipping its action step;
- is tagged (`smoke` flows are also `regression`);
- pairs every `assertNotVisible` with an earlier `assertVisible` on the same selector.

**CI:** no workflow runs an emulator today. A Maestro CI job is a separate follow-up, not part of this plan.
