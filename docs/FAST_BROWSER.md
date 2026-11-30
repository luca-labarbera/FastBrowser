# Developer notes

The recommended build is `fossGeckoExcluded`. It uses the system WebView and installs as `dev.labarbera.fastbrowser.foss`. The browser uses native Android Views for its home screen. An empty local HTML document supports the existing tab and history lifecycle.

## Ad blocking

The blocker uses EasyList, EasyPrivacy and EasyList Italy by default. It loads a compiled cache when available or parses a bundled snapshot. The first parse can take time on slower TVs. The lists update every four days and can also be refreshed from settings. A failed download leaves the current filters and last successful update time intact.

The settings URL controls the primary list. The two additional lists are fixed. Native matching is serialized because the library populates internal caches during lookups.

## Build and checks

Install JDK 21 and Android SDK 36 and configure `JAVA_HOME` and `ANDROID_HOME` for your machine.

```sh
./gradlew :app:assembleFossGeckoExcludedDebug :app:testFossGeckoExcludedDebugUnitTest
```

The APK is written to `app/build/outputs/apk/fossGeckoExcluded/debug/app-foss-geckoExcluded-debug.apk`.

The unit tests cover remote activation of the search field, submitting an address, and home bookmark and history actions. With the debug APK already installed, the device test exercises the native filter engine, concurrent requests and cache retention after a failed update. It restores the primary list URL before finishing.

```sh
./gradlew :app:assembleFossGeckoExcludedDebugAndroidTest
adb -s SERIAL install -r app/build/outputs/apk/androidTest/fossGeckoExcluded/debug/app-foss-geckoExcluded-debug-androidTest.apk
adb -s SERIAL shell am instrument -w dev.labarbera.fastbrowser.foss.test/com.phlox.tvwebbrowser.AdblockChecks
```

## Fire TV fullscreen limitation

Some embedded players retain a scaled video surface when entering fullscreen after playback has started. On a TCL Fire TV, the fullscreen container covered 1920 × 1080 while the compositor displayed the video in a 1500 × 844 region. [Related upstream issue](https://github.com/truefedex/tv-bro/issues/265).

To reproduce, serve `tools/fullscreen-fixture/` over HTTP with a 16:9 `video.mp4` in that directory. Run `python3 tools/check_fullscreen.py SERIAL` during fullscreen playback to compare the video surface with the display resolution.

## Provenance

See the [third-party notices](THIRD_PARTY.md) for credits and license terms. This project is based on [TV Bro](https://github.com/truefedex/tv-bro) at commit `6cb4b7c`.
