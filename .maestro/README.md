# Maestro regression flows

End-to-end flows for the sample app, written with [Maestro](https://maestro.dev). They run unattended and
check behaviour through the real UI. They cover every tool the sample registers: one `opens` flow per tool, plus
journeys for the tools with their own behaviour (Network Proxy, Timber, Network Emulator, Deep links, Bundle monitor,
Annotations, Certificates, Crash monitor) and for the airplane mode trigger. Put flows for a tool in its own folder under `flows/`.

## What you need on a machine

| Requirement | Notes |
|---|---|
| JDK 17+ | Maestro needs it. |
| Android SDK | `adb` and the emulator on your `PATH` (or `ANDROID_HOME` set). |
| Maestro | Written and run with **2.0.10**. Pin one version in CI and upgrade it in its own PR. Newer releases read the `properties: junitClassname` entry for JUnit grouping, older ones may ignore it. |
| An emulator or device | API 35, **system locale en-US**, light mode, font scale 1.0, **at least 3 GB RAM**. With 1.5 GB the emulator swaps heavily and you get ANR dialogs, `device offline` errors and flaky timeouts. Android Studio can start an AVD with less RAM than its config says: check `adb shell dumpsys meminfo \| grep 'Total RAM'`, or start it yourself with `emulator -avd <name> -memory 3072`. |
| Internet | Only for flows tagged `network`: the sample calls `https://httpbin.org/get`. |

The flows select text (for example `"Network Proxy"`, `"Path must start with /"`), so the device language has to
be English. Everything else uses view ids.

Prepare the device before a run:

```bash
adb shell cmd uimode night no
adb shell settings put system font_scale 1.0
```

## Running

`maestro test` does not install the app. Install the sample first:

```bash
./gradlew :sample:installDebug

maestro test .maestro/                                          # everything
maestro test .maestro/flows/networkproxy/rule_delete.yaml       # one flow
maestro test --include-tags=smoke .maestro/                     # the fast set
maestro test --exclude-tags=network .maestro/                   # no internet needed
```

For CI, add a JUnit report and keep the artifacts (screenshots, logs, view hierarchy of failed steps):

```bash
maestro test --include-tags=regression \
  --format junit --output build/maestro/report.xml \
  --test-output-dir build/maestro/artifacts .maestro/
```

Check syntax without a device (every flow and subflow):

```bash
find .maestro/flows .maestro/subflows -name '*.yaml' -print0 | xargs -0 -n1 maestro check-syntax
```

## Layout

```
.maestro/
  config.yaml                  workspace config: which flows run, excluded tags, animations off
  flows/<tool>/                one user journey per file (annotations, bundlemonitor, certificates,
                               chucker, collar, crashmonitor, dbinspector, deeplinks, external, leakcanary,
                               networkemulator, networkproxy, showkase, timber, triggers)
  subflows/                    reusable steps, never run on their own
```

### Flows

One `opens` flow per tool (cold start, open the tool from the sheet, assert a screen element that only that tool has),
plus journeys for the tools with their own behaviour. All of them work offline except the two marked below.

| Folder | Flow | Tags | Needs internet |
|---|---|---|---|
| `annotations` | `opens`, `arm_overlay` | regression | no |
| `bundlemonitor` | `opens`, `activity_extras_recorded` | regression | no |
| `certificates` | `opens`, `details` | regression | no |
| `chucker` | `opens` (setup screen only: the sample has no Chucker interceptor) | regression | no |
| `collar` | `opens` (empty state only: the sample sends no events) | regression | no |
| `crashmonitor` | `opens` (empty state only) | smoke, regression | no |
| `crashmonitor` | `records_exception` | regression | no |
| `dbinspector` | `opens` | regression | no |
| `deeplinks` | `opens` | smoke, regression | no |
| `deeplinks` | `launch_example`, `unhandled_web_link`, `template_variant` | regression | no |
| `external` | `opens_appinfo` | regression | no |
| `external` | `opens_googleplay`, `opens_appgallery` | wip | no |
| `leakcanary` | `opens` | wip | no |
| `networkemulator` | `opens` | smoke, regression | no |
| `networkemulator` | `full_failure_rate`, `reset_defaults` | regression | no |
| `showkase` | `opens` | smoke, regression | no |
| `triggers` | `airplane_mode` | regression | no |
| `timber` | `opens` | smoke, regression | no |
| `timber` | `tagged_logs_shown`, `untagged_logs_hidden`, `log_file_delete`, `search_filters` | regression | no |
| `networkproxy` | `mock_rule_returns_body`, `mock_error_status_fails_the_call` | smoke, regression | no |
| `networkproxy` | `global_switch_off_bypasses_rules`, `rule_switch_off_bypasses_rule` | regression | no (see below) |
| `networkproxy` | `rule_validation`, `rule_delete`, `rule_persists_after_restart`, `body_editor_format` | regression | no |
| `networkproxy` | `recent_call_becomes_rule`, `clear_recent_calls` | regression, network | **yes** |

Not covered on purpose:

- **Clearing crashes and ANRs.** A recorded exception is covered; these are not. An ANR journey needs ANR monitoring
  on, and the sample's ANR listener calls `exitProcess`, so a slow emulator could end the flow early.
- **Google Play and AppGallery** (`wip`): on an emulator they fall back to an `https://` intent, and with no browser
  installed the app dies on an uncaught `ActivityNotFoundException`. Use a fixed CI image first.
- **LeakCanary** (`wip`): it forces a heap dump that can freeze a slow emulator.

Mock rules never reach the network, which is what keeps most flows hermetic. The two "switch off" flows do make a
real call in their second half. They wait for the call to finish, then assert that the mocked body is **not** shown,
which holds online (real response) and offline (failure message).

### Subflows

| Subflow | Does |
|---|---|
| `launch_clean` | Cold start with cleared data, waits for Sentinel's sheet. |
| `open_network_proxy` | From the open sheet, opens Network Proxy. |
| `reopen_network_proxy` | From the sample's main screen (scrolls up if needed), opens the sheet, then Network Proxy. |
| `open_tool` | From the open sheet, scrolls the tool list to `TOOL_NAME` (the exact button text, e.g. `Network`) and taps it. |
| `scroll_to_tool` | The scrolling half of `open_tool`, for flows that look at the button before tapping it (the app-leaving tools). |
| `assert_sheet_open` | Asserts the sheet is open (`bottomNavigation`). Don't use the "Sentinel" title: many screens have it. |
| `launch_warm` | `launchApp` without clearing data, then waits for the sheet. |
| `tap_on_main` | On the sample's main screen: scrolls to `TARGET_ID` (`DIRECTION` = `DOWN` or `UP`) and taps it. |
| `reopen_sentinel` | From the main screen (maybe scrolled down), opens the sheet again. |
| `dismiss_sentinel` | Closes the sheet to reach the sample's main screen. |
| `close_sentinel` | From the proxy list, goes back to the sample's main screen. |
| `enable_proxy` | Switches the proxy on and asserts it is on. |
| `add_mock_rule` | Creates a Mock rule. Env: `RULE_PATH`, `RULE_STATUS`, `RULE_BODY` (empty string for none). |
| `fetch_httpbin` | Scrolls to and taps the sample's "Fetch request details (HTTPBin)" button. |
| `format_body` | On the body editor, taps Format, from the toolbar or from the overflow menu. |

## Things that are easy to trip over

- **Sentinel opens its own sheet on every cold start of the sample.** After `launchApp` you land on the tools
  list, not the main screen. Use `open_network_proxy` right after launch, and `dismiss_sentinel` when you need
  the main screen.
- **`enabledSwitch` is used by the toolbar switch and by every rule row.** Pick the one you mean with
  `childOf: { id: "toolbar" }` or `childOf: { id: "recyclerView" }`. Do not combine `index` with `checked`:
  Maestro applies the index after filtering, so the assertion can look for a match that does not exist.
- **The main screen scrolls.** After `fetch_httpbin` the "Show manually now" button is off screen, which is why
  `reopen_network_proxy` scrolls up first.
- **The main screen draws under the status bar.** A button there counts as visible, but tapping it does nothing. After
  scrolling up, drag the content down a little before tapping, as `reopen_sentinel` does. `centerElement` doesn't work
  for this: "Show manually now" is near the top of the list and can never reach the middle.
- **Menu items are found by id** (`save`, `format`). The overflow menu is found by its description
  `"More options"`, which is English-only. `format` is shown in the toolbar only if there is room, so tap it
  through `format_body`.
- **`text:` is a regex, but an exact match also passes.** Paths with `*` (for example `/persist/*`) are written as
  is, which is also how `add_mock_rule` passes `RULE_PATH` to its assertion.

- **Tool buttons all have the id `buttonView`.** Select one by id plus text, or just call `open_tool`. The tool list is
  inside a 460dp sheet and the bottom bar and the round Tools button (`fab`) cover the lower rows. Never
  `tapOn: "<tool>"` or `scrollUntilVisible` for a tool: the first can hit the Tools button, the second swipes from the
  header and doesn't move the list. `open_tool` swipes inside the list in short steps, waits for it to stop, and taps
  the left part of the row.
- **Empty states are layouts, not text views.** `emptyStateLayout` is a `LinearLayout` and the text inside it has no id.
  Use `{text: "...", childOf: {id: emptyStateLayout}}`, never `{id: emptyStateLayout, text: "..."}`.
- **Toolbar titles repeat tool button labels** ("Logger", "Bundle monitor", ...). Anchor a title with
  `childOf: {id: toolbar}`, or assert an id that only exists on the tool's screen.
- **No flow may open the sample's Java screen before using another tool.** `JavaMainActivity` calls
  `Sentinel.watch()` again with a smaller tool set that stays until the next cold start, and its `TimberTool` resets
  the Timber tag filter.
- **Keep the release sample off the device.** `com.infinum.sentinel.sample` also handles `sentinelsample://`, so the
  deep-link flows get an "Open with" chooser. Uninstall it, or `adb shell pm disable-user --user 0
  com.infinum.sentinel.sample`.
- **`rightOf`, `below` and `above` pick the nearest match, which is not always the row you mean.** The Deep links rows
  all have a `launchButton`, and `rightOf` a link's text found Product 123's button for the Promo row. Use `index` when
  the rows are static and the relation is ambiguous.
- **Tools open in their own task.** `back` from the sample's deep link screen lands on the sample's main screen, not on
  the tool. Reopen the sheet (`reopen_sentinel`) and the tool before asserting on it.
- **Bundle monitor has two `BundleActivity` rows** (saved state, empty, and intent extras). Select the row by its type
  label (`typeView`), not by the class name. The details screen lists only nested bundles, so plain extras are not
  rows: assert the toolbar subtitle instead.
- **The Deep links variant editor prefills the path with the template** (`catalog/product/`). Type only the part that
  replaces the `*`.
- **Section headers are upper case** in the hierarchy (`USER CERTIFICATES`). Match them with `(?i)`.
- **The crash and ANR monitors are off by default.** A crash or ANR kills the sample (its handlers call `exitProcess`).

## Writing a new flow

1. One user journey per flow, ending with assertions on the outcome. Check values (`id` plus `text`), not only
   that something is on screen.
2. Start from `launch_clean` unless the journey is about persisted state.
3. Use `id:` selectors. No coordinates. No fixed delays: `assertVisible` and `tapOn` already wait up to 17 s, and
   `extendedWaitUntil` with a `timeout` covers longer waits.
4. Pair every `assertNotVisible` with an earlier `assertVisible` on the same selector. On its own it also passes
   when the id is misspelled.
5. No AI commands (`assertWithAI` and friends) in regression flows.
6. Run `maestro check-syntax`, then run the flow several times in a row. Then **prove it can fail**: skip the
   action step (for example leave out `enable_proxy`) and confirm the flow fails at its outcome assertion.
7. Tag it: `smoke` (fast, critical, also `regression`), `regression`, `network` (needs internet), `wip` and
   `quarantine` (both excluded by `config.yaml`; a flaky flow goes to `quarantine` with a ticket, not behind
   retries).

## What these flows cannot cover

Maestro cannot rotate the screen or kill the process while the app is in the background. These Network Proxy
behaviours need an instrumented or unit test instead:

- a rule's body surviving process death while the editor is open,
- the Method dropdown after a configuration change,
- the `Content-Type` header of a mocked response (the app only sees the body text).

## Troubleshooting

- **`Element not found: showSentinel` right after launch:** Sentinel's sheet is covering the main screen. See the
  first item under "Things that are easy to trip over".
- **Flows pass on one machine and time out on another:** check emulator RAM first, then CPU architecture and
  the system locale.
- **"Sentinel Sample isn't responding" dialog:** the emulator is starved. Two causes seen so far: too little RAM
  (1.5 GB), and the Mac's display being off or locked during a run, which throttles the emulator. Give it 3 GB or
  more and keep the display awake: `caffeinate -d -i -s maestro test .maestro/` (prevents display sleep and
  system sleep while it runs; do not lock the screen by hand).
- **Where to look after a failure:** the `--test-output-dir` folder has one folder per run, with step
  screenshots, logs and the view hierarchy. Without that flag Maestro writes to `~/.maestro/tests`.
