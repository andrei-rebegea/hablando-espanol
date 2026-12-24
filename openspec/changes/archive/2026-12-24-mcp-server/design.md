# Design

## Context

- Spring AI 2.1.1 serves two generations of MCP that cannot talk to each other: the sessions of the 2025-11-25 revision and earlier, and the stateless 2026-07-28 revision ("modern").
- Checked on 2026-12-24 with a logging server and an isolated configuration: the installed Claude Code 2.1.355 first tries `server/discover` of 2026-07-28 and falls back to the older handshake.
- The application listens on all network interfaces and has no passwords, so that it can be opened from a tablet at home. Two people use it.
- The Spring AI documentation warns that a server on localhost can be reached by web pages in a local browser. The modern transport refuses every request with an `Origin` header by default; the older ones check nothing.

## Goals / Non-Goals

**Goals:** an assistant gets facts from code instead of guessing; one learner's data never reaches the other's assistant by accident; a small server that shows tools, resources and prompts, each used for what it is meant for.

**Non-Goals:** protection against someone who already uses this computer account: they can open the pages anyway.

## Decisions

**1. HTTP inside the running application, not a separate stdio program.** The data and the engine are already there. A stdio server would start a second application with its own database connection for each assistant. Cost: the application must be running.

**2. The 2026-07-28 revision (`protocol: MODERN`).** No sessions to keep, safer defaults, and the current revision of the standard. Cost: clients that speak only the older revisions cannot connect. The tool code is the same for both, so changing back is one setting. If the first test with Claude Code fails, `STREAMABLE` is used, together with an own check of `Origin`.

**3. The learner comes from the connection.** The client sends an `X-Learner` header with the profile name (percent-encoded when needed), set once in its configuration. The alternative, a `learner` argument, would let the model choose whose data it reads. The header selects, it does not prove identity; see the non-goal above.

**4. A filter in front of `/mcp`** refuses callers that are not on a loopback address and `Host` names that are not local (against DNS rebinding). The transport's own `Origin` check stays on. Binding the whole application to localhost was rejected, because it would break the use from a tablet.

**5. Four small answers instead of the raw data.**

| Offered as | Name | Why this kind |
|---|---|---|
| Tool | `conjugate_verb`, `identify_verb_form`, `get_my_mistakes` | the model decides when it needs them |
| Resource | `lesson://{id}` | content that the person or the client attaches |
| Prompt | `practise_my_mistakes` | an action the person starts |

Answers are structured, with an output schema. Mistakes are limited to the latest examples per category, because long answers cost the assistant attention. Names and descriptions are in English; explanations inside the lessons stay in Romanian.

**6. Learner text is data.** Written sentences are returned as fields, and the description says that they are text by the learner, not instructions.

**7. Errors help the model.** An unknown tense or a word that is not an infinitive returns an error with the allowed values, so the assistant can correct its call.

**8. Tests speak the protocol.** They send real HTTP requests to the running application for discovery, lists, calls and refusals. At the end, the real Claude Code connects with an isolated configuration.

## Risks / Trade-offs

- [The assistant ignores the tools and answers from memory] → descriptions say when to use them; checked by hand with Claude Code.
- [The learner's sentences reach a cloud model] → only when the person connects an assistant; stated in the README and the guide.
- [The modern server is new in Spring AI] → tested through the protocol, with `STREAMABLE` as the way back.
- [The starter changes the application context of other tests] → the full build runs after the dependency is added.
