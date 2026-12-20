#!/usr/bin/env bash
# Runs a Gradle task and tries again when a download server refused the runner.
#
# Usage:  bash tools/ci/gradle_retry.sh <gradle arguments>
#
# GitHub's runners share their internet addresses, so a download server sometimes answers
# "429 Too Many Requests". That says nothing about the code. This script waits and tries
# again, 3 times at most. Files already downloaded are kept, so each try has less left to
# fetch. A failure with no download error in the output fails at once, with no second try.

# The "if" below must see gradlew's exit code, not tee's.
set -o pipefail

log="${RUNNER_TEMP:-/tmp}/gradle-retry.log"
# What Gradle and Java print when a download fails for a reason outside this repository.
network_trouble='Received status code (429|5[0-9][0-9])|HTTP response code: (429|5[0-9][0-9])|Too Many Requests|Read timed out|Connect(ion)? timed out|Connection reset|Connection refused|UnknownHostException|Name or service not known|SSLHandshakeException|Premature EOF'

for attempt in 1 2 3; do
  if ./gradlew "$@" --no-daemon 2>&1 | tee "$log"; then
    exit 0
  fi
  if ! grep -Eq "$network_trouble" "$log"; then
    echo "::error::'gradlew $*' failed and no download error was found in the output. Most likely the code or a test. Read the output above."
    exit 1
  fi
  if [ "$attempt" -lt 3 ]; then
    wait_seconds=$((attempt * 45))
    echo "::warning::Try $attempt failed on a download, not on the code. Waiting $wait_seconds seconds, then trying again."
    sleep "$wait_seconds"
  fi
done
echo "::error::A download server refused 3 tries in a row. Nothing was checked. Open this run and press Re-run failed jobs."
exit 1
