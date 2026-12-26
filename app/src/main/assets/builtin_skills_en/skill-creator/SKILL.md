---
name: skill-creator
description: Workflow guide for creating and improving Skills; use when the user wants to add a new skill or improve an existing one.
---

# Skill Creator

Use this workflow when the task is to create, improve, or maintain a Skill.

Skills live under the workspace directory `skills/<skill-id>/`. Agents discover and use them through the frontmatter of `SKILL.md` and the accompanying `scripts/`, `references/`, or `assets/` directories.

## Core Principles

1. Keep the frontmatter precise and concise, with clear trigger boundaries.
2. Keep the body short and focused on execution steps.
3. Put detailed reference material in `references/` to avoid bloating `SKILL.md`.
4. For recurring, error-prone operations, prefer capturing them as reusable scripts or templates.
5. Design for the real runtime environment: terminal, workspace files, built-in tools, and Android automation capabilities.

## Directory Structure

Every Skill must include `SKILL.md`, plus subdirectories as needed:

```text
skill-id/
├── SKILL.md
├── scripts/
├── references/
└── assets/
```

Create only the directories you actually need; do not leave empty directories.

## Frontmatter Specification

Keep only the following fields:

```yaml
---
name: my-skill
description: Explain what problem this skill solves and when it should be triggered.
---
```

Write `description` as a clear trigger contract:

- State the task type clearly.
- State the trigger signals or user intent clearly.
- Mention the specific environment or tools involved when relevant.

## Writing the Body

The body is written for an Agent, not as promotional material. Prefer including:

- Clear execution steps and boundary conditions
- Concise decision rules
- References to specific files or directories
- Explicit error handling

Avoid long background introductions, repeated common knowledge, and large reference material that belongs in `references/`.

## Choosing Supporting Resources

- `scripts/`: use when a process is fragile, the same code is rewritten repeatedly, or deterministic output is required.
- `references/`: use when you need protocol descriptions, field structures, or specification documents, and only a portion of the content is consulted on demand each time.
- `assets/`: use when you need templates, icons, or example files to copy or edit.

## Create and Update Workflow

1. Identify the recurring task this Skill should solve and typical user requests.
2. Decide what goes into `SKILL.md` and what goes into supporting resource directories.
3. Create or update files under `skills/<skill-id>/` (the id uses only lowercase letters, digits, and hyphens, and matches the directory name).
4. Write a clear `description` and concise steps; add supporting resources when necessary.
5. Read through and review; remove anything obvious, repetitive, or overly broad.
6. When asked to create or modify a Skill, write the actual files to the workspace rather than only giving a text explanation.
