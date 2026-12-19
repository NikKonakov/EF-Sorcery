#!/usr/bin/env python3
"""Writes a short summary of the unit tests for the page of a CI run.

Gradle saves one XML file per test class in build/test-results/. This script
adds them up and prints: how many tests ran, how many failed, and for each
failed test its name and the first line of the reason. On GitHub the same text
goes to the run's Summary page, so nobody has to scroll the build log.

It only reports. The build step has already failed the job if a test failed.

Usage:  python3 tools/ci/test_summary.py build/test-results
"""
import os
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def main():
    folder = Path(sys.argv[1] if len(sys.argv) > 1 else "build/test-results")
    total = failed = skipped = 0
    seconds = 0.0
    failures = []
    for xml_file in sorted(folder.rglob("TEST-*.xml")):
        try:
            suite = ET.parse(xml_file).getroot()
        except ET.ParseError:
            continue
        seconds += float(suite.get("time", 0) or 0)
        for case in suite.iter("testcase"):
            total += 1
            problem = case.find("failure")
            if problem is None:
                problem = case.find("error")
            if problem is not None:
                failed += 1
                reason = (problem.get("message") or problem.text or "").strip().splitlines()
                failures.append(("%s.%s" % (case.get("classname", "").rsplit(".", 1)[-1], case.get("name")),
                                 reason[0] if reason else "no message"))
            elif case.find("skipped") is not None:
                skipped += 1

    if total == 0:
        lines = ["### Unit tests: none ran", "", "No test results were found. Either the build stopped before the tests, "
                 "or this branch has no tests in `src/test/java` yet."]
    else:
        headline = "%d failed" % failed if failed else "all passed"
        lines = ["### Unit tests: %s" % headline, "",
                 "%d ran, %d passed, %d failed, %d skipped, in %.1f s." % (total, total - failed - skipped, failed, skipped, seconds)]
        if failures:
            lines += ["", "| Failed test | Reason |", "|---|---|"]
            lines += ["| `%s` | %s |" % (name, reason.replace("|", "\\|")) for name, reason in failures]

    print("\n".join(lines))
    if os.environ.get("GITHUB_ACTIONS") == "true":
        for name, reason in failures:
            print("::error title=Test failed: %s::%s" % (name, reason.replace("%", "%25")))
    summary_file = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_file:
        with open(summary_file, "a", encoding="utf-8") as out:
            out.write("\n".join(lines) + "\n\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
