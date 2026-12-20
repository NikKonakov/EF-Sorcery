package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/**
 * Makes a real player for a GameTest: one that has joined the server, is in survival mode, is
 * ticked by the game and can be hurt. The tests in {@link RealEventGameTests} need that; the
 * older tests use NeoForge's "fake player", which the game never ticks, cannot hurt and never
 * adds to a level, so no real event ever reaches it.
 * <p>
 * What is not real is the client. In its place the player has a connection that ends in a
 * list in memory: every packet the server sends is kept there and can be read back
 * ({@link #received}), and a packet "from the client" can be handed to the server
 * ({@link #sendFromClient}). So a test can see what a client would be told without a client.
 * <p>
 * This is the recipe of NeoForge's own test framework
 * ({@code ExtendedGameTestHelper.makeTickingMockServerPlayerInLevel}), copied here because that
 * framework is not a dependency of the mod.
 */
final class TestPlayers {
    private TestPlayers() {}

    /** Player names must differ and be at most 16 characters long. */
    private static int count;

    /**
     * Lets a new survival player join the test's server and puts them in the middle of the
     * test's 3 x 3 x 3 space. The player leaves again by themselves when the test ends.
     * <p>
     * The player hangs in the air where they are put: a server only moves a player when their
     * client says so, and this one has no client.
     * <p>
     * For the first 3 seconds after joining nothing can hurt a player (vanilla's spawn
     * protection). A test in which the player must take damage waits that long first.
     */
    static ServerPlayer join(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        count++;
        // "false": the player did not come from another server.
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
            new GameProfile(UUID.randomUUID(), "sorcery-test-" + count), false);
        ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());

        Connection connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override
            public void tick() {
                super.tick();
                // Nobody presses keys, so tell the server the player is not idle.
                player.resetLastActionTime();
            }

            @Override
            public boolean isMemoryConnection() {
                return true;
            }

            @Override
            public void send(Packet<?> packet, @Nullable PacketSendListener listener, boolean flush) {
                super.send(packet, listener, flush);
                // A real client answers the server's "are you there?"; without an answer the server drops the player.
                if (packet instanceof ClientboundKeepAlivePacket keepAlive) {
                    player.connection.handleKeepAlive(new ServerboundKeepAlivePacket(keepAlive.getId()));
                }
            }
        };
        // The list in memory that stands in for the network. Creating it attaches it to the connection.
        new EmbeddedChannel(connection);
        // Tells NeoForge that this "client" knows every packet the mods registered.
        NetworkRegistry.configureMockConnection(connection);
        // The same call the server makes for a real login: it fires the login event, among others.
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        // Connections in this list are ticked, and a ticked connection ticks its player.
        server.getConnection().getConnections().add(connection);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);

        Vec3 middle = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        player.moveTo(middle.x, middle.y, middle.z);
        // Tells the level that the player is somewhere else now.
        level.getChunkSource().move(player);

        helper.testInfo.addListener(new GameTestListener() {
            private boolean left;

            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                leave();
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                leave();
            }

            @Override
            public void testAddedForRerun(GameTestInfo info, GameTestInfo rerun, GameTestRunner runner) {
            }

            private void leave() {
                if (!left) {
                    left = true;
                    // After a respawn this is still the right object: the new player entity keeps the connection.
                    player.connection.disconnect(Component.literal("Test finished"));
                }
            }
        });
        return player;
    }

    /**
     * Every custom packet of the given kind that the server has sent to this player since they
     * joined, or since {@link #forgetReceived}, oldest first.
     */
    static <T extends CustomPacketPayload> List<T> received(ServerPlayer player, Class<T> kind) {
        List<T> found = new ArrayList<>();
        for (Object message : channel(player).outboundMessages()) {
            collect(message, kind, found);
        }
        return found;
    }

    /** Empties the list of packets sent to this player, so that a test sees only what comes next. */
    static void forgetReceived(ServerPlayer player) {
        channel(player).releaseOutbound();
    }

    /**
     * Hands the server a custom packet as if this player's client had sent it. NeoForge looks
     * up the handler the mod registered for it and runs it, right away, because GameTests run
     * on the server's main thread.
     */
    static void sendFromClient(ServerPlayer player, CustomPacketPayload payload) {
        player.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(payload));
    }

    private static EmbeddedChannel channel(ServerPlayer player) {
        return (EmbeddedChannel) player.connection.getConnection().channel();
    }

    /** The server may wrap several packets in one "bundle"; look inside those too. */
    private static <T extends CustomPacketPayload> void collect(Object message, Class<T> kind, List<T> found) {
        if (message instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> inner : bundle.subPackets()) {
                collect(inner, kind, found);
            }
        } else if (message instanceof ClientboundCustomPayloadPacket packet && kind.isInstance(packet.payload())) {
            found.add(kind.cast(packet.payload()));
        }
    }
}
