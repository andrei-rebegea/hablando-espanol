# Tasks

## 1. Server and access

- [ ] 1.1 Add the starter and the `mcp` module with the setting to switch it off; verify with the module test, a discovery request over HTTP, and a context without the server
- [ ] 1.2 Add the filter for local callers and local host names; verify that another address, a foreign `Host` and any `Origin` are refused, and that the pages still open
- [ ] 1.3 Connect the installed Claude Code with an isolated configuration; verify that it reports the server as connected

## 2. Verb tools

- [ ] 2.1 Add `conjugate_verb`; verify the scenarios "One tense", "Verb outside the catalog" and "Not an infinitive" through the protocol
- [ ] 2.2 Add `identify_verb_form`; verify "fue" and "dormieron" through the protocol
- [ ] 2.3 Verify that every tool is listed as read-only and has descriptions for all arguments

## 3. Learner, lessons and prompt

- [ ] 3.1 Read the learner from the connection and add `get_my_mistakes`; verify with two learners, without a learner, with an unknown one, and with a name that is not ASCII
- [ ] 3.2 Add the lessons as resources; verify that all 46 are listed and that a2-04 contains its rule and table
- [ ] 3.3 Add the prompt; verify its text and the tool names in it

## 4. Finish

- [ ] 4.1 Try a real conversation in Claude Code with an invented learner; verify that it calls the tools, and write down what works badly
- [ ] 4.2 Document the setup and what leaves the computer in the README and the development guide; add a page to `docs/technical-decisions`, index and log; verify with the OKF validator and the link check
- [ ] 4.3 Run the full build and check that it needs no assistant and no model

## Workflow follow-up

- After groups 1, 2 and 3, stop and tell the owner what was interesting about MCP in that part. At the end, give a summary.
- Archive the change when the owner agrees.
