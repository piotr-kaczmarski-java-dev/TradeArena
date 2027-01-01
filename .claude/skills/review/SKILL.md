---
name: review
description: Review the current changes for correctness, concurrency and failure modes, tests, and design. Reports findings without editing code. Use on /review or "review my code".
---

1. Look at `git diff` (staged and unstaged), or at the files or branch named in the request.
2. Review in this order and label each finding:
   - **Correctness** - wrong behaviour and edge cases (empty book, partial fill, duplicate message, zero quantity).
   - **Concurrency and failure modes** - races, crash, restart and redelivery, transaction boundaries.
   - **Tests** - missing scenarios, and tests that would pass without the change.
   - **Design** - naming, responsibilities, coupling, conflicts with an ADR. Only what matters.
3. For each finding: where it is, a concrete input or sequence that fails, and a suggested direction.
4. Separate what must be fixed before merging from what can wait.
5. Do not edit the code unless asked.
