# RimPilot

**Your Phone. Your AI. Your Rules.**

RimPilot is an independent Android AI assistant powered by OpenRouter, with optional on-device Android Accessibility tools.

## Project status

The original Android foundation and its Apache-2.0 notices have been imported. The Muse runtime, pairing and relay code have been removed from the active app. RimPilot now has a direct OpenRouter client, local permission-gated phone tools, Persian push-to-talk and text-to-speech, and optional encrypted chat history. This is an active development build, not a released or device-verified APK.

## Principles

- OpenRouter is the model gateway; the Android app connects directly over HTTPS.
- API credentials are encrypted locally with Android Keystore and are never committed.
- Screen contents are sent to the model only when the agent requests the screen-reading tool and the user has accepted the privacy disclosure.
- Persian push-to-talk input uses Android speech recognition, preferring on-device recognition where available. Voice input has a separate consent switch; otherwise the configured system recognizer may process audio externally.
- Assistant replies can be spoken with the installed Android Persian text-to-speech voice.
- Optional local chat history is off by default. When enabled, only user text and final assistant replies are encrypted on-device; screen snapshots and tool results are never persisted.
- Password fields are excluded from screen reading and text entry.
- Taps, swipes, opening apps and text insertion require an in-app confirmation.
- Blocked apps fail closed. There is no arbitrary shell, script, or remote command execution tool.

## Build

Requirements: JDK 17+, Android SDK platform 36, and Android Build Tools compatible with the Android Gradle Plugin version in gradle/libs.versions.toml.

Run: `./gradlew test assembleDebug`

## Source and notices

RimPilot is developed from the Apache-2.0-licensed MuseDive Android codebase. Reused components retain the upstream attribution and third-party notices. See LICENSE, NOTICE, and THIRD_PARTY_NOTICES.md.

Never publish API keys, signing credentials, device data, or private screen content in issues.
