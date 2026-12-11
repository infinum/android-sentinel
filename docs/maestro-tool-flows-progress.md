# Checkpoint: Maestro tool flows

Companion to `docs/maestro-tool-flows-plan.md`. A new session can resume from this file alone.

Last updated: 2026-12-11 (status as of the user's request to record what passed once), mid-way through Tier 2 verification. Branch `release/2.1.0`. **Nothing is committed**: `.maestro/` changes and `docs/` are untracked.

## Decisions from the user

- **ANR observer bug (plan section 6):** not fixed in this work. The crash-monitor **Tier 2** flows (`uncaught_exception_recorded`, `clear`) and the `record_crash` subflow are **skipped**. The Tier 1 `crashmonitor/opens` flow exists (it only asserts the empty state).
- **Sample changes (plan section 5):** none. Chucker and Collar flows only assert the setup/empty state. No DbInspector sample DB, no `testTagsAsResourceId` change.
- **Emulator RAM:** approved restarting the emulator with 3 GB.

## Environment

- Emulator `Pixel_9_API_35_Android_15_` (AVD folder `Pixel_9_API_35.avd`, arm64, en-US). It was running with 1.5 GB and kept going `device offline`, so it was restarted at 3 GB with:
  `~/Library/Android/sdk/emulator/emulator -avd Pixel_9_API_35_Android_15_ -memory 3072 -no-snapshot-load -no-boot-anim &`
  (no data wipe). If Android Studio starts it again it will use 1.5 GB again.
- Maestro 2.0.10. A flow takes about 1 to 3 minutes even at 3 GB.
- Debug sample installed with `./gradlew :sample:installDebug`. A release sample (`com.infinum.sentinel.sample`) is installed too and also handles `sentinelsample://`, which can show a chooser in the deep-link flows.
- Scratch helpers (not in the repo, may be gone): `/private/tmp/claude-501/s/646183815691/scratchpad/{run1.sh,rep.sh,go.sh,hier.sh}`. `run1.sh <flows>` runs flows once with a 240 s limit and prints the first failure. `hier.sh` prints a compact `maestro hierarchy`.

## Findings (use them in the README and the final summary)

1. `scrollUntilVisible` can't scroll the sheet: it swipes from the screen centre, which is the header. The plan's fallback (`swipe from: id: nestedScrollView`) works but flings the list end to end, so **Huawei AppGallery and Google Play are never reachable with it**. `scroll_to_tool` swipes down from the list first, then moves up with short percent swipes (`50%,80%` to `50%,68%`, 600 ms) and waits for the fling to end with `waitForAnimationToEnd`.
2. The list runs under the bottom bar and the Tools FAB (`fab`, bounds about `[467,2077][614,2224]`). A tap on a row's centre near the bottom hits the FAB and does nothing. Maestro's `above` compares **top edges**, so `above: fab` is not enough. Fix: `open_tool` taps the left part of the row: `point: 10%,30%`.
3. **The existing `subflows/open_network_proxy.yaml` has the same bug on this emulator** (`tapOn: "Network Proxy"` right after `launch_clean` hits the FAB, `addRuleButton` never shows), so all 10 existing Network Proxy flows start with a broken step. Not changed (outside the plan). Fix is small: use `open_tool` with `TOOL_NAME: "Network Proxy"`. **Needs the user's call, and the existing flows haven't been re-run.**
4. Hierarchy facts: section headers are upper case in the hierarchy (`USER CERTIFICATES`), so use `(?i)`. Bundle monitor `typeView` shows `ACTIVITY SAVED STATE`, not "Activity Intent extras" as the plan says. `above`/`below`/`rightOf` take the nearest match.
5. Maestro 2.0.10 gotchas: `direction:` can't take a variable (hence the two branches in `tap_on_main`), and logs are cut off when piped to `head`. Use the exit code.

## Done

Subflows in `.maestro/subflows/` (all pass `maestro check-syntax`):

| File | Purpose |
|---|---|
| `scroll_to_tool.yaml` | Env `TOOL_NAME`. Scrolls the sheet list so the button is reachable, does not tap. |
| `open_tool.yaml` | `scroll_to_tool` plus the tap (`point: 10%,30%`). |
| `launch_warm.yaml` | `launchApp` without clearing, waits for `bottomNavigation`. Not used yet (the crash flows were its only users). |
| `assert_sheet_open.yaml` | `assertVisible: bottomNavigation`. |
| `tap_on_main.yaml` | Env `TARGET_ID`, `DIRECTION` (`DOWN` or `UP`). Scroll the sample's main screen to a control and tap it. |
| `reopen_sentinel.yaml` | From the main screen, scroll up, tap `showSentinel`, assert the sheet. |

**Tier 1** (`.maestro/flows/<tool>/opens.yaml`, 15 flows). Tags: smoke+regression for networkemulator, timber, showkase, deeplinks, crashmonitor. regression for chucker, collar, dbinspector, certificates, bundlemonitor, annotations, `external/opens_appinfo`. `wip` for leakcanary and `external/opens_googleplay`, `external/opens_appgallery`.
- **Status: written, each passed at least once, NOT done by the plan's definition.** The `scroll_to_tool` / tap changes came later; only annotations and the three `external/*` flows were re-run on the final version (they pass). `leakcanary/opens` passed once on the 1.5 GB emulator, before those changes.
- **Not yet done for any Tier 1 flow:** 3 passes in a row on the 3 GB emulator, and the "prove it can fail" check (skip the tap, expect failure at the screen assertion).

**Tier 2 flows written** (first run only, on the final subflows at 3 GB):

| Flow | Result of first run |
|---|---|
| `timber/tagged_logs_shown` | pass |
| `timber/untagged_logs_hidden` | pass |
| `timber/log_file_delete` | pass |
| `timber/search_filters` | **FAIL, being diagnosed**: `assertVisible messageView "Some info message"` right after `tapOn: id: search` + `inputText: "info"`. The toolbar has `search` > `search_bar` > `search_button` (desc "Search"). Look at the hierarchy and a screenshot after tapping `search` to see where the typed text goes (the search view may need a second tap, or `inputText` needs focus on an `EditText`). |
| `networkemulator/full_failure_rate` | **pass once** (126 s). The sliders are **not in the view hierarchy** (no id to select), so the flow drags them by position (`swipe: start: 50%,59% end: 99%,59%` for the fail slider, `50%,41%` for the delay slider), with a comment. The `(?s).*Simulated failure.*` match works. |
| `networkemulator/reset_defaults` | **pass once** (38 s). Same slider workaround. |
| `deeplinks/launch_example`, `unhandled_web_link`, `template_variant` | written, **never run**. Uses `rightOf` / `below` on `linkView` to pick the row. Watch for a chooser caused by the installed release sample. |
| `bundlemonitor/activity_extras_recorded` | written, **never run**. Check the row text and `nameView`. |
| `annotations/arm_overlay` | written, **never run**. May need an overlay permission. |
| `certificates/details` | written, **never run**. Taps `titleView` "knobtviker.com", expects toolbar "Certificate" and `sha256View`. |

## Tagging of unfinished flows

These Tier 2 flows are tagged `wip` (excluded by `config.yaml`) until they pass: `timber/search_filters`, `deeplinks/launch_example`, `deeplinks/unhandled_web_link`, `deeplinks/template_variant`, `bundlemonitor/activity_extras_recorded`, `annotations/arm_overlay`, `certificates/details`. When one passes 3 times in a row and is proven to fail, change its tag from `wip` to `regression`.

## Still to do

1. Diagnose and fix `timber/search_filters`. Run and fix the 3 Deep links, Bundle monitor, Annotations and Certificates Tier 2 flows (never run). The Network Emulator flows already pass once.
2. Tier 2 tagging: all `regression`, none `smoke` (plan section 3). Crash monitor Tier 2 stays out (see decisions).
3. For **every** new flow (Tier 1 and Tier 2): pass 3 times in a row, then prove it can fail by skipping its action step (plan section 7). Keep a list of which were proven.
4. Decide with the user about the `open_network_proxy` fix (finding 3). If agreed, switch it to `open_tool` and re-run the existing Network Proxy flows.
5. `.maestro/README.md`: **partly done** (intro, 3 GB RAM note, layout, subflow table, and the rules for tool buttons, empty states, toolbar titles, Java screen, upper-case headers). **Still missing:** the flow table (new flows, tags, offline or not). Original list for reference: flow table, layout, the new subflows, the Java-screen rule (no flow may open the sample's Java screen before using another tool), the empty-state selector rule (`{text: ..., childOf: {id: emptyStateLayout}}`), findings 1 and 2 (why `open_tool` swipes and taps at `10%,30%`), the 3 GB RAM requirement, and a note that the emulator must be started with `-memory 3072` if Android Studio started it with less.
6. Final check: `find .maestro/flows .maestro/subflows -name '*.yaml' -print0 | xargs -0 -n1 maestro check-syntax`, then one full `maestro test .maestro/` run.
7. Optional: `disable_sensor_triggers` subflow if shake or proximity opens the sheet unexpectedly (plan section 4). Not needed so far.
8. Summarise for the user. Tell them: the AppGallery and Google Play flows stay `wip` (plan section 4). The plan's open sample decisions (section 5) are untouched. Say which flows were not proven to fail.

## How to resume

```bash
adb devices                                    # an API 35, en-US emulator with 3 GB
./gradlew :sample:installDebug
maestro test .maestro/flows/timber/search_filters.yaml     # one flow
maestro test --include-tags=smoke .maestro/                # smoke set
```
