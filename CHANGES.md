# Secreto TV Manager — local patched build (Arabic + volume slider)

This tree is the upstream `mohamedlalah/SecretoTVManager` source at tag **v1.1.0**
(GPL-3.0, a fork of Tellyscope, https://github.com/man15h/tellyscope), with the changes below.
The licence, NOTICE, original credits and upstream links are untouched.

## What this fork changes

1. **Arabic (and any non-ASCII) text over ADB.** New `adb/.../AdbKeyboard.kt`: text past ASCII is
   sent through the ADBKeyboard app (https://github.com/senzhk/ADBKeyBoard) with
   `am broadcast -a ADB_INPUT_B64 --es msg '<base64 UTF-8>'`. The app becomes the TV's input method
   for the send, waits until the TV reports the input method *and* an attached client, holds it 1.5 s
   after the broadcast so the commit cannot be cut off, then puts the TV's own keyboard back — worked
   out before the switch and never ADBKeyboard itself, so a TV can't be left without a visible
   keyboard. `Remote.type()` uses this path before the old key-helper path; `TypeReport` carries what
   the shell said. If the text still does not land, the app says so in one line and points at the
   search button below.
2. **Search button.** A magnifier in the remote's text box opens the TV's YouTube on the search
   results for the words typed on the phone, in any language, without typing anything on the TV:
   `am start -a android.intent.action.VIEW -d 'https://www.youtube.com/results?search_query=<URL-encoded>' -p <package>`.
   Success is read from `dumpsys activity activities` (`mResumedActivity`), not from the exit code.
   Same approach as upstream Tellyscope commit 6a0b168.
3. **Volume slider.** A tall vertical slider on the physical right edge of the remote replaces the
   volume rocker. The percentage is the media volume read from the TV (`dumpsys audio`,
   STREAM_MUSIC); setting goes `media volume --stream 3 --set`, then
   `cmd media_session volume --stream 3 --set`, then volume key steps. With no level read there is no
   number, and dragging steps the keys. Pinned right in RTL as well as LTR.

Version code is raised for each build; `versionName` stays `1.1.0` so the app's own update check does
not offer the official 1.1.0 back.

## Not included

The signing key is **not** in this tree and must not be. Builds for the same installation must be
signed with the same key, or Android refuses to install over the existing app.

## Building

```
export RELEASE_KEYSTORE=/path/to/keystore.jks
export RELEASE_KEY_PASSWORD=...
export RELEASE_KEY_ALIAS=...
./gradlew :app:assembleGithubRelease
```

Java 21 or newer (the project's CI uses 25), Android SDK with platform 37 and build-tools 37.
