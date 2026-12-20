package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.awakening.Reinforcement;
import com.sorcery.epicfightsorcery.book.network.BookOpenedPayload;
import com.sorcery.epicfightsorcery.book.network.ChoosePathPayload;
import com.sorcery.epicfightsorcery.ce.BufferCharge;
import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.ce.ChargeKeyPayload;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.feat.FeatEarnedPayload;
import com.sorcery.epicfightsorcery.feat.FeatGrants;
import com.sorcery.epicfightsorcery.feat.Feats;
import com.sorcery.epicfightsorcery.network.SorceryStatePayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * GameTests that go through the game's real events, added after the review of 20 December.
 * <p>
 * The tests in {@link FightRulesGameTests} call the mod's rule methods directly, with a
 * stand-in player the game never hurts or ticks. They prove the rules. They cannot see whether
 * the mod listens to the right event, or tells an arrow from a punch: two bugs of that kind
 * (an arrow gave cursed energy; thorns got the fist bonus) passed every one of them.
 * <p>
 * Here nothing of the mod is called to make a thing happen. A real survival player
 * ({@link TestPlayers}) punches, is bitten, logs in, respawns, types a command and "sends"
 * packets, and the test then looks at what the mod did about it. If a listener were removed
 * from the mod's set-up, or registered for the wrong event, one of these tests would fail.
 * <p>
 * What is still not real: there is no client and no second machine. That a label shows on a
 * screen, that a pose plays, and that the game's own tracker picks the right watchers is seen
 * only in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "realeventgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class RealEventGameTests {

    private RealEventGameTests() {
    }

    private static final BlockPos MIDDLE = new BlockPos(1, 1, 1);

    /** Vanilla protects a player from all damage for 60 ticks after joining; a little more to be safe. */
    private static final int SPAWN_PROTECTION_TICKS = 70;

    private static final float SMALL = 0.001F;

    // =====================================================================
    // Finding 1: a projectile gives no cursed energy
    // =====================================================================

    /**
     * A Sorcerer's arrow gives no cursed energy and leaves the Buffer alone; a punch gives
     * cursed energy and spends the Buffer, both as a plain vanilla punch and as an attack made
     * the way Epic Fight's battle mode makes one.
     * <p>
     * The arrow's damage is built by the same call a flying arrow makes when it hits. Epic
     * Fight wraps that damage in its own class and posts its "deliver damage" hooks for it,
     * with the archer as the one responsible. That is the road on which an arrow used to be
     * counted as a hit, so the test first makes sure the damage really is on that road.
     */
    @GameTest(template = "empty")
    public static void aPunchGivesCursedEnergyAndAnArrowDoesNot(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        ServerLevel level = helper.getLevel();
        SorceryData data = SorceryPlayers.get(player);
        CeTuning tuning = SorceryConfig.ceTuning();
        data.awaken();
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, MIDDLE);
        // Half full: room to gain, and nothing regenerates within this one tick.
        float half = tuning.capacity() / 2.0F;

        // An arrow.
        data.setCursedEnergy(half);
        data.setBuffer(1.0F);
        Arrow arrow = arrowOf(helper, player);
        DamageSource arrowDamage = level.damageSources().arrow(arrow, player);
        helper.assertTrue(arrowDamage instanceof EpicFightDamageSource,
            "Epic Fight did not wrap the arrow's damage, so this test is not on the road it is meant to check");
        float arrowDealt = damageDealt(zombie, () -> zombie.hurt(arrowDamage, 4.0F));
        arrow.discard();
        helper.assertTrue(arrowDealt > 0.0F, "the arrow did no damage");
        helper.assertTrue(data.getCursedEnergy() == half,
            "an arrow gave cursed energy: " + half + " became " + data.getCursedEnergy());
        helper.assertTrue(data.getBuffer() == 1.0F, "an arrow spent the Buffer: " + data.getBuffer());

        // A plain vanilla punch, as outside battle mode.
        float punchDealt = damageDealt(zombie, () -> punch(player, zombie));
        helper.assertTrue(punchDealt > 0.0F, "the punch did no damage");
        helper.assertTrue(data.getCursedEnergy() > half,
            "a punch on a zombie gave no cursed energy: " + data.getCursedEnergy());
        helper.assertTrue(data.getBuffer() == 0.0F, "a punch did not spend the Buffer: " + data.getBuffer());

        // The same punch the way battle mode makes it: through Epic Fight's player patch.
        data.setCursedEnergy(half);
        data.setBuffer(1.0F);
        float battleDealt = damageDealt(zombie, () -> battleModePunch(helper, player, zombie));
        helper.assertTrue(battleDealt > 0.0F, "the battle mode punch did no damage");
        helper.assertTrue(data.getCursedEnergy() > half,
            "a battle mode punch on a zombie gave no cursed energy: " + data.getCursedEnergy());
        helper.assertTrue(data.getBuffer() == 0.0F, "a battle mode punch did not spend the Buffer: " + data.getBuffer());

        zombie.discard();
        helper.succeed();
    }

    // =====================================================================
    // Finding 2: Reinforcement is for fist hits only
    // =====================================================================

    /**
     * Reinforcement makes a Sorcerer's punch stronger, on both roads, by exactly what the rule
     * says, and changes nothing else a bare-handed Sorcerer deals: thorns and an arrow do the
     * same damage for a Sorcerer as for a Human.
     * <p>
     * The same player makes every hit twice, first as a Human and then as a Sorcerer, on a pig,
     * which has no armor, so the health the pig loses is the damage of the hit.
     */
    @GameTest(template = "empty")
    public static void reinforcementMakesOnlyThePunchStronger(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        ServerLevel level = helper.getLevel();
        SorceryData data = SorceryPlayers.get(player);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, MIDDLE);
        Arrow arrow = arrowOf(helper, player);

        float humanPunch = damageDealt(pig, () -> punch(player, pig));
        float humanBattlePunch = damageDealt(pig, () -> battleModePunch(helper, player, pig));
        float humanThorns = damageDealt(pig, () -> pig.hurt(level.damageSources().thorns(player), 3.0F));
        float humanArrow = damageDealt(pig, () -> pig.hurt(level.damageSources().arrow(arrow, player), 3.0F));
        helper.assertTrue(humanPunch > 0.0F && humanBattlePunch > 0.0F && humanThorns > 0.0F && humanArrow > 0.0F,
            "a hit did no damage: punch " + humanPunch + ", battle mode punch " + humanBattlePunch
                + ", thorns " + humanThorns + ", arrow " + humanArrow);

        data.awaken();
        helper.assertTrue(Reinforcement.appliesTo(player), "a bare-handed Sorcerer has no Reinforcement");
        float sorcererPunch = damageDealt(pig, () -> punch(player, pig));
        float sorcererBattlePunch = damageDealt(pig, () -> battleModePunch(helper, player, pig));
        float sorcererThorns = damageDealt(pig, () -> pig.hurt(level.damageSources().thorns(player), 3.0F));
        float sorcererArrow = damageDealt(pig, () -> pig.hurt(level.damageSources().arrow(arrow, player), 3.0F));
        arrow.discard();

        helper.assertTrue(Math.abs(sorcererPunch - Reinforcement.reinforced(humanPunch)) < SMALL,
            "a Sorcerer's punch did " + sorcererPunch + " damage, expected " + Reinforcement.reinforced(humanPunch)
                + " (a Human's did " + humanPunch + ")");
        helper.assertTrue(Math.abs(sorcererBattlePunch - Reinforcement.reinforced(humanBattlePunch)) < SMALL,
            "a Sorcerer's battle mode punch did " + sorcererBattlePunch + " damage, expected "
                + Reinforcement.reinforced(humanBattlePunch) + " (a Human's did " + humanBattlePunch + ")");
        helper.assertTrue(Math.abs(sorcererThorns - humanThorns) < SMALL,
            "thorns did " + sorcererThorns + " damage for a Sorcerer and " + humanThorns + " for a Human");
        helper.assertTrue(Math.abs(sorcererArrow - humanArrow) < SMALL,
            "an arrow did " + sorcererArrow + " damage for a Sorcerer and " + humanArrow + " for a Human");

        pig.discard();
        helper.succeed();
    }

    // =====================================================================
    // Finding 4: what clients are told
    // =====================================================================

    /**
     * A mob's real hit starts a fight, gives a little cursed energy, and the player's own
     * client is told "in combat" by the per-tick sync, in a real packet.
     * <p>
     * The husk has no will of its own; the test makes it swing with the same call its attack
     * goal makes. A husk and not a zombie, because the test has to wait out the player's spawn
     * protection and a zombie burns in daylight.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aMobsHitStartsAFightAndThePlayersClientIsTold(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity() / 2.0F);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE);

        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            helper.assertTrue(!CombatTracker.isInCombat(player), "the player is in combat before anything hit them");
            TestPlayers.forgetReceived(player);
            float energyBefore = data.getCursedEnergy();
            float healthBefore = player.getHealth();

            husk.doHurtTarget(player);

            helper.assertTrue(player.getHealth() < healthBefore, "the husk's hit did no damage");
            helper.assertTrue(CombatTracker.isInCombat(player) && CombatTracker.isFighting(player, husk),
                "a husk's hit did not start a fight");
            helper.assertTrue(data.getCursedEnergy() > energyBefore,
                "a hit taken in a real fight gave no cursed energy: " + data.getCursedEnergy());

            // Nothing in the test sends anything: the next player tick has to.
            helper.runAfterDelay(3, () -> {
                boolean told = false;
                for (SorceryStatePayload payload : TestPlayers.received(player, SorceryStatePayload.class)) {
                    told |= payload.entityId() == player.getId() && payload.view().inCombat();
                }
                helper.assertTrue(told, "the player's client was not told \"in combat\"");
                husk.discard();
                helper.succeed();
            });
        });
    }

    /**
     * A player who comes into view while another player is half way through the stance is told
     * about the stance, and is told nothing that is not theirs to know.
     * <p>
     * Before the review fix the stance went out once, when it started, to whoever was watching
     * at that moment; a player who walked up a second later saw no pose. The test makes the
     * call the game's tracker makes when one player starts to see another, and reads the packet
     * the watcher gets: the stance flag is set, and the other player's cursed energy, Buffer
     * and progress are not in it.
     */
    @GameTest(template = "empty")
    public static void aPlayerWhoComesIntoViewLearnsTheStanceAndNoNumbers(GameTestHelper helper) {
        ServerPlayer inStance = TestPlayers.join(helper);
        ServerPlayer watcher = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(inStance);
        data.awaken();
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());

        if (!BufferCharge.beginStance(inStance)) {
            // The config switched the stance off: there is nothing to tell anyone.
            helper.succeed();
            return;
        }
        TestPlayers.forgetReceived(watcher);

        // What the game calls when "inStance" comes into "watcher"'s view.
        EventHooks.onStartEntityTracking(inStance, watcher);

        SorceryView seen = null;
        for (SorceryStatePayload payload : TestPlayers.received(watcher, SorceryStatePayload.class)) {
            if (payload.entityId() == inStance.getId()) {
                seen = payload.view();
            }
        }
        helper.assertTrue(seen != null, "the watcher was told nothing about the player who came into view");
        helper.assertTrue(seen.inStance(), "the watcher was not told that the player is in a stance");
        helper.assertTrue(seen.isSorcerer(), "the watcher was not told the player's path");
        helper.assertTrue(seen.own().isEmpty(), "the watcher was sent another player's cursed energy and Buffer");
        helper.assertTrue(seen.progress().isEmpty(), "the watcher was sent another player's progress");

        helper.succeed();
    }

    /**
     * A respawn after death, made with the call the server makes: the new player entity keeps
     * the path and the cursed energy, has an empty Buffer, has forgotten the held Charge key,
     * and its client is sent the whole state again.
     * <p>
     * The player is not actually killed first; the server's respawn call treats the old entity
     * as dead either way, and that is the part the mod listens to.
     */
    @GameTest(template = "empty")
    public static void aRespawnKeepsThePathEmptiesTheBufferAndTellsTheClient(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        float energy = SorceryConfig.ceTuning().capacity() / 2.0F;
        data.setCursedEnergy(energy);
        data.setBuffer(1.0F);
        BufferCharge.setKeyHeld(player, true);
        TestPlayers.forgetReceived(player);

        // "false": not everything is kept, which is what makes it a death and not a trip home from the End.
        ServerPlayer reborn = helper.getLevel().getServer().getPlayerList()
            .respawn(player, false, Entity.RemovalReason.KILLED);

        SorceryData kept = SorceryPlayers.get(reborn);
        helper.assertTrue(reborn != player, "the respawn made no new player entity");
        helper.assertTrue(kept.isSorcerer() && kept.hasCeStep(CeStep.REINFORCEMENT), "death took the path or a CE step");
        helper.assertTrue(kept.getCursedEnergy() == energy, "death changed the cursed energy: " + kept.getCursedEnergy());
        helper.assertTrue(kept.getBuffer() == 0.0F, "death did not empty the Buffer: " + kept.getBuffer());
        helper.assertTrue(!BufferCharge.isCharging(reborn), "the new player entity still holds the Charge key");

        SorceryView told = null;
        for (SorceryStatePayload payload : TestPlayers.received(reborn, SorceryStatePayload.class)) {
            if (payload.entityId() == reborn.getId()) {
                told = payload.view();
            }
        }
        helper.assertTrue(told != null, "the client was told nothing about its new player entity");
        helper.assertTrue(told.isSorcerer() && told.own().isPresent() && told.progress().isPresent(),
            "the client was not sent the whole state after the respawn");
        helper.assertTrue(told.buffer() == 0.0F && told.cursedEnergy() == energy,
            "the client was sent a Buffer of " + told.buffer() + " and " + told.cursedEnergy() + " cursed energy");

        helper.succeed();
    }

    // =====================================================================
    // Finding 5: the wiring
    // =====================================================================

    /**
     * Every packet of the mod is registered, in the direction it travels, and the three that a
     * client sends reach their handlers: the Charge key, the book's path choice and "I opened
     * the book". After the path choice the server tells the client by itself.
     */
    @GameTest(template = "empty")
    public static void thePacketsAreRegisteredAndReachTheirHandlers(GameTestHelper helper) {
        // CLIENTBOUND: a client receives it. SERVERBOUND: the server receives it.
        assertRegistered(helper, SorceryStatePayload.TYPE, PacketFlow.CLIENTBOUND);
        assertRegistered(helper, FeatEarnedPayload.TYPE, PacketFlow.CLIENTBOUND);
        assertRegistered(helper, ChargeKeyPayload.TYPE, PacketFlow.SERVERBOUND);
        assertRegistered(helper, ChoosePathPayload.TYPE, PacketFlow.SERVERBOUND);
        assertRegistered(helper, BookOpenedPayload.TYPE, PacketFlow.SERVERBOUND);

        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        helper.assertTrue(!TestPlayers.received(player, SorceryStatePayload.class).isEmpty(),
            "a player who logged in was not sent their state");

        // The Charge key.
        TestPlayers.sendFromClient(player, new ChargeKeyPayload(true));
        helper.assertTrue(BufferCharge.isCharging(player), "the \"Charge key down\" packet did not reach the server's rules");
        TestPlayers.sendFromClient(player, new ChargeKeyPayload(false));
        helper.assertTrue(!BufferCharge.isCharging(player), "the \"Charge key up\" packet did not reach the server's rules");

        // The book's one-time path choice.
        TestPlayers.forgetReceived(player);
        TestPlayers.sendFromClient(player, new ChoosePathPayload(SorceryPath.SORCERER));
        helper.assertTrue(data.isSorcerer() && data.hasChosenPath(), "the path choice did not reach the server's rules");
        helper.assertTrue(data.getCursedEnergy() > 0.0F, "a new Sorcerer has no cursed energy");
        // The choice is made once: a second packet changes nothing.
        TestPlayers.sendFromClient(player, new ChoosePathPayload(SorceryPath.HUMAN));
        helper.assertTrue(data.isSorcerer(), "a second path choice was accepted");

        // A feat: the server tells the client, and "I opened the book" clears the "!".
        helper.assertTrue(FeatGrants.grant(player, Feats.CE_GUARD), "the feat was not granted");
        helper.assertTrue(!TestPlayers.received(player, FeatEarnedPayload.class).isEmpty(),
            "the client was not told about the feat");
        helper.assertTrue(data.hasUnseenProgress(), "a new feat did not set the book's \"!\"");
        TestPlayers.sendFromClient(player, new BookOpenedPayload());
        helper.assertTrue(!data.hasUnseenProgress(), "the \"book opened\" packet did not reach the server's rules");

        // Nothing in the test sends the new state: the next player tick has to.
        helper.runAfterDelay(3, () -> {
            SorceryView told = null;
            for (SorceryStatePayload payload : TestPlayers.received(player, SorceryStatePayload.class)) {
                if (payload.entityId() == player.getId() && payload.view().progress().isPresent()) {
                    told = payload.view();
                }
            }
            helper.assertTrue(told != null, "the client was not told about the new path and the feat");
            helper.assertTrue(told.isSorcerer(), "the client was not told the new path");
            helper.assertTrue(told.progress().get().feats().contains(Feats.CE_GUARD.id()),
                "the client was not told about the feat in the book's data");
            helper.assertTrue(!told.progress().get().unseenProgress(), "the client was not told that the book was seen");
            helper.succeed();
        });
    }

    /**
     * The {@code /sorcery} command is registered and is for operators only: a plain player who
     * types it changes nothing, and the same words from an operator make them a Sorcerer.
     */
    @GameTest(template = "empty")
    public static void onlyAnOperatorCanUseTheSorceryCommand(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        Commands commands = helper.getLevel().getServer().getCommands();
        // withSuppressedOutput: the answer is not printed to the test's log.
        CommandSourceStack asPlayer = player.createCommandSourceStack().withSuppressedOutput();

        commands.performPrefixedCommand(asPlayer, "sorcery set path sorcerer");
        helper.assertTrue(!data.isSorcerer(), "a player without operator rights used /sorcery");

        commands.performPrefixedCommand(asPlayer.withPermission(Commands.LEVEL_GAMEMASTERS), "sorcery set path sorcerer");
        helper.assertTrue(data.isSorcerer() && data.hasCeStep(CeStep.REINFORCEMENT),
            "/sorcery set path sorcerer did not make an operator a Sorcerer");

        helper.succeed();
    }

    /**
     * The awakening through a real kill: a Human who ate a relic and is at low health becomes a
     * Sorcerer by killing a zombie with a punch, and not by killing one with an arrow. After
     * it, the player's client is told the new path.
     */
    @GameTest(template = "empty")
    public static void aLowHealthPunchKillAwakensAndAnArrowKillDoesNot(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        ServerLevel level = helper.getLevel();
        SorceryData data = SorceryPlayers.get(player);
        data.setRelicEaten(true);
        player.setHealth(1.0F);

        // Each zombie is left with so little health that any hit kills it.
        Zombie shot = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, MIDDLE);
        shot.setHealth(0.05F);
        Arrow arrow = arrowOf(helper, player);
        shot.hurt(level.damageSources().arrow(arrow, player), 4.0F);
        arrow.discard();
        helper.assertTrue(!shot.isAlive(), "the arrow did not kill the zombie");
        helper.assertTrue(!data.isSorcerer(), "a kill with an arrow awakened the player");

        Zombie punched = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, MIDDLE);
        punched.setHealth(0.05F);
        TestPlayers.forgetReceived(player);
        punch(player, punched);
        helper.assertTrue(!punched.isAlive(), "the punch did not kill the zombie");
        helper.assertTrue(data.isSorcerer() && data.hasCeStep(CeStep.REINFORCEMENT),
            "a punch kill at low health did not awaken the player");
        helper.assertTrue(data.getCursedEnergy() > 0.0F, "the awakened player has no cursed energy");

        // Nothing in the test sends the new state: the next player tick has to.
        helper.runAfterDelay(3, () -> {
            boolean told = false;
            for (SorceryStatePayload payload : TestPlayers.received(player, SorceryStatePayload.class)) {
                told |= payload.entityId() == player.getId() && payload.view().isSorcerer();
            }
            helper.assertTrue(told, "the client was not told that the player is a Sorcerer now");
            helper.succeed();
        });
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    /**
     * Lets one hit land on a target at full health and answers how much health it took. The
     * short time after a hit in which vanilla ignores further hits is cleared first, so several
     * hits can be measured in one tick.
     */
    private static float damageDealt(LivingEntity target, Runnable hit) {
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        float before = target.getHealth();
        hit.run();
        return before - target.getHealth();
    }

    /**
     * A plain vanilla punch with whatever the player holds: the call the server makes when a
     * client reports a left click on an entity. The attack cooldown is reset first, so every
     * punch of a test is made at the same, low, strength.
     */
    private static void punch(ServerPlayer player, Entity target) {
        player.resetAttackStrengthTicker();
        player.attack(target);
    }

    /**
     * A bare-hand hit the way Epic Fight's battle mode makes one: Epic Fight's player patch
     * builds its own kind of damage and delivers it. In game an attack animation makes these
     * two calls when the fist reaches the target.
     */
    private static void battleModePunch(GameTestHelper helper, ServerPlayer player, Entity target) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        helper.assertTrue(patch != null, "Epic Fight has no player patch for the test player");
        EpicFightDamageSource damage = patch.getDamageSource(Animations.FIST_AUTO1, InteractionHand.MAIN_HAND);
        patch.attack(damage, target, InteractionHand.MAIN_HAND);
    }

    /**
     * An arrow that belongs to the player and is in the level, but does not fly: it is put on
     * the player's position and the test takes it out again in the same tick. Being in the
     * level matters, because that is when Epic Fight notes who shot it.
     */
    private static Arrow arrowOf(GameTestHelper helper, ServerPlayer owner) {
        Arrow arrow = EntityType.ARROW.create(helper.getLevel());
        helper.assertTrue(arrow != null, "the game could not create an arrow");
        arrow.setOwner(owner);
        arrow.setPos(owner.getX(), owner.getY(), owner.getZ());
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    private static void assertRegistered(GameTestHelper helper, CustomPacketPayload.Type<?> type, PacketFlow receivedBy) {
        helper.assertTrue(NetworkRegistry.getCodec(type.id(), ConnectionProtocol.PLAY, receivedBy) != null,
            "the packet " + type.id() + " is not registered for the " + receivedBy + " direction");
    }
}
