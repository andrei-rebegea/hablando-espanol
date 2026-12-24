# Proposal

## Why

AI assistants know Spanish well but still make mistakes with verb forms, and they know nothing about the learner. The application has both: an engine that is right about verb forms, and a record of what the learner gets wrong. The Model Context Protocol (MCP) lets an assistant such as Claude Code use them, and it is one of the AI technologies this project is meant to show.

## What Changes

- **An MCP server inside the application**, at `/mcp`, for assistants on the same computer.
- **Tools:** conjugate a verb; recognise a written form; read the learner's mistakes and difficult verbs.
- **Resources:** the lessons, with their rules, examples and conjugation tables.
- **A prompt**, "practise my mistakes": the assistant builds exercises from the learner's mistakes and checks its verb forms with the tools.
- **Everything is read-only**, and an assistant sees only the learner named in its own configuration.

Out of scope: changing data through MCP, access from other devices, accounts or passwords, correcting sentences through MCP (an assistant can do that itself), and searching the lessons by meaning (that is the RAG change).

## Capabilities

### New Capabilities

- `mcp-server`: what AI assistants can read from the application, and who may connect.

### Modified Capabilities

None.

## Impact

- New module `mcp`; new dependency `spring-ai-starter-mcp-server-webmvc` 2.1.1, the Spring AI version already in use
- Uses the public APIs of `conjugation`, `curriculum`, `profile`, `review` and `writing`; no database change
- Learner data given to an assistant leaves the application. With a cloud assistant it leaves the computer, which the documentation must say plainly
- README, development guide and a new page in `docs/technical-decisions`
