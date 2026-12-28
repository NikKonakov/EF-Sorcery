package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The server's half of the test switch "break blocks in battle mode" ({@code client/dig/BattleDig}).
 * The switch only changes what the client does with a click; this test proves that a server lets
 * a player in battle mode dig, so the client has nothing to tell it. The second test is about whose
 * bare hands strike instead of digging. It runs like the tests in
 * {@link SorceryGameTests}. It does not prove that a click starts the dig: that needs a game
 * window and is the author's check.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "battlediggametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class BattleDigGameTests {

    private BattleDigGameTests() {
    }

    /** A dirt block takes a sword 15 ticks; the server accepts the end of a dig from 70% of that on. */
    private static final int TICKS_FOR_DIRT = 15;

    @GameTest(template = "empty")
    public static void aServerLetsAPlayerInBattleModeDigWithASword(GameTestHelper helper) {
        BlockPos dirt = new BlockPos(1, 1, 1);
        helper.setBlock(dirt, Blocks.DIRT);
        BlockPos pos = helper.absolutePos(dirt);

        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-test-battle-dig");
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(pos.south()));
        // A player in the air digs five times slower.
        player.setOnGround(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));

        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        patch.toEpicFightMode(false);
        helper.assertTrue(patch.isEpicFightMode(), "the stand-in player did not enter battle mode");

        // The two packets a client sends for one dig: the button goes down, the block is through.
        int maxHeight = helper.getLevel().getMaxBuildHeight();
        player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.SOUTH, maxHeight, 0);
        helper.assertBlockPresent(Blocks.DIRT, dirt);
        for (int tick = 0; tick < TICKS_FOR_DIRT; tick++) {
            player.gameMode.tick();
        }
        player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, Direction.SOUTH, maxHeight, 0);
        helper.assertBlockNotPresent(Blocks.DIRT, dirt);

        patch.toVanillaMode(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.succeed();
    }

    /** Whose left button strikes with the crosshair on a block: only bare hands with one of the mod's styles. */
    @GameTest(template = "empty")
    public static void onlyASorcerersEmptyHandsAreFists(GameTestHelper helper) {
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_fists", style);
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            helper.assertTrue(SpecialPress.hasBareFists(patch), style + ": empty hands are no fists");
            for (Item item : List.of(Items.IRON_SWORD, Items.IRON_PICKAXE, Items.SHEARS, Items.DIRT)) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
                helper.assertTrue(!SpecialPress.hasBareFists(patch), style + ": a hand with " + item + " counts as fists");
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            SorceryPlayers.get(player).reset();
            helper.assertTrue(!SpecialPress.hasBareFists(patch), "a Human's empty hands count as a Sorcerer's fists");
        }
        helper.succeed();
    }
}
