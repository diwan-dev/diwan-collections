# Diwan Collections for AI agents

This folder holds files a coding agent reads so it writes correct Diwan Collections code in your
project. Nothing here runs at build time, and nothing in it is needed at runtime.

| File | What it is |
|---|---|
| `AGENTS.md` | The rules file. Short: what Diwan Collections is, the entry points, the must and never rules, and where the docs live. |
| `skills/<name>/SKILL.md` | One task per skill, in the Agent Skills format (YAML frontmatter with `name` and `description`, then steps). A long skill also has `references/` files that it points to. |

Skills:

| Skill | Use it when |
|---|---|
| `diwan-collections-usage` | Adding the dependency, making a read-only list or keyed map, filtering or regrouping a map, finding items, slicing and chunking, aggregates, dot paths and whole-tree copies (`Arr`), JSON, lazy views, custom lists, handling the library's error codes, using it from Kotlin. |
| `diwan-collections-report-issue` | Filing a bug against Diwan Collections. |

The skill names start with `diwan-collections-` so they sit next to the skills of other Diwan
packages in one skills folder.

## Load them

1. Copy the rules into your project's agent file. Paste the body of `AGENTS.md` into your own
   `AGENTS.md` or `CLAUDE.md`, or reference this file from it.
2. Copy the skills you want into the folder your agent reads skills from. For Claude Code that is
   `.claude/skills/` in the project or `~/.claude/skills/` for every project:

```bash
cp -r ai/skills/* .claude/skills/
```

Other agents that support the Agent Skills format read the same folders from their own skills
directory. Each skill is one folder with one `SKILL.md`, and a long skill also has a `references/` folder next to it.

The guides in https://github.com/diwan-dev/diwan-docs (`docs/en/collections/`) stay the source of
truth. If a skill and a guide disagree, trust the guide and report the difference through the
`diwan-collections-report-issue` skill.
