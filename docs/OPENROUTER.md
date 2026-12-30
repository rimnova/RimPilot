# OpenRouter integration

RimPilot uses the OpenAI-compatible API at https://openrouter.ai/api/v1.

- Model discovery: GET /models?supported_parameters=tools.
- Chat completions: POST /chat/completions with a selected model, message history, and local tool declarations.
- Tool calls are interpreted and executed on-device; the model provider does not execute Android actions.
- The model ID is configurable. Context limits, pricing, availability, and tool support are read from the current catalogue rather than assumed.
- The first implementation processes complete JSON responses (non-streaming) to keep tool-call handling and approvals deterministic.
