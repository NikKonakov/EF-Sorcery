package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The server's half of the test switch "break blocks in battle mode" ({@code client/dig/BattleDig}).
 * The switch only changes what the client does with a click; this test proves that a server lets
 * a player in battle mode dig, so the client has nothing to tell it. It runs like the tests in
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

        String name = "sorcery-test-battle-dig";
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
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
}
