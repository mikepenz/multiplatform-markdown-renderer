# Scroll benchmarks

Measures how much it costs to scroll a large Markdown document inside a `LazyColumn`, with the app in
[`sample/benchmark`](../benchmark). Frame times vary a lot on emulators, so prefer a physical device.

```bash
./gradlew :sample:macrobenchmark:connectedBenchmarkAndroidTest
```

To compare two states of the library, build each with its own application id and point the same test APK at both.
Alternate between them, as the load of the machine and the temperature of the device drift.

```bash
./gradlew :sample:benchmark:assembleBenchmark -Pbenchmark.idSuffix=base   # repeat with =change
./gradlew :sample:macrobenchmark:assembleBenchmark
adb shell am instrument -w -e target com.mikepenz.markdown.benchmark.base \
  com.mikepenz.markdown.macrobenchmark/androidx.test.runner.AndroidJUnitRunner
```
