---
type: Technical Decision
title: "Specifications first, with an AI assistant"
description: "Each change starts from a written specification, is implemented with Claude Code, and ends with passing tests."
tags: [openspec, claude-code, workflow]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Specifications first, with an AI assistant

## Challenge

An AI assistant writes code quickly. The risk is code that nobody asked for, or that nobody checked.

## Decision

Work in small changes with OpenSpec. Each has a proposal, a design, requirements with concrete scenarios, and tasks. The code follows, and the finished requirements become the project's specification.

## How it works

- **Roles.** Andrei Rebegea sets the goals and the constraints, chooses between proposed options and tests the application by using it. Claude Code proposes designs and writes most of the code, the content and these documents. Commits written with it say so.
- **Checks do not rely on the assistant's word:** an [independent reference](../quality/reference-oracle.md) for the engine, values from the official package for FSRS, startup validation for content, and a test for module boundaries. The [build on GitHub](../quality/automated-build.md) repeats the tests on a clean machine.
- **Feedback changes the product.** Explanations before exercises, sentences in context and the wide layout all came from using it.

## Trade-offs

Writing specifications takes time on small changes. Pure layout fixes are made without one.

## See also

- [Current specifications](../../../openspec/specs), [past changes](../../../openspec/changes/archive)
