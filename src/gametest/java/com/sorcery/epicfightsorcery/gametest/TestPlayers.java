package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.combat.special.LeapsGoOn;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import com.sorcery.epicfightsorcery.energy.focus.EnergyKey;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import com.sorcery.epicfightsorcery.progress.tree.SkillNode;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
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
import net.minecraft.network.protocol.game.ClientboundChunkBatchFinishedPacket;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import yesman.epicfight.registry.entries.EpicFightAttributes;

/**
 * The players the GameTests use. There are two kinds.
 * <p>
 * {@link #standIn} is NeoForge's "fake player". The game never ticks it, cannot hurt it and never
 * adds it to a level, so no real event reaches it: it is for tests that call a rule themselves.
 * <p>
 * {@link #join} makes a real one: it has joined the server, is in survival mode, is ticked by the
 * game and can be hurt. The tests in {@link RealEventGameTests} need that. Only its client is not
 * real. In its place the player has a connection that ends in a list in memory: every packet the
 * server sends is kept there ({@link #received}), and a packet "from the client" can be handed to
 * the server ({@link #sendFromClient}). This is the recipe of NeoForge's own test framework
 * ({@code ExtendedGameTestHelper.makeTickingMockServerPlayerInLevel}), copied here because that
 * framework is not a dependency of the mod.
 */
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
        forgetTheTestBefore(player);
        SorceryPlayers.get(player).reset();
        // What the Focus remembers of the last seconds of a fight belongs to the test before.
        FocusGain.forget(player);
        ordinaryPlay(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        return player;
    }

    /**
     * Takes away what the mod remembers of a player's fight and never saves: a follow-up his last hit has opened, a stance, a hold, a special. NeoForge keeps
     * a stand-in for the whole run, so without this a test goes one way after one neighbour and another way after another: a stance set right after a hit is
     * over sooner, for example, and the hit was that of another test. Whoever makes a stand-in
     * without {@link #standIn} calls this first.
     */
    static void forgetTheTestBefore(ServerPlayer player) {
        for (AttachmentType<?> type : NeoForgeRegistries.ATTACHMENT_TYPES) {
            ResourceLocation id = NeoForgeRegistries.ATTACHMENT_TYPES.getKey(type);
            // The saved data has a reset of its own, and a test may hold the object already.
            if (id != null && id.getNamespace().equals(EpicFightSorcery.MOD_ID) && type != SorceryAttachments.PLAYER_DATA.get()) {
                player.removeData(type);
            }
        }
    }

    /** A Sorcerer with the skills of the tree. Not with four of them, which come without being asked and would decide tests about something else. */
    static void hasHisSkills(ServerPlayer player) {
        SorceryPlayers.get(player).setSkillTree(SkillTree.whole().without(SkillNode.RUBBLE_CHUNK).without(SkillNode.REBOUND).without(SkillNode.BORROWED_TIME)
            .without(SkillNode.WARDING_RING)
            .without(SkillNode.ENERGY_SURGE).without(SkillNode.CURSED_PRESENCE).without(SkillNode.CURSED_SHROUD).without(SkillNode.CURSED_SENSE)
            .without(SkillNode.SURFACE_STRIDE).without(SkillNode.WALL_VAULT).without(SkillNode.SKY_HANG).without(SkillNode.HEAVY_GROUND).without(SkillNode.LIVING_BOMB)
            .without(SkillNode.AFTERIMAGE_FEINT).without(SkillNode.AIR_MASTER).without(SkillNode.RISK_VOW));
    }

    /**
     * Switches debug mode off, which starts on in this run: it lifts the limits of a real fight,
     * and a test must see the rules an ordinary player gets. A test about debug mode switches it on.
     * <p>
     * It also holds the energy key down for the player, as somebody does who wants energy in every blow: the
     * tests written before the key expect a punch with a full Focus to send it. A test about the key
     * lets it go first ({@link #letTheEnergyKeyGo}). The key is put down here and not through
     * {@code FocusCharge.setKeyHeld}, which asks Epic Fight about the player's clip: a player who has just
     * joined may not have one yet.
     */
    static void ordinaryPlay(ServerPlayer player) {
        TestUi.setOn(player, false);
        EnergyKey key = new EnergyKey();
        key.down(player.level().getGameTime(), SorceryConfig.ENERGY.energyKeyPressTicks(), false, false);
        player.setData(SorceryAttachments.ENERGY_KEY, key);
        // The clock of the world stands still within a test, so what the test before has used would wait for ever.
        SpecialCooldowns.clear(player);
        // Whatever is pressed counts at once. How long the Focus takes to come has tests of its own (FocusComesGameTests).
        if (SorceryConfig.STRENGTHENED.focusWindUpSeconds.get() > 0.0) {
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        }
        hasHisSkills(player);
        // The key is down in nearly every test, and each leap of a chase is asked for here.
        LeapsGoOn.switchForTest(player, false);
    }

    /**
     * The other way round from {@link #ordinaryPlay}, for a test that is about it: the Focus takes its time to come, and the leaps go on by themselves. Call it
     * after the player is made, because each new one takes the time away again.
     */
    static void asShipped(ServerPlayer player) {
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(SorceryConfig.STRENGTHENED.focusWindUpSeconds.getDefault());
        LeapsGoOn.switchForTest(player, true);
    }

    /** So many cells of the Focus as the share of the bar they are for him at his step, which is what the player data holds. */
    static float cells(ServerPlayer player, float cells) {
        return cells / StyleLadderRules.cells(SorceryPlayers.get(player).getStyleStep(), SorceryConfig.divergentTuning().ladder());
    }

    /**
     * Has a player with six cells, as from Mastery on, paid just so many of a full Focus? A test names the number itself instead of asking the card of the
     * special, so that a price that changes by mistake is seen.
     */
    static boolean paid(float focusLeft, int cells) {
        return Math.abs(focusLeft - (1.0F - cells / 6.0F)) < 0.005F;
    }

    /**
     * The energy key is up and no press waits, as for a player who has not touched it. Only letting the key
     * go ({@code FocusCharge.setKeyHeld(player, false)}) would leave the press of {@link #ordinaryPlay}
     * waiting for its three seconds, and the clock of the world stands still within a test.
     */
    static void letTheEnergyKeyGo(ServerPlayer player) {
        player.setData(SorceryAttachments.ENERGY_KEY, new EnergyKey());
    }

    /**
     * As heavy as a player without armor. Epic Fight weighs a player when he comes into the world, which a stand-in never does, and whoever weighs
     * nothing pays no stamina.
     */
    static void weighsLikeAPlayer(ServerPlayer player) {
        player.getAttribute(EpicFightAttributes.WEIGHT).setBaseValue(40.0);
    }

    /** How many chunks a stand-in client says it can take in one tick. */
    private static final float CHUNKS_A_TICK = 9.0F;

    /** Player names must differ and be at most 16 characters long. */
    private static int count;

    /**
     * Lets a new survival player join the test's server and puts them in the middle of the
     * test's 3 x 3 x 3 space, with debug mode off. The player leaves again by themselves when the test ends.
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
                // And it says when the pieces of the world have arrived; before that the server sends no more of them, and
                // nothing about what happens there.
                if (packet instanceof ClientboundChunkBatchFinishedPacket) {
                    player.connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(CHUNKS_A_TICK));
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
        ordinaryPlay(player);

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

    /** The same for a kind of Minecraft's own packets. */
    static <T extends Packet<?>> List<T> receivedFromTheGame(ServerPlayer player, Class<T> kind) {
        List<T> found = new ArrayList<>();
        for (Object message : channel(player).outboundMessages()) {
            Iterable<?> packets = message instanceof ClientboundBundlePacket bundle ? bundle.subPackets() : List.of(message);
            for (Object packet : packets) {
                if (kind.isInstance(packet)) {
                    found.add(kind.cast(packet));
                }
            }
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
        EmbeddedChannel channel = (EmbeddedChannel) player.connection.getConnection().channel();
        // Within a tick the server holds its packets back until the tick is over.
        channel.flush();
        return channel;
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
