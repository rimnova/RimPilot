# Architecture

RimPilot has four layers:

1. Compose UI for chat, settings, privacy disclosure, and confirmation dialogs.
2. A bounded agent loop that sends chat messages and OpenAI-compatible tool declarations to OpenRouter.
3. An OpenRouter HTTP client for model discovery and chat completions.
4. A local Android adapter that implements a small allow-list of device actions through Accessibility.

The language model never receives Android service objects, shell access, or a generic command executor. Tool requests are validated, checked against the blocked-app policy, and sensitive actions are paused for explicit user approval. The phone-action layer fails closed when Accessibility is unavailable.
