---
type: Technical Decision
title: "Decisions in Open Knowledge Format"
description: "These documents are Markdown files with OKF metadata, readable by people on GitHub and by AI agents without extra tools."
tags: [okf, documentation]
sources:
  - id: okf
    title: "Open Knowledge Format specification, version 0.3"
    resource: https://github.com/open-knowledge-format/open-knowledge-format/blob/main/SPEC.md
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Decisions in Open Knowledge Format

## Challenge

The reasons behind decisions were spread over design documents, commits and conversations. They should be easy to read for a visitor and easy to load for an AI agent.

## Decision

One file per decision or algorithm, in Open Knowledge Format 0.3[^okf]: plain Markdown with a small metadata block and an index.

## How it works

- `type`, `description` and `tags` let an agent choose what to read before opening it.
- `sources` lists external material a document relies on.
- `generated` says who wrote the text. `verified` will be added when a person has reviewed it; until then the documents count as unverified, which is accurate.
- Links go to the real code and tests, so claims can be checked.

The files could later be offered to assistants through the [MCP server](../ai/mcp-server.md), like the lessons.

## Alternatives considered

- **Architecture Decision Records.** A well-known convention with a similar structure, but without standard metadata for sources and review.
- **A wiki.** It would live outside the repository and drift away from the code.

## Trade-offs

OKF is new and still below version 1.0, so it may change. The files remain ordinary Markdown.

[^okf]: Open Knowledge Format specification, version 0.3
