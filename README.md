<p align="center">
  <img src="branding/icon.png" width="104" height="104" alt="Fast Browser compass icon">
</p>
<h1 align="center">Fast Browser</h1>
<p align="center">A lightweight web browser for Android TV and Fire TV, built for the remote.</p>
<p align="center">
  <a href="https://github.com/luca-labarbera/FastBrowser/releases/latest">Download</a> · <a href="#screenshots">Screenshots</a> · <a href="#build-and-install">Build and install</a>
</p>

## Screenshots

![Fast Browser home on Fire TV with example bookmarks](docs/screenshots/home.png)

<details>
<summary>Browser controls and tabs</summary>

![Fast Browser tabs and centered toolbar on Fire TV](docs/screenshots/controls.png)

</details>

## Features

- Native TV home with an aurora theme, large controls and visible focus.
- Press **OK** on the home search field to open the system keyboard. Press **Back** to dismiss it.
- Tabs, bookmarks, history, downloads and per-site ad blocking controls.
- Built-in request blocking with EasyList, EasyPrivacy and EasyList Italy, with a bundled copy of the filters.
- Uses the device's built-in browser engine in the WebView build.

## Build and install

Get a signed APK from [GitHub Releases](https://github.com/luca-labarbera/FastBrowser/releases). Choose **Universal** if you're unsure, or **ARMv7** for a smaller APK on compatible 32-bit ARM devices.

Use **JDK 21** and **Android SDK 36**. The WebView build supports Android API 24 and later. It has been tested on a TCL Fire TV running Android 9.

```sh
./gradlew :app:assembleFossGeckoExcludedDebug :app:testFossGeckoExcludedDebugUnitTest
adb install -r app/build/outputs/apk/fossGeckoExcluded/debug/app-foss-geckoExcluded-debug.apk
```

Some embedded video players on Fire TV may fail to fill the screen in fullscreen mode. See the [developer notes](docs/FAST_BROWSER.md) for build details and known limitations.

## Contributing

Bug reports and pull requests are welcome. Read the [contribution guide](CONTRIBUTING.md) for the review process and the [privacy notes](PRIVACY.md) before sharing logs or screenshots.

## Credits and license

Fast Browser is maintained by Luca La Barbera.

See the [third-party notices](docs/THIRD_PARTY.md) for the aurora wallpaper, Outfit font, ad-blocking engine and filter lists.

Fast Browser is based on [TV Bro](https://github.com/truefedex/tv-bro) by Fedir Tsapana and retains its [source and redistribution license](LICENSE.md).
