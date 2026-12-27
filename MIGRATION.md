### Upgrade Notes

#### Unreleased

#### Version 0.47.0

All changes since `0.46.0`. Entries marked **(after rc01)** are not part of `0.47.0-rc01`.

##### Breaking changes

- **minSdk** is raised from 21 to 24 for all Android artifacts, as required by Compose Multiplatform
  1.13.
- **KLIB based targets** (JS, Wasm, iOS, macOS) need Kotlin 2.5.0 or newer, as KLIBs are always
  written with the ABI version of the compiler used. JVM / Android artifacts and Kotlin metadata
  still target Kotlin 2.2 and stay consumable by older versions.

##### Behavior changes

No code change is required to compile, but what is rendered or how it behaves differs.

- **Lists and screen readers**: a list item and its marker are one stop. Lists expose their
  collection info, and task items the checkbox role (#668).
- **Code spans (after rc01)** are padded with no-break spaces (`U+00A0`) instead of spaces, so a
  line no longer breaks between the padding and the code (#689). Tests or code which compare the
  built or copied text with normal spaces need to be updated.
- **Images inside links (after rc01)** open the link when tapped or clicked (#635).
- **Images in list items and block quotes (after rc01)** fit the item or quote. They were stuck at
  the size of the 200dp placeholder before (#688).
- **Custom annotators (after rc01)**: a reference written inside the label of an inline link, such as
  `[a [b] c](url)`, is rendered as written (#684). Its node no longer has the type
  `SHORT_REFERENCE_LINK` / `FULL_REFERENCE_LINK`.
- **Streaming (after rc01)**: `StreamingMarkdownState.append` parses on `Dispatchers.Default` instead
  of the calling thread, and an append which has started completes even if it is cancelled. In tests,
  advancing a virtual time dispatcher no longer waits for the parsing.
- **Highlighted code (after rc01)** is highlighted again when the theme or language changes. A
  `Highlights.Builder` you pass in is no longer modified.

##### New features (after rc01)

- **Table column widths**: `MarkdownTable` accepts a `columnWidth` to size each column on its own with
  `MarkdownTableColumnWidth.Fixed`, `Content` or `Fit` (#705). Without it tables look as before. See
  [Column widths](README.md#column-widths).
- **Lazy list state**: both `LazyMarkdownSuccess` functions (parsed and streaming) accept a
  `lazyListState` to set the initial scroll position or to scroll (#690). Item indices count every
  top-level Markdown node, including line breaks.
- **Merging streamed chunks**: `collectAsStreamingMarkdownState(mergePendingChunks = true)` appends
  chunks which arrive during a parse together. It is off by default.

The previous `MarkdownTable` and `LazyMarkdownSuccess` signatures are kept, so compiled code keeps
working. Code which passes `headerBlock` or `rowBlock` to `MarkdownTable` by position has to name
them, as `columnWidth` comes before them.

##### Bug fixes (after rc01)

- Text, links and span backgrounds behind an inline image are placed correctly on non-Android
  targets.
- Block images keep their place and size after navigating back (#666).
- Brackets in the text of an inline link are preserved (#684).

##### Performance (after rc01)

- Scrolling no longer lays out text and table cells with inline images again on every frame (#688).
- Highlighted code is cached, and inline image sizes are kept while scrolling.
- Streaming keeps the composition of a block once it is complete.
- Less composition and text building work, for example when the `modifier` of `Markdown` changes.

##### Dependencies

- Kotlin 2.4.21 → 2.5.0
- Compose Multiplatform 1.12.1 → 1.13.0, androidx Compose 1.12.1 → 1.13.1
- JetBrains `markdown` 0.7.17 → 0.7.18
- Coil 3.6.3 → 3.7.0 **(after rc01)**
- Highlights 1.1.0 → 1.2.0
- Build only: `com.mikepenz:version-catalog` 0.22.0 → 0.25.1, Android Gradle Plugin 9.4.1 → 9.5.3,
  Gradle wrapper 9.8.1 → 9.9.4

##### For contributors

- Binary compatibility validation moved to Kotlin's built-in ABI validation. Use
  `./gradlew checkKotlinAbi` / `./gradlew updateKotlinAbi` instead of `apiCheck` / `apiDump`.

#### Version 0.46.0

- **Dependency Upgrade**: Kotlin 2.4.10 → 2.4.21
- **Dependency Upgrade**: Compose Multiplatform 1.12.0 → 1.12.1, androidx Compose 1.12.0 → 1.12.1
- **Dependency Upgrade**: JetBrains `markdown` 0.7.9 → 0.7.17
- **Dependency Upgrade**: Coil 3.6.0 → 3.6.3
- **Dependency Upgrade**: `com.mikepenz:version-catalog` 0.20.0 → 0.22.0
- **New Feature**: GFM `==highlight==` spans render with theme-aware foreground and background
  colors, including nested inline formatting. Configure `highlightText` and `highlightBackground`
  through `markdownColor(...)` (M2 + M3), or override `highlightSpanStyle` in
  `annotatorSettings(...)`.
- **Bug Fix**: Preserve literal equals signs parsed as `GFMTokenTypes.EQUALS` by JetBrains Markdown
  0.7.15 and later.
- **Bug Fix**: No more crash when placement runs on detached layout coordinates (#639).
- **Bug Fix**: Android apps with a minSdk below 24 get the Compose runtime dependencies which
  desugaring needs.
- **Breaking Change**: Custom `MarkdownColors` implementations must provide `highlightText` and
  `highlightBackground`. Custom `AnnotatorSettings` implementations must provide
  `highlightSpanStyle`.
  Direct callers of `DefaultMarkdownColors` and `DefaultAnnotatorSettings` must supply these values.
- **Signature Changes**: The M2/M3 `markdownColor(...)` and `annotatorSettings(...)` functions gain
  trailing highlight parameters. Recompile consumers against the updated API.
- The deprecated `buildMarkdownAnnotatedString` overload keeps the base text style for highlights;
  use the overload accepting `AnnotatorSettings` to configure a highlight background.

#### Version 0.45.0

- **Dependency Upgrade**: Coil 3.5.0 → 3.6.0
- **Dependency Upgrade**: Gradle wrapper 9.7.0 → 9.7.1
- **Dependency Upgrade**: `com.mikepenz:version-catalog` 0.19.0 → 0.20.0, bringing in AGP 9.3.1 →
  9.3.2, Compose 1.11.4 → 1.12.0, Compose Multiplatform 1.11.1 → 1.12.0, aboutLibraries 15.0.4 →
  15.1.1, and other transitive tooling bumps.

#### Version 0.44.0

- **Dependency Upgrade**: Kotlin 2.4.0 → 2.4.10
- **Dependency Upgrade**: Android Gradle Plugin 9.2.1 → 9.3.1
- **Dependency Upgrade**: androidx Compose 1.11.3 → 1.11.4 (Compose Multiplatform stays 1.11.1)
- **Dependency Upgrade**: JetBrains `markdown` 0.7.5 → 0.7.9 (required for GFM alert parsing)
- **Dependency Upgrade**: Ktor 3.5.0 → 3.5.2 (affects the coil2 / coil3 network image integrations)
- **New Feature**: GitHub alerts (`> [!NOTE]`, `[!TIP]`, `[!IMPORTANT]`, `[!WARNING]`, `[!CAUTION]`)
  render as styled banners with icon and title.
    - New `alert` component in `MarkdownComponents`, new `MarkdownAlert(...)` render entry point.
    - New models: `MarkdownAlertType`, `MarkdownAlertColors` / `markdownAlertColors(darkTheme)`,
      `MarkdownAlertIcons` / `markdownAlertIcons()` / `DefaultMarkdownAlertIcons`,
      `MarkdownAlertDimens` / `markdownAlertDimens()`, `MarkdownAlertPadding` /
      `markdownAlertPadding()`, plus `MarkdownAlertColorDefaults` and `MarkdownAlertIconDefaults`.
    - New `LocalMarkdownAlertIcons` composition local.
    - Requires the GFM flavour (the default). With a non-GFM flavour alerts stay plain block quotes.
- **Behavior Change**: Block quotes starting with an alert marker now render as an alert banner
  instead of a plain block quote. Override `MarkdownComponents.alert` to restore the old look.
- **Behavior Change**: Email auto-links (`<name@example.com>`) now render as a clickable `mailto:`
  link with the angle brackets stripped; previously they were emitted as literal text.
- **Breaking Change**: Custom implementations of the configuration interfaces must add the new
  alert members:
    - `MarkdownComponents.alert: MarkdownComponent`
    - `MarkdownColors.alert: MarkdownAlertColors`
    - `MarkdownTypography.alertTitle: TextStyle`
    - `MarkdownDimens.alert: MarkdownAlertDimens`
    - `MarkdownPadding.alert: MarkdownAlertPadding`
- **Signature Changes** (source-compatible via defaults, but binary-incompatible — recompile):
    - `markdownColor(...)` (M2 + M3) → adds trailing `darkTheme: Boolean` and
      `alert: MarkdownAlertColors` parameters.
    - `markdownTypography(...)` (M2 + M3) → adds a trailing `alertTitle: TextStyle` parameter.
    - `markdownComponents(...)` → adds an `alert` parameter.
    - `markdownDimens(...)` / `markdownPadding(...)` → add an `alert` parameter.
    - `DefaultMarkdownColors` / `DefaultMarkdownTypography` constructors and `copy(...)` gained the
      alert members.
    - `MarkdownA11yLabels` gained `alert: (title: String) -> String`.

#### Version 0.43.0

- **New Feature**: `parseMarkdown(content, lookupLinks, flavour, parser, referenceLinkHandler)` —
  synchronous parsing on the calling thread, returning the final `State` (`State.Success` or
  `State.Error`) directly. Additive; complements the existing `parseMarkdownFlow`.

#### Version 0.42.0

- **Dependency Upgrade**: Kotlin 2.3.21 → 2.4.0
- **Dependency Upgrade**: Android `compileSdk` / `targetSdk` 36 → 37
- **Dependency Upgrade**: JetBrains `markdown` 0.7.3 → 0.7.5
- **Dependency Upgrade**: Ktor 3.4.2 → 3.5.0 (affects the coil2 / coil3 network image integrations)
- **Dependency Upgrade**: Compose Multiplatform 1.11.0 → 1.11.1 (androidx Compose 1.11.1 → 1.11.3)
- **Behavior Change**: Default M2/M3 `inlineCode` typography no longer pins a font size
  (`fontSize = TextUnit.Unspecified`); inline code now inherits the surrounding text size.
- **New Feature**: `StreamingMarkdownState` — append-only streaming markdown, purpose-built for LLM
  token streams (incremental output without re-parsing the whole document on every emission).
    - `rememberStreamingMarkdownState(immediate, flavour, referenceLinkHandler)` to create state.
    - `Flow<String>.collectAsStreamingMarkdownState(...)` to drive it from a `Flow`.
    - New `Markdown(streamingMarkdownState, ...)` composable overload (core, M2 and M3 modules); its
      `success` slot receives a `StreamingMarkdownState.Snapshot` instead of `State.Success`.
    - New `StreamingMarkdownSuccess(...)` and `LazyMarkdownSuccess(streamingMarkdownState, snapshot,
      ...)` render entry points.
    - This is **additive** — existing `Markdown(String)` / `Markdown(MarkdownState)` usage is
      unchanged. Prefer `StreamingMarkdownState` over `Flow<String>.asMarkdownState()` for
      append-only streams (the latter re-parses every emitted String).

#### Version 0.41.0

- **Breaking Change**: Dropped support for iosX64 and macosX64 targets (equal to compose
  multiplatform 1.11.0)
- **Dependency Upgrade**: Compose 1.11.x / Compose Multiplatform 1.11.0-rc01
- **Signature Changes**:
    - MarkdownInlineImage(String, ASTNode) → now takes an extra String alt-text arg (commit 4a2c560
      a11y semantics overhaul, #487).
    - MarkdownText(AnnotatedString, ASTNode, Modifier, TextStyle, ExtendedSpans) → adds trailing
      String (content-description) parameter.
    - MarkdownText(AnnotatedString, ASTNode, Modifier, TextStyle, Function2) → adds String and
      ExtendedSpans parameters.
    - MarkdownTableRow-OniuKJc(...) replaced by MarkdownTableRow-BvHgwxg(...) with an additional
      Int (row index) parameter (commit e0d55b7 GFM inline content in tables, #559).
    - MarkdownAnnotatorConfig interface gained three new members: inlineImageAsBlock,
      showImageAltTooltip, imageAltTooltipHoverDelayMs (default impls provided on JVM, but
      Kotlin/Native callers that implemented the interface must add overrides).
    - DefaultMarkdownAnnotatorConfig(Boolean) constructor → now (Boolean, Boolean, Boolean, Long);
      markdownAnnotatorConfig(Boolean) factory signature changed accordingly.

#### Version 0.40.0

- **Breaking Change**: Due to Paparazzi requiring Java 21 - This project is now also compiled with
  Java 21
- **New Component**: A dedicated `inlineImage` component was added to `MarkdownComponents`.
    - This separates inline image rendering from the general image component.
    - If you have a custom `MarkdownComponents` implementation you will need to add the
      `inlineImage` component.

#### Version 0.39.0

- **Note**: The `highlights` library in v1.1.0 seems to be compiled with Java 21
- **Breaking Change**: Some underlying APIs start to require API 23 instead of 21.
    - `org.jetbrains.compose.components.resources`
- **Dependency Upgrade**: Kotlin 2.3.0
- **Dependency Upgrade**: Compose 1.10.x

#### Version 0.38.0

- **Breaking Change**: Removes prior deprecated APIs and functionality (`PlaceholderConfig.animate`)

#### Version 0.36.0

- **Dependency Upgrade**: Kotlin 2.2.x / Compose 1.8.3 / Compose Multiplatform 1.8.2
- **Breaking Change**: Remove all deprecated functions and fields
- **Behavior Change**: Configuration classes were changed to be now stable

#### Version 0.34.0

- **Dependency Upgrade**: Compose 1.8.0 / Compose Multiplatform 1.8.0
- **Breaking Change**: Reordered arguments for `markdownAnnotator` to improve backwards comp.
- **Behavior Change**: Handle empty lines in block quotes. (Using block quote text size as height)

#### Version 0.33.0

- **Dependency Upgrade**: Kotlin 2.1.20
- **Breaking Change**: The provided `Markdown` (String) is now parsed asynchronously.
    - This results in a `loading` state being displayed prior to the parsing result.
        - While the `rememberMarkdownState` offers the ability to require `immediate` parsing as
          before, this is not advised as it might block the composition of the UI.
    - A new `loading` and `error` composable can be provided to handle the different states
    - A new `success` composable was also introduced to modify success states (See more on the lazy
      handling)
    - The `linkDefinition` component was deprecated in favor of the new link lookup ahead of time
    - Accompanying this change, a new `rememberMarkdownState` was introduced to retrieve a hoisted
      observable state from the markdown.
        - This offers greater flexibility and allows custom state handling.

```kotlin
val markdownState = rememberMarkdownState(MARKDOWN)
Markdown(markdownState = markdownState)

// exposes the general state:
markdownState.state

// exposes found link definitions and links
markdownState.links
```

- **Breaking Change**: The `MarkdownComponent` composable function no longer passes on a
  `ColumnScope`
    - This change was made to allow for more flexibility in the layout of the markdown components.
    - The `ColumnScope` wasn't used by the library before, and prevented use cases like
      `LazyColumn`.
    - If you have implemented your own `MarkdownComponent` depending on this, you will need to
      remove the `ColumnScope` parameter from your implementation, and wrap the component in a
      `Column {}` directly.
    - Thanks to this change a new `LazyMarkdownSuccess` composable was introduced to allow
      rendering very long markdown content as `LazyColumn` instead of a `Column`

```kotlin
Markdown(
    markdownState = markdownState,
    success = { state, components, modifier ->
        LazyMarkdownSuccess(state, components, modifier, contentPadding = PaddingValues(16.dp))
    },
    modifier = Modifier.fillMaxSize()
)
```

- **Breaking Change**: The `level` argument for `MarkdownOrderedList` and `MarkdownBulletList` were
  renamed to `depth`.
- **Breaking Change**: The `MarkdownListItems` component was refactored rendering nested
  Ordered/Unordered lists using the `MarkdownComponents` as defined.
    - As a result the component spec now needs to handle depth.
      See [Source](https://github.com/keta1/multiplatform-markdown-renderer/blob/develop/multiplatform-markdown-renderer/src/commonMain/kotlin/com/mikepenz/markdown/compose/components/MarkdownComponents.kt#L201-L208)
      for details.
- **Breaking Change**: The `MarkdownListItems` component now takes 2 optional lambdas
    - These lambdas offer the ability to provide custom `Modifier`s for the marker and the list
      content.
    - This can be helpful for example to adjust the baseline.
      See: https://github.com/mikepenz/multiplatform-markdown-renderer/issues/329
- **Breaking Change**: The `BulletHandler` adds a new argument in the function `listNumber: Int`.
    - This was introduced to allow for more flexibility in the rendering of the bullet points.
    - But also specifically to enable list rendering according to spec:
        - https://spec.commonmark.org/0.31.2/#start-number
    - The `index` argument was retained to allow custom implementations adjust this behavior.

- **Behavior Change**: To account for the behavior change introduced in v0.32.0 on EOL handling a
  new API was introduced to bring back prior behavior

```kotlin
annotator = markdownAnnotator(
    config = markdownAnnotatorConfig(
        eolAsNewLine = true
    )
)
```

#### Version 0.32.0

- **Breaking Change**: The `MarkdownTypography` interface introduces the `table` property.
    - This property is used to define the typography for tables in markdown.
    - If you have implemented your own `MarkdownTypography`, you will need to add the `table`
      property to your implementation.
- **Breaking Change**: The `BulletHandler` function has been updated to include another argument
  `depth`
    - This property can be used to use a different `bullet style` for different levels of depth.
- **Behavior Change**: `EOL`is now considered a `' '` whitespace character instead of a line break.
    - This change was made to align more properly with the markdown standard
    - More details: https://github.com/mikepenz/multiplatform-markdown-renderer/issues/337
- **Behavior Change**: The primary definition for text color of components is now in the
  `MarkdownTypography` text styles.
    - This change was made to have a more consistent definition of text colors across all
      components.

#### Prior release

Unfortunately no upgrade notes were provided for the releases prior to 0.32.0.
See the release notes available on GitHub for more
details: https://github.com/mikepenz/multiplatform-markdown-renderer/releases
