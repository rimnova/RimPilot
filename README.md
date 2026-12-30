# RimPilot

**Your Phone. Your AI. Your Rules.**

RimPilot is an independent Android AI assistant project built around OpenRouter and on-device Android capabilities.

## Project direction

- Replace the original Muse service integration with OpenRouter.
- Keep Android accessibility and local device actions as a separate, permission-gated capability layer.
- Support OpenRouter model discovery and model-specific tool calling.
- Keep API credentials on the device using Android's secure storage facilities.
- Require explicit user confirmation for sensitive device actions.

## Status

Initial repository bootstrap. The migration is in progress; this repository is not yet a release build.

## License and attribution

This project is being developed from the Apache-2.0-licensed MuseDive Android codebase. Original copyright notices, attribution, and third-party notices must remain intact for reused components. See [NOTICE](NOTICE), [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md), and [LICENSE](LICENSE).

## Security

Never commit API keys, pairing secrets, signing keys, or personal device data.
