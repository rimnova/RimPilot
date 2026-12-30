# Architecture

RimPilot is an Android application with five deliberately separated layers:

1. **Compose UI** — Persian chat, settings, model picker, privacy disclosures, and action confirmations.
2. **Agent** — a bounded tool-calling loop, conversation context compaction, cancellation, and user approval handling.
3. **AI gateway** — direct OpenRouter model discovery and chat completions using the OpenAI-compatible API.
4. **Phone adapter** — an allow-listed local Android Accessibility bridge for screen text, app launch, taps, swipes, scrolling, Back and Home.
5. **Voice adapter** — push-to-talk Android speech recognition and optional Android text-to-speech. On-device recognition is preferred when the OS reports it is available.

The model never receives Android service objects, shell access, or a generic command executor. Tool requests are checked against the allow-list and blocked-app policy. Taps, swipes, app launches and text entry require an explicit confirmation, shown over the target app when the Accessibility overlay is available.

Screen text is read only after the user separately accepts screen sharing and the model invokes `phone.get_screen`. Password fields are redacted. Raw screen snapshots and tool results are not persisted. Optional local conversation history is encrypted with a separate Android Keystore key and stores only user messages and final assistant replies.

The app connects directly to OpenRouter; there is no RimNova relay or Muse service dependency. Chat and voice sessions are user-initiated. RimPilot does not implement an always-on wake word or an always-running background agent in this development version.
