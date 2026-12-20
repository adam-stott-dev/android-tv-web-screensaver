# Android TV Web Screensaver

An Android TV and Google TV screensaver that shows any web page full screen: a home
dashboard, a Home Assistant view, a photo frame site, a status board, anything with a URL.
It keeps itself up to date from this repository's releases.

- Choose the page with your remote, or send it from a computer with one adb command.
- Retries when the Wi-Fi isn't up yet, and recovers if the page crashes.
- Optional reload timer, page zoom, desktop mode, and remote control inside the page.
- Keeps logins and cookies, so pages that need a sign-in only need it once.
- Works with `http://` pages on your own network, such as `http://homeassistant.local:8123`.
- Updates through [android-app-auto-update](https://github.com/adam-stott-dev/android-app-auto-update).

## Install

1. Download the newest `web-screensaver-*.apk` from
   [Releases](https://github.com/adam-stott-dev/android-tv-web-screensaver/releases).
2. Install it on the TV. Either:
   - **adb** (below): `adb install -r web-screensaver-v1.0.0.apk`, or
   - put the APK somewhere the TV can download it and open it with an app such as
     *Downloader*, after allowing that app to install unknown apps.
3. Open **Web Screensaver** from the TV's apps, type the page's address, then **Preview**.

### Connecting adb to the TV

1. On the TV: *Settings → System → About*, select *Android TV OS build* seven times to turn on
   developer options.
2. *Settings → System → Developer options*: turn on *USB debugging* (and *Network debugging*
   if your TV lists it).
3. Find the TV's IP address under *Settings → Network & Internet*.
4. On your computer, with [Android platform tools](https://developer.android.com/tools/releases/platform-tools)
   installed: `adb connect <tv-ip>:5555` and accept the prompt on the TV.

## Make it the screensaver

Some TVs still have a menu for this: *Settings → System → Ambient mode / Screen saver*, or
use **Use as the screensaver** in the app. Google TV removed that menu, so there it takes one
command:

```sh
adb shell settings put secure screensaver_components io.github.adamstottdev.webscreensaver/.WebDreamService
```

Test it straight away:

```sh
adb shell am start -n com.android.systemui/.Somnambulator
```

The screensaver starts when the TV's screen saver timeout is reached. To change it (in
milliseconds; this is 5 minutes):

```sh
adb shell settings put system screen_off_timeout 300000
```

To go back to Google's ambient mode:

```sh
adb shell settings put secure screensaver_components com.google.android.apps.tv.dreamx/.service.Backdrop
```

## Settings

| Setting | | adb extra |
|---|---|---|
| Web address | The page to show. `https://` is added if you leave it out. | `--es url "https://..."` |
| Reload the page | Never (default), or every 5 minutes up to once a day. | `--ei refresh_minutes 60` |
| Page zoom | Fit to screen (default), or 50% to 200%. | `--ei zoom 125` (0 = fit) |
| Screen brightness | Full (default), or let the TV dim it, which is kinder to OLED screens. | `--ez keep_bright false` |
| Use the remote in the page | Off (default): any button closes the screensaver. On: the remote moves around the page, and Back closes it. | `--ez interactive true` |
| Desktop version of sites | Ask sites for their desktop layout. | `--ez desktop_mode true` |
| Clear website data | Signs out of every site and clears cached files. | |

Typing a long address with a remote is slow, so you can send any of these from a computer:

```sh
adb shell am start -n io.github.adamstottdev.webscreensaver/.SettingsActivity \
  --es url "https://example.com/dashboard" --ei refresh_minutes 60
```

If your page needs a key or password, put it in the address the first time or sign in from
**Preview**. The page's cookies are kept, so you don't need to do it again.

## Updates

The app checks this repository's releases once a day, downloads new versions in the
background, and offers them when you open it. **Update now** hands the APK to Android, which
asks you to confirm; your settings are kept. Turn automatic checks or beta versions on and off
in the app's *Updates* section.

Android needs your OK once before the app can install updates. Many TVs have no screen for
that, so run:

```sh
adb shell appops set io.github.adamstottdev.webscreensaver REQUEST_INSTALL_PACKAGES allow
```

To get a short message about new versions while you're using other apps (it never appears
over the screensaver):

```sh
adb shell appops set io.github.adamstottdev.webscreensaver SYSTEM_ALERT_WINDOW allow
```

## Building

Needs JDK 17 and the Android SDK.

```sh
./gradlew assembleDebug
```

Debug builds install as `io.github.adamstottdev.webscreensaver.debug`, next to the released
app, and don't update themselves.

## Releases

Every merge to `main` builds a signed APK and publishes it as the next
[GitHub release](https://github.com/adam-stott-dev/android-tv-web-screensaver/releases)
(see `.github/workflows/build.yml`). Pull requests are built and checked, with a test APK
attached to the workflow run.

The version is `MAJOR.MINOR` from `version.txt` plus the next patch number, so `1.0` gives
`v1.0.0`, `v1.0.1`, and so on. Edit `version.txt` to start a new minor or major version.

### Signing key

Releases must always be signed with the same key, or installed copies can't update. Make one
once and keep a backup somewhere safe:

```sh
keytool -genkeypair -v -keystore release.jks -alias release -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 release.jks   # macOS: base64 -i release.jks
```

Then add these repository secrets (*Settings → Secrets and variables → Actions*):

| Secret | |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | The base64 output above |
| `SIGNING_KEYSTORE_PASSWORD` | The keystore password |
| `SIGNING_KEY_ALIAS` | `release` |
| `SIGNING_KEY_PASSWORD` | The key password (the same as the keystore password unless you chose another) |

Without them, merges are still built and checked but nothing is published.

### Forks

A fork's workflow builds the app to update from the fork's own releases. To build one by
hand that does the same, pass `-PupdateRepo=owner/repo`.

## Licence

MIT
