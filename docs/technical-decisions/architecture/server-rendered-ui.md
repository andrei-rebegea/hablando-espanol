---
type: Technical Decision
title: "Server-rendered pages with htmx"
description: "Thymeleaf and htmx give in-place feedback without a JavaScript build or a separate API."
tags: [thymeleaf, htmx, css]
generated: { by: "claude-code/claude-opus-5-6", at: "2026-12-23T14:47:16Z" }
---

# Server-rendered pages with htmx

## Challenge

Exercises need instant feedback without a page reload. The rest of the application is simple pages.

## Decision

Thymeleaf templates, with htmx replacing one block of the page after each answer. No frontend framework and no JavaScript build.

## How it works

- The server returns the same template block for the full page and for an htmx request, so the markup exists once. Reviews reuse the block from drills.
- Without JavaScript the form still posts, and the server redirects back to the page.
- htmx is a Maven dependency (WebJar), not a file copied into the repository.
- One stylesheet serves both layouts: a single column on phones and tablets, two columns from 1100 px. The layout was chosen from three working mock-ups.

## A problem worth remembering

After an update, a browser kept showing the old stylesheet, which looked like a layout bug. The stylesheet URL now contains a hash of its content, so a changed file always has a new address.

## Alternatives considered

A single-page application (React or similar) would add a second build, an API and duplicated state for very little interaction.

## Trade-offs

An unfinished drill lives in the HTTP session and is lost on a restart. Each answer is already saved, so little is lost.

## Code and tests

- [drill.html](../../../src/main/resources/templates/drills/drill.html), [DrillController](../../../src/main/java/dev/hablandoespanol/drills/internal/DrillController.java), [app.css](../../../src/main/resources/static/css/app.css), [DrillPageTest](../../../src/test/java/dev/hablandoespanol/drills/internal/DrillPageTest.java)
