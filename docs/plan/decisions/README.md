# Decisions

Every design question of the mod and what holds for it, one row each. Code, commits and pull requests name a row as "roadmap question 177" or "question 177": the number is the row, and it never changes.

| Numbers | File |
| --- | --- |
| 1 to 100 | [001-100.md](001-100.md) |
| 101 to 200 | [101-200.md](101-200.md) |
| 201 to 300 | [201-300.md](201-300.md) |
| 301 to 400 | [301-400.md](301-400.md) |
| 401 to 500 | [401-500.md](401-500.md) |

What still waits for the author is picked out in [open-questions.md](../open-questions.md).

## How to read a row

- **Question** is what had to be decided, often in the author's own words.
- **What holds** is what the code does today. A part marked "the agent's own" or "open" is a default nobody has confirmed: build on it, and expect that it may change.
- **Step** is the step of [steps.md](../steps.md) or the file the row belongs to. **From** says who asked, and when.
- A newer row wins over an older one. Text ~~struck through~~ no longer holds.
- Questions 6, 10 and 23 are settled and stand in a list at the end of the first file. The numbers 50, 105, 113, 136, 137, 151 to 154, 238 and 239 were never used.

## How to add a row

1. Take the next free number and put the row at the end of the last file. After 500 comes a new file `501-600.md`, with a line in the table above.
2. Write what the code does under "What holds", with the class or the config value that does it.
3. When the row waits for the author's answer, add one line to [open-questions.md](../open-questions.md). When he answers, write the answer into the row and take the line out.
4. When a row overrules an older one, strike the old text through and name the new number there.
