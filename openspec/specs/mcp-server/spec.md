# mcp-server Specification

## Purpose

Lets AI assistants on the same computer use the conjugation engine, the lessons and one learner's mistakes through the Model Context Protocol, without being able to change anything.

## Requirements

### Requirement: Conjugating a verb
The server SHALL offer a tool that returns the forms of a Spanish verb, for one tense or for all, by person. The answer SHALL say whether the verb is in the catalog or was conjugated as a regular verb.

#### Scenario: One tense
- **WHEN** an assistant asks for "dormir" in the preterite
- **THEN** it gets the six forms, with "durmieron" for ellos

#### Scenario: Verb outside the catalog
- **WHEN** the verb is not in the catalog
- **THEN** the forms are marked as conjugated by the regular pattern and not confirmed

#### Scenario: Not an infinitive
- **WHEN** an assistant asks for "mesa"
- **THEN** it gets an error that explains what is expected, and can try again

### Requirement: Recognising a written form
The server SHALL offer a tool that returns every verb, tense and person a written form can be. For a form that does not exist but follows the regular pattern of an irregular verb, it SHALL return the right form.

#### Scenario: Form with several readings
- **WHEN** an assistant asks about "fue"
- **THEN** it gets the readings of both "ser" and "ir"

#### Scenario: Invented form
- **WHEN** an assistant asks about "dormieron"
- **THEN** it learns that the form does not exist and that "durmieron" is right

### Requirement: Mistakes of the learner
The server SHALL offer a tool that returns the learner's written mistakes by category, with recent examples, the verbs missed in drills, and how many reviews are due. Uncertain and reported corrections SHALL be left out.

#### Scenario: Learner with mistakes
- **WHEN** the learner has five preposition mistakes and two pronoun mistakes
- **THEN** both categories are returned with their counts and examples, prepositions first

#### Scenario: Nothing recorded
- **WHEN** the learner has not practised yet
- **THEN** the answer says so, and is not an error

### Requirement: One learner per connection
The learner SHALL be set in the configuration of the assistant's connection, never by an argument of a tool. Without a learner, or with an unknown one, the tools for verbs and the lessons SHALL work, and the learner's data SHALL be refused with an explanation that does not name other learners.

#### Scenario: Two learners
- **WHEN** a connection is set up for one of two learners
- **THEN** no tool, resource or prompt returns data of the other

#### Scenario: No learner configured
- **WHEN** a connection without a learner asks for mistakes
- **THEN** it gets an explanation of how to set the learner

### Requirement: Lessons as resources
The server SHALL offer every lesson as a resource with its title, theme, rules, examples and conjugation tables.

#### Scenario: Reading a lesson
- **WHEN** an assistant reads the resource of lesson a2-04
- **THEN** it gets the rules for o > ue and the table with "puedo"

### Requirement: Prompt for practising mistakes
The server SHALL offer a prompt that asks the assistant to practise the learner's most frequent mistakes, in Romanian with Spanish exercises, and to check verb forms with the tools.

#### Scenario: Prompt chosen
- **WHEN** the learner starts the prompt
- **THEN** the assistant receives instructions that name the tools for mistakes and for verb forms

### Requirement: Read-only
Nothing offered by the server SHALL change data, and every tool SHALL be declared as read-only.

#### Scenario: Tools listed
- **WHEN** an assistant lists the tools
- **THEN** each one is declared as read-only

### Requirement: Only from the same computer
The server SHALL accept requests only from the same computer, addressed to a local name, and SHALL refuse requests sent by web pages. The pages of the application SHALL stay reachable as before.

#### Scenario: Another device
- **WHEN** a device in the same network calls the server
- **THEN** the request is refused, while the application's pages still open there

#### Scenario: Web page in the browser
- **WHEN** a web page sends a request to the server
- **THEN** the request is refused

### Requirement: Can be switched off
A setting SHALL switch the server off. The rest of the application SHALL NOT depend on it.

#### Scenario: Switched off
- **WHEN** the setting is off
- **THEN** the address of the server does not exist and all pages work
