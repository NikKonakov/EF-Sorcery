#!/usr/bin/env python3
"""Reads the log of the GameTest server, or of the game that plays by itself, and decides whether the run was clean.

"./gradlew runGameTestServer" already fails when the server crashes or a
GameTest fails. Three things it does not notice:

  1. The server ran no GameTest at all. Then "0 tests failed" means nothing.
     This script also names each failed GameTest with its message, so the
     Summary page says which test failed without reading the whole log.
  2. The server logged an error about this mod and carried on. Minecraft does
     that for most broken data files: it logs "Couldn't parse data file ..."
     and starts without the loot table, recipe or tag.
  3. A GameTest was left out. A class without @GameTestHolder is skipped
     without a word, and an optional test may fail. So the number of tests that
     passed has to be the number of @GameTest in src/gametest.

This script fails in all three cases. Errors that do not mention this mod (other
mods, Minecraft itself) and warnings that do mention it are listed but do not
fail the run.

With --client it reads the log of "./gradlew runClientCheck" by the same rules. In
place of the GameTests it looks for the line with which that run ends
(client/check/ClientCheck): without it the game stopped in the middle.

Usage:  python3 tools/ci/check_server_log.py run/game-tests/logs/latest.log
        python3 tools/ci/check_server_log.py --client run/client-check/logs/latest.log
"""
import os
import re
import sys
from pathlib import Path

sys.dont_write_bytecode = True  # keep __pycache__ out of the repository folder
sys.path.insert(0, str(Path(__file__).resolve().parent))
from check_repo import GAMETEST_ROOT, JavaFile  # noqa: E402

# What marks a log entry as being about this mod: its id or its Java package.
OURS = ("epicfight_sorcery", "com.sorcery.")
# A log entry starts with "[time] [thread/LEVEL]"; the lines after it (a stack trace) belong to it.
ENTRY_START = re.compile(r"^\[[^\]]*\] \[[^\]]*/(?P<level>[A-Z]+)\]")
TESTS_PASSED = re.compile(r"All (\d+) required tests passed")
TESTS_FAILED = re.compile(r"(\d+) required tests failed")
OPTIONAL_FAILED = re.compile(r"(\d+) optional tests failed")
# The line the game logs for one failed test, as seen in a real run:
# "throwawayfailingtest failed at -10498745, -60, -5307434! <message>".
TEST_FAILURE = re.compile(r"\]: (\S+) failed(?: at [-\d, ]+)?! (.*)")
# The last line of a game that has played to its end.
CLIENT_FINISHED = re.compile(r"Client check finished: (\d+) pictures, (\d+) problems")
# Errors every fresh server logs. They say nothing about any mod.
HARMLESS = (
    "Failed to load properties from file: server.properties",  # the file does not exist before the first start
)


def read_entries(text):
    """Splits the log into entries: (level, text of the entry with its stack trace)."""
    entries = []
    for line in text.splitlines():
        start = ENTRY_START.match(line)
        if start:
            entries.append([start.group("level"), line])
        elif entries:
            entries[-1][1] += "\n" + line
    return entries


def count_gametests(root):
    """How many tests the source has: every @GameTest that is not in a comment or in a text."""
    return sum(len(re.findall(r"@GameTest\b", JavaFile(str(path), path.read_text(encoding="utf-8")).code))
               for path in (Path(root) / GAMETEST_ROOT).rglob("*.java"))


def judge(log_text, client=False, in_source=None):
    """Reads the text of the log of a server, or of a client. Returns (problems, lines of the report); no problems means clean.

    in_source is the number of GameTests the source has; without it nobody asks whether all of them ran.
    """
    entries = read_entries(log_text)

    passed = [int(m.group(1)) for _, text in entries for m in [TESTS_PASSED.search(text)] if m]
    failed_tests = [m.groups() for _, text in entries for m in [TEST_FAILURE.search(text)] if m]
    some_failed = failed_tests or any(TESTS_FAILED.search(text) for _, text in entries)
    # A failed test has its own line in the report below, so it is not counted as an error of a mod.
    errors = [text for level, text in entries
              if level in ("ERROR", "FATAL") and not TEST_FAILURE.search(text)
              and not any(known in text for known in HARMLESS)]
    ours = [text for text in errors if any(mark in text for mark in OURS)]
    others = [text for text in errors if text not in ours]
    warnings = [text for level, text in entries if level == "WARN" and any(mark in text for mark in OURS)]

    side = "client" if client else "server"
    finished = [m for _, text in entries for m in [CLIENT_FINISHED.search(text)] if m]
    problems = []
    if client:
        if not finished:
            problems.append("The game stopped before the end of its check. Read the errors below and the output of the step above.")
    elif some_failed:
        names = "; ".join("%s (%s)" % (name, message.strip()) for name, message in failed_tests) or "see the log"
        problems.append("%d GameTest(s) failed: %s" % (len(failed_tests) or 1, names))
    elif not passed or passed[-1] < 1:
        problems.append("No GameTest ran. The server stopped before the tests, or the mod has none. "
                        "Read the errors below and the output of the step above.")
    else:
        optional = [m.group(1) for _, text in entries for m in [OPTIONAL_FAILED.search(text)] if m]
        if optional:
            problems.append("%s optional GameTest(s) failed. A test here is never optional: take \"required = false\" away." % optional[-1])
        if in_source is not None and passed[-1] != in_source:
            problems.append("%d GameTests passed, but src/gametest has %d. The server skips a class without "
                            "@GameTestHolder(EpicFightSorcery.MOD_ID) and says nothing." % (passed[-1], in_source))
    if ours:
        problems.append("The %s logged %d error(s) about this mod." % (side, len(ours)))

    lines = ["### %s start: %s" % (side.capitalize(), "problems found" if problems else "clean"), ""]
    if finished:
        lines.append("Pictures taken: %s." % finished[-1].group(1))
    if passed:
        lines.append("GameTests passed: %d." % passed[-1])
    lines += ["- **%s**" % p for p in problems]
    if ours:
        lines += ["", "Errors about this mod:", "", "```"] + [text[:2000] for text in ours[:20]] + ["```"]
    if warnings:
        lines += ["", "%d warning(s) mention this mod. They do not fail the check, but read them:" % len(warnings), "", "```"]
        lines += [text.splitlines()[0][:300] for text in warnings[:10]] + ["```"]
    if others:
        lines += ["", "%d error(s) in the log are not about this mod and do not fail the check. First lines:" % len(others), "", "```"]
        lines += [text.splitlines()[0][:300] for text in others[:10]] + ["```"]

    return problems, lines


def main():
    arguments = [argument for argument in sys.argv[1:] if argument != "--client"]
    client = "--client" in sys.argv
    path = Path(arguments[0] if arguments else "run/game-tests/logs/latest.log")
    if not path.is_file():
        print("::error::%s does not exist: the game did not get far enough to write a log. Read the step above." % path)
        return 1
    in_source = count_gametests(Path(__file__).resolve().parents[2])
    problems, lines = judge(path.read_text(encoding="utf-8", errors="replace"), client, in_source)

    print("\n".join(lines))
    if os.environ.get("GITHUB_ACTIONS") == "true":
        for problem in problems:
            print("::error title=%s::%s" % ("client-start" if client else "server-start", problem.replace("%", "%25")))
    summary_file = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_file:
        with open(summary_file, "a", encoding="utf-8") as out:
            out.write("\n".join(lines) + "\n\n")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
