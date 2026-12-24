![Download](https://img.shields.io/maven-central/v/com.infinum.sentinel/sentinel) ![Validate Gradle Wrapper](https://github.com/infinum/android-sentinel/actions/workflows/gradle-wrapper-validation.yml/badge.svg) ![Code analysis](https://github.com/infinum/android-sentinel/actions/workflows/code-analysis.yml/badge.svg) [![CodeFactor](https://www.codefactor.io/repository/github/infinum/android-sentinel/badge/master)](https://www.codefactor.io/repository/github/infinum/android-sentinel/overview/master)

### <img align="left" src="logo.svg" width="48">

# Sentinel

![UI](ui.png)

## Description

_Sentinel_ is a simple one screen UI that provides standardised entry point for tools used in
development and QA alongside device, application and permissions data.  
It's designed to be easily configured and expanded depending on needs and requirements of developers
and QA testers.

The project is organized in the following modules:

- `sentinel` - contains a single screen UI that provides visual information about device,
  application, permissions and tools
- `sentinel-no-op` - contains stubs for easy release implementation of UI package and any Tools
  included
- `tool-chucker` - contains a class wrapper for Chucker
- `tool-collar` - contains a class wrapper for Collar
- `tool-dbinspector` - contains a class wrapper for DbInspector
- `tool-leakcanary` - contains a class wrapper for LeakCanary
- `tool-appgallery` - contains a class wrapper for Huawei AppGallery
- `tool-googleplay` - contains a class wrapper for Google Play
- `tool-timber` - contains a class wrapper for Timber
- `tool-deeplinks` - contains the Deep links tool, built with Jetpack Compose
- `tool-networkemulator-okhttp` - contains a class wrapper for NetworkEmulator
- `tool-networkemulator-okhttp-no-op` - contains stubs for easy release implementation of the NetworkEmulator interceptor
- `tool-networkproxy-okhttp` - contains a class wrapper for NetworkProxy
- `tool-networkproxy-okhttp-no-op` - contains stubs for easy release implementation of the NetworkProxy wrapper
- `tool-showkase` - contains a class wrapper for Showkase
- `tool-showkase-no-op` - contains stubs for easy release implementation of the Showkase wrapper
- `sample` - a sample app for testing and developing


## Table of contents

* [Requirements](#requirements)
* [Usage](#usage)
* [Getting started](#getting-started)
* [Contributing](#contributing)
* [License](#license)
* [Credits](#credits)

## Requirements

This plugin has been written in Kotlin but works both inside Kotlin and Java projects. Minimum
required API level to use _Sentinel_ is *24*. Apps need Kotlin 2.3 or newer and compileSdk 37.
_Sentinel_ is built with and for AndroidX projects.

## Usage

To include _Sentinel_ in your project, you have to add buildscript dependencies in your project
level `build.gradle` or `build.gradle.kts`:

**Groovy**

```groovy
buildscript {
    repositories {
        mavenCentral()
    }
}
```

**KotlinDSL**

```kotlin
buildscript {
    repositories {
        mavenCentral()
    }
}
```

Then add the following dependencies in your app `build.gradle` or `build.gradle.kts` :

**Groovy**

<!-- 
    If format of version definition is changed, make sure to update `generateReadme` task
-->
```groovy
def sentinelVersion = "2.1.0"
debugImplementation "com.infinum.sentinel:sentinel:$sentinelVersion"
releaseImplementation "com.infinum.sentinel:sentinel-no-op:$sentinelVersion"
```

**KotlinDSL**

```kotlin
val sentinelVersion = "2.1.0"
debugImplementation("com.infinum.sentinel:sentinel:$sentinelVersion")
releaseImplementation("com.infinum.sentinel:sentinel-no-op:$sentinelVersion")
```

Basic tools are provided inside the main package but depending on requirements you might want to add
specific tools:

**Groovy**

```groovy
debugImplementation "com.infinum.sentinel:tool-chucker:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-collar:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-dbinspector:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-leakcanary:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-appgallery:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-googleplay:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-timber:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-deeplinks:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-networkemulator-okhttp:$sentinelVersion"
releaseImplementation "com.infinum.sentinel:tool-networkemulator-okhttp-no-op:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-networkproxy-okhttp:$sentinelVersion"
releaseImplementation "com.infinum.sentinel:tool-networkproxy-okhttp-no-op:$sentinelVersion"
debugImplementation "com.infinum.sentinel:tool-showkase:$sentinelVersion"
releaseImplementation "com.infinum.sentinel:tool-showkase-no-op:$sentinelVersion"
```

**KotlinDSL**

```kotlin
debugImplementation("com.infinum.sentinel:tool-chucker:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-collar:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-dbinspector:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-leakcanary:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-appgallery:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-googleplay:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-timber:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-deeplinks:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-networkemulator-okhttp:$sentinelVersion")
releaseImplementation("com.infinum.sentinel:tool-networkemulator-okhttp-no-op:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-networkproxy-okhttp:$sentinelVersion")
releaseImplementation("com.infinum.sentinel:tool-networkproxy-okhttp-no-op:$sentinelVersion")
debugImplementation("com.infinum.sentinel:tool-showkase:$sentinelVersion")
releaseImplementation("com.infinum.sentinel:tool-showkase-no-op:$sentinelVersion")
```

Tool wrappers are stubbed in `sentinel-no-op`, but the libraries they wrap (Chucker, Collar, DbInspector,
LeakCanary, Timber) are only exposed in debug. If your shared code uses one of them directly, for example
`ChuckerInterceptor` or `Timber.plant()`, add that library yourself (or its own no-op artifact) for release builds.

Now you can sync your project.

## Getting started

Create or inject an instance of _Sentinel_ in your Application class and start watching for
triggers:

```kotlin
Sentinel.watch(
    setOf(
        ChuckerTool(),
        CollarTool(),
        DbInspectorTool(),
        LeakCanaryTool(),
        AppGalleryTool(appId = "123456789"),
        GooglePlayTool(),
        TimberTool(allowedTags = listOf("EXAMPLE")),
        CertificateTool(userCertificates = listOf()),
        DeepLinkTool()
    )
)
```

A set of tools should be provided as a _watch_ parameter. This set of tools can be empty.

### App Startup

Under the hood Sentinel is using [App Startup library](https://developer.android.com/topic/libraries/app-startup) to initialize itself. 
If you are using [App Startup library](https://developer.android.com/topic/libraries/app-startup) in your project, you might encounter errors related to Sentinel's initialization.

To avoid errors simply add dependency to Sentinel's initializer in your initializer:

```kotlin
class SentinelInitializer : Initializer<Unit> {

    override fun create(context: Context) {
        Sentinel.watch(
            setOf(
                ChuckerTool(),
                DbInspectorTool(),
                GooglePlayTool(),
                TimberTool(),
            ),
        )
    }

    override fun dependencies(): List<Class<out Initializer<*>?>?> = listOf(
        com.infinum.sentinel.SentinelInitializer::class.java,
    )
}
```

If `Sentinel` is used before its initializer has run, the call is ignored and a warning is written to Logcat.

### Multiple processes

_Sentinel_ runs only in your app's default process. If your app has components in other processes
(`android:process`), your Application class also runs there. Calls to _Sentinel_ from those processes are ignored.

### Tools

_Sentinel_ provides several different levels of tools for a developer to implement.

#### Built in

- `AppInfoTool` - opens Android OS Settings page of the application in which _Sentinel_ was
  implemented
- `CrashMonitorTool` - monitors exceptions and ANR crashes of the application in which _Sentinel_
  was implemented
- `BundleMonitorTool` - monitors Bundle objects passed around the application mostly for size
  avoiding _TransactionTooLarge_ exceptions
- `Preference Editor` - by tapping any preference _Sentinel_ opens a screen where you can edit
  current value
- `CertificateTool` - opens a list of system and user provided X.509 certificates with details    
- `AnnotationsTool` - attach free-text notes to elements on the running app and copy them to
  the clipboard as JSON for a coding agent, or send them anywhere with your own exporter

#### Dependency wrappers

Depending of what you include as module dependencies, very specific tools are provided.

- `ChuckerTool` - a wrapper class that opens [Chucker](https://github.com/ChuckerTeam/chucker)
- `CollarTool` - a wrapper class that opens [Collar](https://github.com/infinum/android-collar)
- `DbInspectorTool` - a wrapper class that
  opens [DbInspector](https://github.com/infinum/android_dbinspector)
- `LeakCanaryTool` - a wrapper class that opens [LeakCanary](https://github.com/square/leakcanary)
- `TimberTool` - a wrapper class that opens [Timber](https://github.com/JakeWharton/timber) . Takes in an optional list of allowed tags for filtering logged messages per tag.
- `AppGalleryTool` - a wrapper class that opens Huawei AppGallery of a published application or a
  web page of the application if Huawei AppGallery is not found
- `GooglePlayTool` - a wrapper class that opens Google Play of a published application or a web page
  of the application if Google Play is not found
- `NetworkEmulatorTool` - a wrapper class that opens [NetworkEmulator](https://github.com/infinum/android-sentinel/tree/master/tool-networkemulator-okhttp). Enables user to modify network conditions.
- `NetworkProxyTool` - a wrapper class that opens [NetworkProxy](https://github.com/infinum/android-sentinel/tree/master/tool-networkproxy-okhttp). Lets the user alter the status code and body of API responses, or mock them, from inside the app. Requires the interceptor, see [Network Proxy](#network-proxy) below.
- `ShowkaseTool` - a wrapper class that opens [Showkase](https://github.com/airbnb/Showkase), Airbnb's
  Compose component browser. Requires additional setup, see [Showkase](#showkase) below.
- `DeepLinkTool` - lists the deep links the application declares in its manifest, and lets you build, save and launch
  variants of them with your own query parameters. Requires `tool-deeplinks`, see [Deep links](#deep-links) below.

##### Network Proxy

Add the interceptor to your OkHttp client, after Chucker if you use it, so Chucker records what the app
actually received:

```kotlin
OkHttpClient.Builder()
    .addInterceptor(ChuckerInterceptor(context))
    .addInterceptor(NetworkProxyInterceptor(context))
    .build()
```

Rules match on method and path with `*` as a one-segment wildcard, and either modify the real response
or mock it without hitting the network. Because the interceptor runs inside the process after TLS, it works
with certificate pinning. [tool-networkproxy-okhttp/README.md](tool-networkproxy-okhttp/README.md) covers
the details.

##### Showkase

Unlike the other wrappers, Showkase needs build configuration in your project, because its
annotation processor has to run over your own sources. The short version:

```groovy
debugImplementation   "com.infinum.sentinel:tool-showkase:$sentinelVersion"
releaseImplementation "com.infinum.sentinel:tool-showkase-no-op:$sentinelVersion"
debugImplementation   "com.airbnb.android:showkase:1.0.5"
debugImplementation   "androidx.compose.material:material-icons-core" // version comes from your Compose BOM
kspDebug              "com.airbnb.android:showkase-processor:1.0.5"
```

`material-icons-core` has no version in the snippet on purpose: it is managed by the Compose BOM, so
apply the BOM (`implementation platform("androidx.compose:compose-bom:<version>")`) in your app. If you
don't use a BOM, give the dependency an explicit version instead.

Use a variant-scoped `ksp` configuration such as `kspDebug`, never the project-wide `ksp`
configuration: that one applies the processor to every variant, production included.

Register the tool with your app's `@ShowkaseRoot` module:

```kotlin
Sentinel.watch(
    setOf(
        ShowkaseTool(MyRootModule::class),
    ),
)
```

[tool-showkase/README.md](tool-showkase/README.md) covers the full setup, flavored projects,
minified builds and troubleshooting.


#### Source abstractions

If you want to implement a different tool other than already packaged with a predefined type and
name, several are available.

- `NetworkTool` - a wrapper interface with a name *Network* for any network interceptors
- `MemoryTool` - a wrapper interface with a name *Memory* for any memory management tools
- `AnalyticsTool` - a wrapper interface with a name *Analytics* for any analytics collectors
- `DatabaseTool` - a wrapper interface with a name *Database* for any database viewers
- `ReportTool` - a wrapper interface with a name *Report* for any crash reporting tools
- `BluetoothTool` - a wrapper interface with a name *Bluetooth* for any Bluetooth loggers
- `DistributionTool` - a wrapper interface with a name *Distribution* for any release distribution
  channels
- `DesignTool` - a wrapper interface with a name *Design* for any design utilities

#### Independent implementations

An interface is provided named _Sentinel.Tool_ that requires implementation of a *String resource*
for a name and a _View.OnClickListener_. An optional icon *Drawable resource* can be supplied.
Implementing this interface enables any class to be provided as a tool in _Sentinel_.

```kotlin
interface Tool {

    @DrawableRes
    fun icon(): Int? = null

    @StringRes
    fun name(): Int

    fun listener(): View.OnClickListener
}
```

### Triggers

_Sentinel_ observes several different trigger events, determining when to show up.
*Manual* trigger cannot be turned off but rest are configurable through _Sentinel_
settings except *Foreground* trigger when running on emulators. Trigger states will be persisted
between sessions.
*Upon first run, all triggers are enabled.*  
Only way to override default trigger behaviour is to explicitly set them in you application manifest.  
If declared, these will override any changes that user does on each application launch.  
Accepted values are *0* and *1* to disable or enable a trigger.  
Anything else will result in the same way like the metadata key isn't declared at all.
```xml
<application
    android:name=".SampleApplication"
    android:icon="@mipmap/ic_launcher"
    android:label="@string/app_name"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:supportsRtl="true"
    android:theme="@style/AppTheme">
  
    ...
  
    <meta-data
        android:name="com.infinum.sentinel.trigger.shake"
        android:value="1" />

    <meta-data
        android:name="com.infinum.sentinel.trigger.proximity"
        android:value="0" />

    <meta-data
        android:name="com.infinum.sentinel.trigger.foreground"
        android:value="0" />

    <meta-data
        android:name="com.infinum.sentinel.trigger.usb_connected"
        android:value="0" />

    <meta-data
        android:name="com.infinum.sentinel.trigger.airplane_mode_on"
        android:value="0" />

    ...
  
</application>
```

- `Manual` - used for manually triggering UI with _show()_
- `Shake` - default trigger to show UI, shake device to invoke
- `Proximity` - shows UI every time sensor detects _near_ state  
- `Foreground` - shows UI every time application goes into foreground
- `USB connected` - shows UI every time an USB cable is plugged in
- `Airplane mode on` - shows UI every time Airplane mode is turned on

### Formatters

Data gathered and presented by _Sentinel_ can be shared to any text compliant recipient
applications.
_Sentinel_ provides a few simple text formatters for easy integrations into other systems.
_Plain_ formatter is selected by default, but selecting any other is persisted between sessions.

- `Plain`
- `Markdown`
- `JSON`
- `XML`
- `HTML`

### Annotations

Attach free-text notes to elements on the running app, then export them so a coding agent can
apply the changes.

- Navigate the host app to the screen you want to annotate **first**, and scroll to the part you
  want to annotate. Once capture is armed it consumes every touch, so the app can't be navigated
  or scrolled until capture stops. See below.
- Open **Tools** and tap **Annotations**, then **Enable annotations** (or **Start annotating**
  once notes already exist). The whole Sentinel panel closes — not just the Annotations screen —
  and the live app returns with capture armed. Tap any element to select it and write a note.
- Tapping the already-selected element widens the selection to its parent, so a note can target a
  whole card rather than the label inside it.
- While capture is armed the overlay consumes every touch, including scrolls, so the host app
  can't be navigated or scrolled. To annotate a different screen or a part further down, stop
  capture with the draggable **✕** control, navigate or scroll, then re-arm from **Tools** >
  **Annotations**. A long press on the **✕** reopens the
  Sentinel panel with capture still armed, instead of stopping it.
- Saved notes stay on screen as a numbered badge and an outline. They follow the element as the
  screen scrolls and are re-bound after navigating away and back. Tap a badge to edit or delete
  that note.
- The export button copies every unsent note to the clipboard as JSON. The destination can be
  changed: see [Export destination](#export-destination).
- Exported notes stay in the list, marked **Sent**, and are skipped by the next export. Editing a
  sent note's text makes it pending again. Delete notes one by one, or clear them all from the
  toolbar.
- A note stays on its element only while the element shows the text it had when you captured it,
  so a note on a list row does not move to another row when the list recycles its views. A note on
  a label whose text changes, such as a counter, is hidden until the label shows that text again.
  Text fields with an id are the exception: the id alone keeps the note on them while you type.
- Notes live in memory only, for the app process's lifetime. Killing the process — including a
  plain app kill from Recents — discards every unexported note, so export before you do.

Each note records the element's type, its `R.id` resource entry name (Views), its position among
same-type siblings, the Activity and Fragment it belongs to and — for Compose — the composable
name, its `Modifier.testTag` and its `file:line`. The `text` field captures the element's live
visible text. For a View, that includes a filled-in field: the note carries what the field
currently shows. Password fields are the exception and contribute no `text` at all.

For Compose, `text` comes from the semantics tree, never from remembered state. Only displayed
text (`SemanticsProperties.Text`, such as a `Text` composable) is read.
The value typed into a Compose text field (`EditableText`) is never collected, password or not.

#### Compose support

Compose targets are resolved through the Compose tooling data API. Source locations require
`androidx.compose.ui:ui-tooling` on the debug runtime classpath:

```kotlin
debugImplementation("androidx.compose.ui:ui-tooling:$composeVersion")
```

From Compose 1.12, the runtime records source information only when a tool asks for it. Sentinel
asks for it at startup with `Composer.setDiagnosticStackTraceMode(ComposeStackTraceMode.SourceInformation)`.
This only affects compositions created after Sentinel starts, which is every screen when Sentinel
is set up in `Application.onCreate`. Sentinel runs only in debug builds, so release builds keep the
default.

Verified on device with Compose 1.12.1 (BOM 2026.09.00). Each note gets the composable path, such
as `CheckoutScreen>…>PrimaryButton>Button>…`, and the `file:line` of the tapped node.

**Limitation:** the selected element is the deepest named node under the tap. This is often a
framework node such as `ReusableComposeNode` at `Layout.kt:128`, not your own composable. Use
`targetPath` to find your composable, or give it a `Modifier.testTag`.

Without `ui-tooling`, or when the Compose version cannot be read, resolution falls back to the
hosting `ComposeView` instead of crashing. Give your `ComposeView` an id, so that this fallback is
still searchable:

```kotlin
ComposeView(context).apply {
    id = R.id.compose_root
    setContent { /* ... */ }
}
```

With an id set, the fallback note records `ComposeView` as its type and `compose_root` as its
`viewId`. Without an id, it records `AndroidComposeView` and nothing else to search by.

#### Export destination

`AnnotationsTool()` uses `ClipboardAnnotationExporter`, which copies the JSON to the clipboard
and labels the button **Copy to clipboard**. To send the notes somewhere else, such as an issue
tracker or a coding agent's API, pass your own `AnnotationExporter`. It supplies the button's icon
and label, and receives the finished JSON array and the number of notes in it:

```kotlin
class IssueTrackerExporter : AnnotationExporter {
    override fun icon(): Int = R.drawable.ic_upload
    override fun label(): Int = R.string.send_to_tracker

    override suspend fun export(context: Context, json: String, count: Int): String {
        withContext(Dispatchers.IO) { tracker.post(json) }
        return "Sent $count notes"
    }
}

Sentinel.watch(setOf(AnnotationsTool(exporter = IssueTrackerExporter())))
```

Return a short status message, or throw to report a failure; failed notes stay pending.
`export` is called on the main thread, so move network or disk work to another dispatcher. An
exporter that uses the network needs the `INTERNET` permission in your app: Sentinel itself does
not declare it.

### Crash monitor

_Sentinel_ has a built in default uncaught exception handler and ANR observer. If switched on in
settings, it will notify both in a form of a notification. Note that from Android 13 you need to give permission 
to the app to show notifications.
Once tapped on this notification, a screen with details is shown. A complete list of crashes is
persisted between sessions and available on demand.    
Methods to react on these crashes in a graceful way are provided in _Sentinel_.

```kotlin
Sentinel.setExceptionHandler { _, exception ->
    println("Exception happened: ${exception.message}")
    exitProcess(exception.hashCode())
}

Sentinel.setAnrListener { exception ->
    println("ANR happened: ${exception.message}")
    exitProcess(exception.hashCode())
}
```

Pass `null` to `setExceptionHandler` to go back to the handler that was installed before _Sentinel_.

### Bundle monitor

_Sentinel_ monitors Bundle objects passed around the application mostly for size limit of 500kB,
thus avoiding _TransactionTooLarge_ exceptions.  
In settings there are options to notify inside a running session, toggle specific variants or set
the limit of Bundle size.  
This monitor feature runs automatically for every _Activity_ but if you wish to disable monitoring
for a specific screen, you can do so in the _AndroidManifest.xml_ by adding a _meta-data_ node.
```xml
<activity
    android:name="com.example.ui.main.MainActivity"
    android:exported="false">
    <meta-data
      android:name="@string/sentinel_infinum_monitored"
      android:value="false" />
</activity>
```

### Deep links

The Deep links tool lives in its own module. Add it to your debug build; the `DeepLinkTool` stub for release builds is
already in `sentinel-no-op`:

```kotlin
debugImplementation("com.infinum.sentinel:tool-deeplinks:$sentinelVersion")
```

If testers get another build type with `sentinel`, such as a `qa` or `staging` build from Firebase App Distribution,
add the tool to that build type too, for example with `qaImplementation(...)`. Builds that use `sentinel-no-op` get
the stub, and the tool doesn't appear in them.

<!-- TODO: generateReadme only fills in Sentinel's own version. Extend it to read composeBom and navigation3 from
     gradle/libs.versions.toml, so this note can't fall behind a dependency update. -->
The tool is built with Jetpack Compose 1.12 and Material 3 1.4 (Compose BOM 2026.09.00) and Navigation 3 1.2, so
`tool-deeplinks` brings them into your debug build; `sentinel` doesn't. If your app also uses Compose, Gradle resolves
the higher of the two versions, so your debug build can run a newer Compose than your release build.

_Sentinel_ reads the intent filters declared in the application's manifest and lists the deep links they accept (content and file schemes,
MIME-type filters and non-exported screens are left out), grouped by the screen that declares them. Add `DeepLinkTool`
to the watched tools:

```kotlin
DeepLinkTool(
    exampleLinks = listOf(
        DeepLinkTool.ExampleLink("myapp://product/123?ref=push", "Product 123")
    )
)
```

Example links are optional. Use them for links with realistic IDs or parameters that the manifest can't describe.
They are listed in an "Example links" section above the declared links.

For every link you can:

- create variants with your own query parameters, and fill in pattern links such as `/product/*`. Variants are saved
  on the device. Pattern links (templates) can't be launched, copied or shared as they are: you launch, copy and share
  them through a variant that fills them in.
- launch the link the way a tap in another app would ("Real tap"), or, for web links, directly into the application ("Open in this app"). Web links ask which one; other links open with Real tap.
  A link whose screen lacks the `BROWSABLE` category can't take a Real tap, so it opens in the application directly.
  The variant editor's Launch action saves the variant and launches it in one step.
- see warnings for declarations that break real links, such as a missing `DEFAULT` or `BROWSABLE` category, a link
  declared by two screens, or a disabled screen
- open a breakdown of the link's parts, and copy or share it
- on Android 12 and later, see whether a web link's domain is verified, and open the system link settings

When you test with the tool:

- Every launch from the tool is a warm start, because the application is already running. To test a cold start, copy
  the link, force-stop the application in Settings > Apps > (the application) > Force stop, or with
  `adb shell am force-stop <applicationId>`, then open the link from another app, such as a notes or chat app.
- Only one installed app can own a web link's domain or receive a custom scheme without a chooser. If a second build of
  the application is installed, for example a debug and a release build, links can open in that build instead.
- On Android 17 and later, `adb shell am start --debug-link -a android.intent.action.VIEW -d "<link>"` shows how the
  system resolved a link, including Dynamic App Links rules that the tool can't read.

## Contributing

We believe that the community can help us improve and build better a product.
Please refer to our [contributing guide](CONTRIBUTING.md) to learn about the types of contributions we accept and the process for submitting them.

To ensure that our community remains respectful and professional, we defined a [code of conduct](CODE_OF_CONDUCT.md) that we expect all contributors to follow.

For easier developing a `sample` application with
proper implementations is provided. If you wish to add a new specific dependency wrapper tool,
create a new module and set it up like the ones already provided. Then create a pull request.

We appreciate your interest and look forward to your contributions.

### Before a release

Run the [Maestro flows](.maestro/README.md) against the `sample` app and check that there are no regressions before
publishing a new version:

```bash
./gradlew :sample:installDebug
maestro test .maestro/
```

Fix or explain every failing flow before releasing. Flows tagged `wip` or `quarantine` are excluded by default.
The [Maestro README](.maestro/README.md) lists the requirements (emulator setup, Maestro version) and how to read
failures.

## License

```
Copyright 2020 Infinum

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

## Credits
Maintained and sponsored by [Infinum](http://www.infinum.com).

<p align="center">
  <a href='https://infinum.com'>
    <picture>
        <source srcset="https://infinum.com/brand/logo/static/white.svg" media="(prefers-color-scheme: dark)">
        <img src="https://infinum.com/brand/logo/static/default.svg">
    </picture>
  </a>
</p>
