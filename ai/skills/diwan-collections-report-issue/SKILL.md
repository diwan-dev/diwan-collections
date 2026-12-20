---
name: diwan-collections-report-issue
description: Prepares and files a bug report against Diwan Collections. Use when a Diwan Collections call fails or behaves differently from the docs or the Javadoc, or the user asks to report an issue.
---

# Report a Diwan Collections issue

## Security problems

If the problem is a vulnerability, do not file a public issue and never run `gh issue create`.
Tell the user to report it privately, as `SECURITY.md` in the diwan-collections repository says
(not a public issue, discussion or pull request), and stop.

## Steps

1. Reduce the failure to the smallest code that still fails.
2. Collect: Diwan Collections version, Java version or Android API level, and whether the code is
   Java or Kotlin.
3. Copy the full exception with its cause chain, not only the top message.
4. Scrub it (see below), write the report to a file, show it to the user, and file it only after
   they approve.

## Example

```bash
gh issue create --repo diwan-dev/diwan-collections \
  --title "sole(predicate) returns the wrong count in the exception" \
  --body-file issue.md
```

`issue.md`:

```markdown
**Diwan Collections version:** 0.1.0
**Java / Android:** Java 17

**Code:**
    EnumerableList.make("a", "b").sole(x -> true);

**Error (full cause chain):**
    ...

**Expected:** getCount() is 2.
**Actual:** ...
```

## Pitfalls

- Never include secrets, tokens, or data that holds personal information. Replace them with
  placeholders.
- Do not paste the whole project. A minimal example is faster to fix.
- Check the Javadoc and the docs page first. A read-only list throws
  `UnsupportedOperationException` on purpose, and `sole` throws on no match or many matches on
  purpose.
- In Kotlin, check that the call reaches the library and not a stdlib extension such as `first()`.
- A report about the docs or a skill goes to diwan-dev/diwan-docs or the issues of
  diwan-dev/diwan-collections.

Docs: pages under `docs/en/collections/` in https://github.com/diwan-dev/diwan-docs
