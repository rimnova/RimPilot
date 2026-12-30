# Security and privacy

- The API key is encrypted with AES-GCM; its AES key is generated and held by Android Keystore.
- Credentials are never placed in prompts, logs, or repository files.
- Screen text is sent to OpenRouter only after the user accepts the disclosure and the assistant explicitly invokes the screen-reading tool.
- Password fields are redacted by the Android Accessibility reader; text insertion refuses password fields.
- The user can block apps. Screen reading, tapping, swiping, scrolling and text entry fail closed whenever a blocked app is visible. Back, Home and opening a different permitted app remain available so the owner can leave a protected app.
- Taps, swipes, app launches, and text insertion require confirmation. When Accessibility is enabled, approval appears as a small Accessibility overlay over the target app; the fallback confirmation is shown in RimPilot.
- The model can call only the functions declared by RimPilot. No shell or arbitrary-code tool exists.
- Accessibility is optional and user-controlled; it can be disabled in Android Settings at any time.

Do not submit passwords, one-time codes, payment details, or other secrets to the assistant. Review OpenRouter's privacy and data-retention terms before using confidential information.

- Local conversation history is off by default. When enabled, only user-authored text and final assistant replies are encrypted with a separate Android Keystore key; tool calls, screen snapshots, screen text, and API credentials are excluded. The last 80 messages are retained. The user can disable history or clear it from Settings.
- Microphone access is requested only after the user taps the push-to-talk control. The user must separately accept the voice disclosure. RimPilot prefers Android on-device speech recognition when available; the configured system recognizer may otherwise process audio outside the device. Voice consent can be revoked in Settings.
- Text-to-speech uses the Android speech engine and does not send the assistant's reply back to OpenRouter. Persian voice availability depends on the installed Android TTS engine and voice data.
