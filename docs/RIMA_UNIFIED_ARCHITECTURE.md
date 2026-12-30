# RIMA Unified Architecture

**Status:** Proposed architecture (RFC), not yet implemented or device-verified.  
**Product identity:** RIMA — one personal assistant across Android and Windows.

## 1. Product direction

RIMA should feel like one assistant, not two unrelated bots. The current Android project (RimPilot) becomes the Android execution runtime. The existing Windows Jarvis project should be retained as the Windows execution runtime and integrated through a narrow adapter after its source is audited. The user sees one RIMA identity, one conversation, one memory, one task history, and one permission model.

The target experience is bidirectional:

- From Android, ask RIMA to do an approved task on the Windows PC.
- From Windows, ask RIMA to use an approved phone capability, such as checking a notification or preparing a message.
- Continue a conversation on either device without restating the context.
- Create scheduled tasks from either device and inspect, pause, edit, or cancel them from either device.
- Let RIMA choose the device that has the capability, is online, and has the required permission.

The Android and Windows programs remain separate local applications because each operating system owns its own permissions and device APIs. They share the RIMA identity and coordination layer; they should not be forced into one executable or one codebase.

## 2. High-level system

```text
                 RIMA identity / planner / policy
                              |
              Shared memory + task/event journal
                              |
                  RIMA Hub (authenticated)
                   /                    \
          Android connection       Windows connection
                 |                       |
        RIMA Mobile runtime       RIMA Desktop runtime
        (RimPilot-derived)        (Jarvis adapter)
                 |                       |
        Phone apps, contacts,     Windows apps, files,
        notifications, calls      browser, desktop actions
```

### RIMA identity and planner

- Owns the assistant name, Persian-first interaction, tone, voice preferences, model settings, and user-defined rules.
- Uses a pluggable model provider. The current Android implementation uses OpenRouter; the unified design must not hard-code one model.
- Builds a capability list from devices that are paired, online, and authorized.
- Routes tool calls to a device adapter. The model never receives a raw operating-system shell or unrestricted command executor.
- Distinguishes a proposed action from an action that has actually completed.

### RIMA Hub

The Hub coordinates devices; it is not a remote desktop and must not execute operating-system commands itself.

- Authenticates paired devices and maintains online/offline presence.
- Delivers encrypted task envelopes and sync events.
- Keeps task state consistent and prevents duplicate execution with an idempotency key.
- Supports reconnect and retry without silently repeating calls, messages, purchases, or destructive actions.
- Exposes one conversation/task timeline to both clients.

All device connections should be outbound authenticated TLS/WebSocket connections. Do not expose an unauthenticated listening port on the PC or phone.

## 3. Device runtimes

### Android — RIMA Mobile

Reuse the verified portions of the existing RimPilot Android foundation instead of rebuilding phone control:

- OpenRouter client and bounded tool-calling agent.
- Accessibility-based screen reading and UI actions, subject to user consent and blocked-app rules.
- Local app launching, gestures, text entry, notifications, voice input, and text-to-speech.
- A new device-sync client, shared-memory client, task inbox, and scheduler integration.
- A RIMA-branded conversation UI and device-management screen.

The phone remains the execution point for SIM-based calling and phone-local actions. A Windows command to call someone is routed to the phone; it does not pretend that the PC can directly operate the SIM.

### Windows — RIMA Desktop

Integrate the existing Jarvis project as a local runtime, preserving reusable code and its current working features after a source audit.

- Run as a tray application and, where justified, a user-approved background component.
- Register capabilities such as app control, file operations, browser tasks, notifications, and approved desktop automation.
- Report its availability and supported capabilities to the Hub.
- Accept only typed, allow-listed actions with arguments and per-action permission checks.
- Require confirmation for destructive file operations, sending external communications, purchases, credential use, or other consequential actions.
- Keep a local task queue so permitted local work can survive temporary network loss.

Do not add unrestricted PowerShell, arbitrary scripts, or a general remote-shell tool as an AI capability. Existing Jarvis code must be inspected before its runtime, language, or automation strategy is selected.

## 4. Shared long-term memory

RIMA needs a real memory system, not an ever-growing chat transcript.

Memory categories:

1. **Profile:** stable preferences, working style, language, and user-approved personal context.
2. **Semantic facts:** confirmed facts and their current validity.
3. **People and relationships:** user-provided contact details, relationship labels, communication preferences, and relevant interaction notes.
4. **Episodes:** important past events, conversations, decisions, and outcomes.
5. **Goals and projects:** objectives, plans, dependencies, and unresolved work.
6. **Procedures:** user-approved routines and successful workflows.
7. **Tasks and commitments:** reminders, follow-ups, scheduled actions, and their final status.

Every memory item should carry provenance and lifecycle data: identifier, category, source device, creation and observation time, optional expiry, confidence, sensitivity label, and whether the user confirmed it. RIMA must distinguish a confirmed fact from an inference, detect stale or conflicting facts, and ask before treating consequential inferences as truth.

### Memory flow

1. Extract candidate memories from a completed interaction.
2. Classify the candidate and its sensitivity.
3. Ask for confirmation when the information is sensitive, uncertain, or about another person and is not necessary for the immediate task.
4. Encrypt and store the approved memory.
5. Synchronize the encrypted event to the paired device.
6. Retrieve only relevant memories for a later task.
7. Allow the user to inspect, correct, export, or delete memories.

Raw call audio, raw screenshots, passwords, one-time codes, and payment credentials are not long-term memories. Call summaries or contact notes are stored only under an explicit privacy policy and user authorization.

### Cross-device storage model

Use local encrypted stores on both devices and an encrypted sync journal. Android can use Android Keystore; Windows should use Windows-protected credential/key storage. The Hub should store ciphertext for private memory payloads so it cannot read the memory content. Semantic retrieval should initially happen on the trusted clients; any future server-side index must be assessed separately for privacy leakage.

Resolve concurrent edits with versioned events and explicit conflict handling. Do not resolve contradictory personal facts solely by choosing the newest model-generated sentence.

## 5. Cross-device task protocol

Each task should contain a typed envelope:

- task ID and idempotency key;
- requested capability and target device (or capability-based routing);
- creation time, due time, expiry, and time zone;
- encrypted arguments and context;
- required permission/approval level;
- current state: drafted, awaiting approval, scheduled, dispatched, running, completed, failed, expired, or cancelled;
- result summary and execution device.

A capability router selects a device only if that device advertises the required capability, is reachable, and has authorization. If no suitable device is online, RIMA queues the task and tells the user it has not executed. For an irreversible action, reconnecting must not cause an automatic duplicate.

### Example

User on Windows: “RIMA, tomorrow at 10, call Ali and ask whether Thursday works.”

1. RIMA retrieves only the relevant, approved contact and meeting context.
2. RIMA creates a scheduled task targeting the Android phone, because the phone owns the SIM.
3. The task appears in both task lists.
4. At the due time, the phone checks connectivity, device permissions, and the configured approval policy.
5. The call is started only through a supported phone/telephony path. If the OS requires user interaction, RIMA asks for it instead of pretending the call started.
6. The outcome is summarized, stored according to the user's retention settings, and synchronized to Windows.

## 6. Scheduling and offline behavior

- Store schedule definitions centrally as encrypted task payloads plus the minimum routing metadata needed for delivery.
- Keep a local queue on each device for work that can safely run offline.
- Use task IDs and idempotency keys to make retries safe.
- Show timezone, next execution, target device, approval requirements, and last result.
- If the target device is offline, show **Waiting for device**; do not report success.
- If the PC is powered off, its local-only tasks cannot run. A server may queue them but cannot perform PC actions without the PC runtime online.
- If Android cannot legally or technically start an action in the background, notify the user and request an interaction or use a separately supported communication route.

## 7. Calls and autonomous conversation

Treat calling as its own subsystem, not just another accessibility tap.

- First implement call planning, contact resolution, time scheduling, user-visible status, and post-call summary.
- For SIM calls, integrate through supported Android Telecom pathways and verify capabilities on the target Android version and device. Becoming the default dialer or using Telecom connection APIs may be required for specific call-management use cases.
- Do not assume a normal third-party app can capture both sides of every cellular call. Full-duplex call audio and automatic background call initiation require a separate technical proof of concept.
- A controlled VoIP path may be evaluated separately if it is more reliable and available to the user.
- RIMA must identify itself as an AI assistant when speaking to another person. Recording or retention of call content requires appropriate notice, consent, and compliance with applicable law.
- A conversation plan should define the purpose, permitted topics, facts RIMA may disclose, questions it may ask, boundaries, and the point at which it must hand control back to the user.

Android platform references:
- [Foreground service types and phone-call requirements](https://developer.android.com/develop/background-work/services/fgs/service-types)
- [Background foreground-service restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start)
- [Android Telecom overview](https://developer.android.com/develop/connectivity/telecom)
- [InCallService and default phone app role](https://developer.android.com/reference/android/telecom/InCallService)

## 8. Suggested infrastructure

A Cloudflare-first implementation is a reasonable fit for the current RimNova ecosystem:

- **Worker:** authenticated HTTPS API, pairing, task validation, and routing.
- **Durable Object per account:** live WebSocket connections, device presence, ordered task coordination, and alarms for due-task dispatch.
- **D1:** structured task/device metadata and non-sensitive indexes. Private memory content stays encrypted.
- **R2:** optional encrypted attachments or larger event payloads.

The client devices should connect outward; no inbound port forwarding is needed. Keep the Hub behind an interface so it can be self-hosted on the user's available server if connectivity or regional access makes Cloudflare unreliable. Avoid making cloud availability a prerequisite for local device actions.

References:
- [Cloudflare Durable Objects and WebSockets](https://developers.cloudflare.com/durable-objects/concepts/what-are-durable-objects/)
- [Cloudflare Workers storage choices](https://developers.cloudflare.com/workers/platform/storage-options/)
- [Cloudflare WebSocket best practices](https://developers.cloudflare.com/workers/best-practices/)

## 9. Delivery plan

### Phase 0 — source audit

Locate and inspect the existing Windows Jarvis source, runtime, dependencies, actions, local storage, and current permissions. Map reusable functions before changing either project. Export or migrate any existing user-approved memory without copying secrets.

### Phase 1 — shared contract

Define device identity, pairing, capability manifests, task envelopes, task states, event IDs, and error semantics. Keep Android and Windows implementations behind the same typed contract.

### Phase 2 — identity and memory

Create the RIMA profile and encrypted memory store, migration rules, cross-device sync, conflict handling, memory manager, and one conversation timeline.

### Phase 3 — Windows integration

Wrap the existing Jarvis functionality in a permission-enforcing RIMA Desktop adapter. Add device presence, task inbox, result reporting, and authenticated pairing.

### Phase 4 — Android integration

Extend the RimPilot-derived Android app with the RIMA identity, device pairing, shared memory, task inbox, scheduling, and the ability to dispatch approved tasks to Windows.

### Phase 5 — orchestration

Enable phone-to-PC and PC-to-phone workflows, device selection, offline queueing, safe retries, and cross-device notifications.

### Phase 6 — calling

Run a separate feasibility prototype for SIM calling and full-duplex audio on the actual phone and Android version. Add the autonomous conversation loop only after that prototype proves the audio path and the consent/approval model.

### Phase 7 — release verification

Test with both devices online, either device offline, network interruption, duplicate delivery, permission revocation, app restart, schedule expiry, conflicting memory updates, blocked applications, and rejected approvals. Publish builds only after CI and physical-device tests pass.

## 10. Acceptance criteria

RIMA is not unified until all of the following are demonstrated:

- The same conversation and user-approved memories are available on both devices.
- A command from either device can be routed to the other device when that device is online and authorized.
- Task status and results synchronize without duplicate execution.
- The user can inspect, edit, delete, and export memory.
- Device permissions are independent and revocable.
- Offline tasks are visibly queued and never falsely reported as completed.
- No unrestricted shell or silent external communication is exposed to the model.
- Calling is reported as supported only for the exact telephony path verified on the test device.

## 11. Current verified baseline

The current RimPilot repository is an Android-only development foundation. Its architecture document says it has no always-on wake word or always-running background agent in this development version. It has no shared RIMA Hub or Windows runtime integration yet. The latest recorded Android workflow run at the time this RFC was written failed during Android SDK setup before unit tests or APK assembly; that failure must be fixed before treating the Android baseline as build-verified.
