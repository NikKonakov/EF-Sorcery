package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests that run inside a real dedicated server, with no player and no window.
 * <p>
 * {@code ./gradlew runGameTestServer} starts a server with this mod and Epic Fight, builds a small
 * structure for each test in an empty world, runs the method inside it, and stops. CI runs that
 * command on every pull request (the "server-start" check). A unit test cannot see what these
 * tests see: whether the mod loads at all on a server, with its registries and data files.
 * <p>
 * NeoForge finds this class by the {@link GameTestHolder} annotation, and only in a development
 * run. In a player's game the class is never loaded.
 * <p>
 * To add a test: write another {@code public static void} method that takes a
 * {@link GameTestHelper} and give it {@code @GameTest(template = "empty")}. It must call
 * {@code helper.succeed()} when it is satisfied; a test that never does fails after 5 seconds.
 * docs/ci.md, section 6, has an example.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "sorcerygametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class SorceryGameTests {

    private SorceryGameTests() {
    }

    /**
     * The smoke test. If this method runs at all, the dedicated server has started with the mod:
     * every registry was filled, every data file was read and no client-only class was loaded.
     * The two checks inside guard against the test passing in a server that lost a mod.
     * <p>
     * "empty" is data/epicfight_sorcery/structure/empty.nbt, a 3x3x3 cube of air.
     */
    @GameTest(template = "empty")
    public static void serverStartsWithTheMod(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded(EpicFightSorcery.MOD_ID), "Epic Fight: Sorcery is not loaded");
        helper.assertTrue(ModList.get().isLoaded("epicfight"), "Epic Fight is not loaded");
        helper.succeed();
    }
}
