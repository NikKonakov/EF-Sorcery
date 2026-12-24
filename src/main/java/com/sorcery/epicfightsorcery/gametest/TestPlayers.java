package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** The players the GameTests use. */
final class TestPlayers {
    private TestPlayers() {}

    /**
     * A stand-in player with fresh Sorcery data and empty hands. NeoForge's "fake player" is a
     * real server-side player object with no client behind it: packets sent to it go nowhere.
     * Each test asks for its own name, and the data is reset first, because NeoForge keeps a
     * fake player between tests.
     */
    static ServerPlayer standIn(GameTestHelper helper, String name) {
        // nameUUIDFromBytes gives the same id for the same name every time.
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        return player;
    }
}
