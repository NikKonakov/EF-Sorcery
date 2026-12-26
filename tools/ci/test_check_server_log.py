#!/usr/bin/env python3
"""Tests for check_server_log.py, on log lines copied from real CI runs of this repository.

Run:  python3 tools/ci/test_check_server_log.py
"""
import sys
import unittest
from pathlib import Path

sys.dont_write_bytecode = True  # keep __pycache__ out of the repository folder
sys.path.insert(0, str(Path(__file__).resolve().parent))
import check_server_log  # noqa: E402

START = "[20Dec2026 00:53:35.100] [Server thread/INFO] [net.minecraft.gametest.framework.GameTestServer/]: Started game test server\n"
ALL_PASSED = "[20Dec2026 00:00:54.500] [Server thread/INFO] [net.minecraft.gametest.framework.GameTestServer/]: All 2 required tests passed :)\n"
ONE_FAILED = (
    "[20Dec2026 00:53:36.406] [Server thread/ERROR] [net.minecraft.gametest.framework.LogTestReporter/]: "
    "throwawayfailingtest failed at -10498745, -60, -5307434! THROWAWAY: this GameTest fails on purpose\n"
    "[20Dec2026 00:53:36.500] [Server thread/INFO] [net.minecraft.gametest.framework.GameTestServer/]: 1 required tests failed :(\n")
FRESH_SERVER = "[19Dec2026 23:57:47.080] [main/ERROR] [net.minecraft.server.dedicated.Settings/]: Failed to load properties from file: server.properties\n"
BROKEN_LOOT_TABLE = (
    "[20Dec2026 00:04:07.029] [Worker-Main-1/ERROR] [net.minecraft.world.level.storage.loot.LootDataType/]: Couldn't parse element "
    "ResourceKey[minecraft:root / minecraft:loot_table]:epicfight_sorcery:gameplay/cursed_relic_drop - Failed to parse either.\n")

CLIENT_FINISHED = ("[27Dec2026 00:04:07.029] [Render thread/INFO] [com.sorcery.epicfightsorcery.client.check.ClientCheck/]: "
                   "Client check finished: 30 pictures, 0 problems\n")
CLIENT_MISSED = ("[27Dec2026 00:04:05.029] [Render thread/ERROR] [com.sorcery.epicfightsorcery.client.check.ClientCheck/]: "
                 "Client check: waited 60 ticks in vain for the blow of base\n")


class CheckServerLogTest(unittest.TestCase):

    def test_a_clean_run_has_no_problems(self):
        problems, lines = check_server_log.judge(FRESH_SERVER + START + ALL_PASSED)
        self.assertEqual([], problems)
        self.assertIn("GameTests passed: 2.", lines)

    def test_a_failed_gametest_is_named_with_its_message(self):
        problems, lines = check_server_log.judge(START + ONE_FAILED)
        self.assertEqual(["1 GameTest(s) failed: throwawayfailingtest (THROWAWAY: this GameTest fails on purpose)"], problems)
        self.assertFalse(any("not about this mod" in line for line in lines), "a failed test is not another mod's error")

    def test_a_server_that_stopped_before_the_tests(self):
        problems, _ = check_server_log.judge(FRESH_SERVER)
        self.assertEqual(1, len(problems))
        self.assertTrue(problems[0].startswith("No GameTest ran."))

    def test_an_error_about_the_mod_fails_a_run_whose_tests_passed(self):
        problems, _ = check_server_log.judge(START + BROKEN_LOOT_TABLE + ALL_PASSED)
        self.assertEqual(["The server logged 1 error(s) about this mod."], problems)


    def test_a_game_that_played_to_its_end(self):
        problems, lines = check_server_log.judge(CLIENT_FINISHED, client=True)
        self.assertEqual([], problems)
        self.assertIn("Pictures taken: 30.", lines)

    def test_a_game_that_stopped_in_the_middle(self):
        problems, _ = check_server_log.judge("", client=True)
        self.assertEqual(1, len(problems))
        self.assertTrue(problems[0].startswith("The game stopped before the end"))

    def test_a_step_of_the_game_that_did_not_happen(self):
        problems, _ = check_server_log.judge(CLIENT_MISSED + CLIENT_FINISHED, client=True)
        self.assertEqual(["The client logged 1 error(s) about this mod."], problems)


if __name__ == "__main__":
    unittest.main(verbosity=1)
