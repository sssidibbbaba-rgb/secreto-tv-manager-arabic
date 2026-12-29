# Secreto TV Manager changelog

This file describes this fork only. The entry below is prepared for release; it does not assert publication.
Original Tellyscope history remains in CHANGELOG.md, with its copyright and GPL-3.0 attribution preserved.

## 1.1.0-arabic — 2026-12-29

A local patched build from v1.1.0, made for one TV with no published release. Everything else is v1.1.0 as published.

- **Improved:** the Remote's volume. A tall slider down the right edge replaces the volume rocker; the percentage above it is the media volume read from the TV (`dumpsys audio`), set with `media volume --stream 3 --set` where the TV has it, `cmd media_session volume` after that, and volume keys as the last resort. With no level read, the slider shows no number and drags step the volume keys. Mute and every other key are unchanged.
- **Changed:** the diagnostic build's probes are gone. An Arabic send is one ADB_INPUT_B64 attempt again, and if it doesn't land the box says so in one line and points at the search button. No trace on screen.
- **New:** a magnifier in the remote's text box opens the TV's YouTube on the search results for the words typed on the phone, in Arabic or English, with no typing on the TV at all. It is reported as done only when YouTube is the app on screen afterwards.
- **Changed:** Arabic sends now try the three ways ADBKeyboard can be asked to commit text, each with its own marker letter (اا for ADB_INPUT_TEXT, بب for ADB_INPUT_B64, جج for ADB_INPUT_CHARS with an int array named chars), so one screenshot names the way that works.
- **Fixed:** the TV could be left on the ADB keyboard, which has no keys on screen: the keyboard to go back to is now worked out before the switch, can never be ADBKeyboard itself, and is put back and checked every time.
- **Fixed:** an Arabic send could be reported as sent when the TV's box had not taken it: the key helper answers "sent" as soon as its paste keys were injected. Every Arabic send now shows what the app actually saw under the text box.
- **Fixed:** Arabic still not landing with ADBKeyboard installed. The app now waits for the TV to attach a client to the ADB keyboard before sending, holds it 1.5 s after the broadcast so the commit can't be cut off, and shows what the shell said under the text box when it still fails.
- **Fixed:** the volume slider sat on the left when the app ran in Arabic. It is now pinned to the physical right edge in every language, which is where the hand and the drawing have it.
- **Fixed:** Arabic and other non-Latin text from the remote. Text past ASCII now goes through the ADBKeyboard app's `ADB_INPUT_B64` broadcast (https://github.com/senzhk/ADBKeyBoard), with the TV's input method switched to it for the send and its own keyboard put back afterwards. The key helper is still tried when the app isn't on the TV, and the remote says so instead of failing quietly.

## 1.1.0 — in development

Integrates original Tellyscope v0.16.0 (including its v0.15.x changes).

- More reliable pairing, reconnects after port changes and dropped links, and VPN/offline guidance.
- Private DNS validation and rollback; history restores original app, launcher, DNS and animation settings.
- Signed-list verification and protection against unsigned replacement.
- Remote touchpad, streaming app picker, volume improvements and physical RTL D-pad directions.
- App-store shortcuts, app-state actions, save-picker fixes and Fire TV improvements.
- Expanded monitoring and an advanced shell with change confirmation and no automatic history undo.
- Secreto branding, eight languages, fork-only metadata updater, signing and legal materials retained.
- Secreto TV Launcher appears first in the home-screen picker. The GitHub build resolves the latest stable APK and checks its checksum, signature, package and TV compatibility before installation.
- Light Ocean Blue uses pale cards and readable navy text, with a subtle Moroccan zellige background on key screens.

## 1.0.0 — 2026-11-02

First SecretoTools / Mohamed LALAH release candidate based on Tellyscope.

- Secreto TV Manager identity, existing project icon and Ocean Blue presentation.
- Eight languages: English, Arabic (RTL), French, Spanish, Hindi, Japanese, Russian and Simplified Chinese.
- First-run Welcome branding and a compact About & developer dialog with official SecretofNet YouTube and Instagram links, website and fork source links.
- Original credits, GPL-3.0 and third-party notices remain accessible in About.
- Optional update checks use only official SecretoTVManager releases; missing releases have a graceful state. Update offers open a release page, with no automatic APK download or installation.
- Fork-specific reporting, sharing and release history.
- Existing TV tools retained: ADB discovery, pairing and connection, remote, debloat with undo, apps, files, tweaks and monitoring. This is inherited functionality, not a claim that SecretoTools authored the original implementation.

Validation covers builds, automated tests and simulated layouts. No new physical-device compatibility or end-to-end TV testing is asserted.
