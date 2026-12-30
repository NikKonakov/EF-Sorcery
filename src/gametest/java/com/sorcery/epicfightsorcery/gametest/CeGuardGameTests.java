package com.sorcery.epicfightsorcery.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.guard.GuardDebug;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer.Verdict;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.FocusGainRules;
import com.sorcery.epicfightsorcery.energy.skills.Debt;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.energy.skills.StartedSkills;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.data.reloader.SkillReloadListener;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.server.commands.PlayerSkillCommand;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;

/**
 * GameTests of CE Guard as a skill of its own: the parry in the
 * first moment of a block, and the guard slot a Sorcerer cannot change. They run inside the real
 * dedicated server of the "server-start" check, like the ones in {@link SorceryGameTests}, which
 * explains how such a test works.
 * <p>
 * No key is pressed and no attack is animated. The guard is raised with the method the client's
 * request ends in ({@code SkillContainer.requestHold}), and a hit is handed to Epic Fight's own {@code tryHurt}, which asks the guard.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "ceguardgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class CeGuardGameTests {

    private CeGuardGameTests() {
    }

    /** A stand-in player with fresh Sorcery data and an empty guard slot, looking along +Z. */
    static ServerPlayer testPlayer(GameTestHelper helper, String name) {
        ServerPlayer player = TestPlayers.standIn(helper, name);
        // Gives a skill of an earlier test back, then empties the slot of the Human the player is now.
        SorcererSkills.settle(player);
        slotOf(helper, player).setSkill(null);
        Vec3 place = helper.absoluteVec(new Vec3(1.5, 1.0, 0.5));
        player.moveTo(place.x, place.y, place.z, 0.0F, 0.0F);
        player.setYHeadRot(0.0F);
        player.getAbilities().invulnerable = false;
        return player;
    }

    static ServerPlayerPatch patchOf(GameTestHelper helper, ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        return patch;
    }

    private static SkillContainer slotOf(GameTestHelper helper, ServerPlayer player) {
        return patchOf(helper, player).getPlayerSkills().getSkillContainerFor(SkillSlots.GUARD);
    }

    /** Lets go of the guard and raises it again, as a new press of the button does. */
    static void raiseGuard(GameTestHelper helper, ServerPlayer player) {
        raiseGuard(helper, player, true);
    }

    /** What the server does with the client's two packets: the mod's word about the button, then Epic Fight's request, which carries no arguments. */
    private static void raiseGuard(GameTestHelper helper, ServerPlayer player, boolean newPress) {
        ServerPlayerPatch patch = patchOf(helper, player);
        patch.resetHolding();
        patch.toEpicFightMode(false);
        CeGuardSkill.announce(player, newPress);
        helper.assertTrue(slotOf(helper, player).requestHold(patch, null) && patch.isHoldingSkill(SorcerySkills.CE_GUARD.get()),
            "Epic Fight did not raise the guard with " + player.getMainHandItem());
    }

    static Verdict lastVerdict(ServerPlayer player) {
        return player.getData(SorceryAttachments.LAST_PARRY_CHECK).map(GuardDebug.LastParryCheck::result)
            .map(ParryTimer.Result::verdict).orElse(null);
    }

    /**
     * A bare-handed Sorcerer and a zombie in front of him. In the first moment of the block the
     * hit is parried: it is stopped, neither Focus nor stamina pays, and the zombie staggers and
     * slides away. After the window the same hit is a plain block that costs stamina (the Focus pays for no block), holds the
     * zombie for a moment ({@link HoldStunGameTests}) and does not push it. A guard raised again at once has no window, and neither has one that
     * came up by itself while the button stayed down.
     */
    @GameTest(template = "empty")
    public static void theFirstMomentOfABlockParries(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_parry");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.unlockCeStep(CeStep.CE_GUARD);
        data.setFocus(0.5F);
        // An empty pool: a parry takes nothing out of it (ParryFollowUpGameTests).
        data.setCursedEnergy(0.0F);
        helper.assertTrue(SorcererSkills.settle(player), "a Sorcerer with an empty guard slot was not given CE Guard");
        ServerPlayerPatch patch = patchOf(helper, player);
        patch.setStamina(patch.getMaxStamina());
        float stamina = patch.getStamina();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        zombie.setDeltaMovement(Vec3.ZERO);

        // Inside the window. Raising the guard itself is free.
        raiseGuard(helper, player);
        helper.assertTrue(data.getFocus() == 0.5F && patch.getStamina() == stamina, "raising the guard cost Focus or stamina");
        AttackResult parried = patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F);
        helper.assertTrue(!parried.resultType.dealtDamage(), "a parried hit got through");
        helper.assertTrue(lastVerdict(player) == Verdict.PARRIED, "a hit on the tick the guard went up was judged " + lastVerdict(player));
        FocusGainRules.Tuning gains = SorceryConfig.ENERGY.focusGainTuning();
        helper.assertTrue(Math.abs(data.getFocus() - (0.5F + TestPlayers.cells(player, gains.parry() * gains.defenceOnly()))) < 0.0001F && patch.getStamina() == stamina,
            "a parry cost stamina, or did not fill the Focus by its piece: Focus " + data.getFocus());
        helper.assertTrue(TrainingDummy.isStunned(zombie), "a parried zombie does not stagger");
        // With the Punish to come, the push waits for it (DefenseGameTests).
        helper.assertTrue(player.getData(SorceryAttachments.DEFENSE_STATE).parried().isEmpty(), "without the Punish of his style the push waits for it");
        helper.assertTrue(zombie.getDeltaMovement().z > 0.0, "a parried zombie is not pushed away: " + zombie.getDeltaMovement());
        zombie.discard();

        // The same block again, one tick after its window.
        Zombie second = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        second.setDeltaMovement(Vec3.ZERO);
        int window = (int) Math.round(SorceryConfig.GUARD.parryWindowSeconds.get() * 20.0);
        data.setFocus(0.5F);
        raiseGuard(helper, player);
        player.getData(SorceryAttachments.PARRY_TIMER).hit(player.level().getGameTime(), window); // uses this window up
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime() - window, 0, true);
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        AttackResult blocked = patch.tryHurt(player.damageSources().mobAttack(second), 3.0F);
        helper.assertTrue(!blocked.resultType.dealtDamage(), "a blocked hit got through");
        helper.assertTrue(DefenseGameTests.wasShown(FxMoment.BLOW_BLOCKED, shownBefore), "a block was not shown");
        helper.assertTrue(lastVerdict(player) == Verdict.RAISED_TOO_EARLY, "a hit after the window was judged " + lastVerdict(player));
        // The Focus pays nothing and gets the small piece of a block; the stamina pays.
        helper.assertTrue(Math.abs(data.getFocus() - (0.5F + TestPlayers.cells(player, gains.block() * gains.defenceOnly()))) < 0.0001F,
            "after a plain block the Focus is " + data.getFocus());
        helper.assertTrue(patch.getStamina() < stamina, "a plain block cost no stamina");
        helper.assertTrue(TrainingDummy.isStunned(second), "after a plain block the attacker is not held");
        helper.assertTrue(second.getDeltaMovement().horizontalDistance() == 0.0, "a plain block pushed the attacker");

        // Raised again at once: still a block, not a parry.
        raiseGuard(helper, player);
        patch.tryHurt(player.damageSources().mobAttack(second), 3.0F);
        helper.assertTrue(lastVerdict(player) == Verdict.TAPPED, "a guard raised again at once was judged " + lastVerdict(player));

        // Up again by itself, although a parry has just ended every pause.
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime(), 0, true);
        player.getData(SorceryAttachments.PARRY_TIMER).hit(player.level().getGameTime(), window);
        raiseGuard(helper, player, false);
        patch.tryHurt(player.damageSources().mobAttack(second), 3.0F);
        helper.assertTrue(lastVerdict(player) == Verdict.KEPT_HELD, "a guard nobody pressed for was judged " + lastVerdict(player));

        // From behind nothing is parried and nothing is blocked.
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime(), 0, true);
        player.setYHeadRot(180.0F);
        helper.assertTrue(patch.tryHurt(player.damageSources().mobAttack(second), 3.0F).resultType.dealtDamage(),
            "a hit from behind was stopped");

        patch.resetHolding();
        second.discard();
        data.reset();
        SorcererSkills.settle(player);
        helper.succeed();
    }

    /** A profile can make a block cheaper, whichever of the two pays for it. */
    @GameTest(template = "empty")
    public static void aBlockCostsWhatTheProfileSays(GameTestHelper helper) {
        float full = SorceryConfig.ceTuning().capacity();
        for (String who : new String[] {"key up", "key down"}) {
            Price usual = price(helper, who, full, 10.0F);
            Price[] half = new Price[1];
            ProfileNumberGameTests.with(ProfileNumber.BLOCK_COST, 0.5 * SorceryConfig.BALANCE.number(ProfileNumber.BLOCK_COST), () -> half[0] = price(helper, who, full, 10.0F));
            helper.assertTrue(usual.energy() + usual.stamina() > 0.0F && half[0].is(0.5F * usual.energy(), 0.5F * usual.stamina(), false),
                who + ": a block took " + usual + ", and with half the cost " + half[0]);
        }
        helper.succeed();
    }

    /** What a blow on the raised guard took: energy and stamina, in points, and whether the guard broke. */
    private record Price(float energy, float stamina, boolean broke) {
        private boolean is(float energy, float stamina, boolean broke) {
            return Math.abs(this.energy - energy) < 0.01F && Math.abs(this.stamina - stamina) < 0.01F && this.broke == broke;
        }
    }

    /** One blow of a zombie on a fresh guard: with that much energy and stamina, the skill key up or on, as a block or as a parry. */
    private static Price price(GameTestHelper helper, String what, float energy, float stamina) {
        ServerPlayer player = testPlayer(helper, "sorcery_block_energy");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        SorcererSkills.settle(player);
        ServerPlayerPatch patch = patchOf(helper, player);
        // The guard that broke in the case before this one has left him staggering.
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.setStamina(patch.getMaxStamina());
        // Every blow of a series on the guard costs more than the one before it.
        slotOf(helper, player).getDataManager().setData(EpicFightSkillDataKeys.PENALTY, 0.0F);
        if (EnergySkill.THORNS.isOnFor(player) != what.equals("thorns too")) {
            EnergySkill.THORNS.turn(player);
        }
        if (what.equals("switched off")) {
            TestSwitch.BLOCK_ENERGY.flip(player);
        }
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        raiseGuard(helper, player);
        if (!what.equals("a parry")) {
            player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime() - 100, 0, true);
        }
        if (what.equals("borrowed time")) {
            player.setData(SorceryAttachments.DEBT, Debt.of(zombie.getId(), 3, player.level().getGameTime()));
        }
        data.setCursedEnergy(energy);
        patch.setStamina(stamina);
        if (what.startsWith("one press")) {
            SkillKey.setHeld(player, true);
            SkillKey.setHeld(player, false);
            for (int tick = 0; tick < 5; tick++) {
                StartedSkills.look(player);
            }
        }
        if (what.endsWith("and the guard anew")) {
            raiseGuard(helper, player, false);
        }
        if (what.startsWith("one press") && what.endsWith("switched off")) {
            TestSwitch.STARTED_GO_ON.flip(player);
        }
        SkillKey.setHeld(player, !what.equals("key up") && !what.startsWith("one press"));
        // What every client is told, for the wall before his guard: the same as what the block then takes.
        boolean told = SorceryPlayers.view(player).energyPays();
        player.setInvisible(true);
        helper.assertTrue(!SorceryPlayers.view(player).energyPays(), what + ": the wall would give an invisible player away");
        player.setInvisible(false);
        helper.assertTrue(!patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F).resultType.dealtDamage(), what + ": the blow got through");
        // As Epic Fight tells it: a guard that breaks leaves him staggering.
        Price seen = new Price(energy - data.getCursedEnergy(), stamina - patch.getStamina(), patch.getEntityState().hurt());
        // What a broken guard costs on top is no payment for the block, and no client is told of it beforehand.
        float lost = seen.broke() ? CeModel.shareOf(SorceryConfig.BALANCE.number(ProfileNumber.GUARD_BREAK_LOSS), SorceryConfig.ceTuning()) : 0.0F;
        helper.assertTrue(what.equals("a parry") || told == seen.energy() - lost > 0.0F, what + ": the clients were told that energy pays: " + told + ", and the block took " + seen);
        SpecialFxPayload shown = SpecialFx.lastSent();
        // The Thorns are told of after the block.
        helper.assertTrue(what.equals("a parry") || what.equals("thorns too") || seen.broke() || shown.moment() == FxMoment.BLOW_BLOCKED && shown.strength() > 0.0F == seen.energy() > 0.0F,
            what + ": shown was " + shown + " for " + seen);
        SkillKey.setHeld(player, false);
        if (what.startsWith("one press") && what.endsWith("switched off")) {
            TestSwitch.STARTED_GO_ON.flip(player);
        }
        player.removeData(SorceryAttachments.DEBT);
        zombie.discard();
        patch.resetHolding();
        data.reset();
        SorcererSkills.settle(player);
        return seen;
    }

    /** A guard that breaks takes a share of the full bar in a balance profile that says so, and nothing in the others. A block that holds never does. */
    @GameTest(template = "empty")
    public static void aBrokenGuardTakesEnergyInAProfileThatSaysSo(GameTestHelper helper) {
        float full = SorceryConfig.ceTuning().capacity();
        float stamina = patchOf(helper, testPlayer(helper, "sorcery_block_energy")).getMaxStamina();
        Price usual = price(helper, "key up", full, 0.0F);
        Price[] hard = new Price[2];
        ProfileNumberGameTests.with(ProfileNumber.GUARD_BREAK_LOSS, 0.2, () -> {
            hard[0] = price(helper, "key up", full, 0.0F);
            hard[1] = price(helper, "key up", full, stamina);
        });
        helper.assertTrue(usual.is(0.0F, 0.0F, true), "without a loss in the profile: " + usual);
        helper.assertTrue(hard[0].is(0.2F * full, 0.0F, true), "with a fifth of the bar: " + hard[0]);
        helper.assertTrue(!hard[1].broke() && hard[1].energy() == 0.0F, "the guard held: " + hard[1]);
        helper.succeed();
    }

    /**
     * With the skill key on cursed energy pays the stamina of a block, so much for each point of it; what it does not cover stays with the
     * stamina, and the guard breaks only when both together are too little. The Thorns take their own price on top. A parry is free, and with the
     * key up, no energy, on borrowed time or with the switch off everything is as before. One press feeds this guard until it comes down, and not the next one.
     */
    @GameTest(template = "empty")
    public static void withTheSkillKeyCursedEnergyPaysForTheBlock(GameTestHelper helper) {
        ServerPlayer somebody = testPlayer(helper, "sorcery_block_energy");
        float full = SorceryConfig.ceTuning().capacity();
        float stamina = patchOf(helper, somebody).getMaxStamina();
        Price plain = price(helper, "key up", full, stamina);
        float cost = plain.stamina();
        helper.assertTrue(cost > 0.1F && cost < stamina / 2.0F && plain.is(0.0F, cost, false), "a plain block took " + plain);
        float energy = cost * SorceryConfig.GUARD.energyPerStamina.get().floatValue();
        float thorns = EnergySkill.THORNS.price();

        List<String> wrong = new ArrayList<>();
        Map<String, Price[]> cases = new LinkedHashMap<>();
        cases.put("a full bar", new Price[] {price(helper, "key on", full, stamina), new Price(energy, 0.0F, false)});
        cases.put("no stamina left", new Price[] {price(helper, "key on", full, 0.0F), new Price(energy, 0.0F, false)});
        cases.put("energy for half of the blow", new Price[] {price(helper, "key on", energy / 2.0F, stamina), new Price(energy / 2.0F, cost / 2.0F, false)});
        cases.put("energy for half of the blow and no stamina", new Price[] {price(helper, "key on", energy / 2.0F, 0.0F), new Price(energy / 2.0F, 0.0F, true)});
        cases.put("no energy", new Price[] {price(helper, "key on", 0.0F, stamina), new Price(0.0F, cost, false)});
        cases.put("neither", new Price[] {price(helper, "key on", 0.0F, 0.0F), new Price(0.0F, 0.0F, true)});
        cases.put("with the Thorns", new Price[] {price(helper, "thorns too", full, stamina), new Price(energy + thorns, 0.0F, false)});
        cases.put("a parry", new Price[] {price(helper, "a parry", full, stamina), new Price(0.0F, 0.0F, false)});
        cases.put("on borrowed time", new Price[] {price(helper, "borrowed time", full, stamina), new Price(0.0F, cost, false)});
        cases.put("one press for this guard", new Price[] {price(helper, "one press", full, stamina), new Price(energy, 0.0F, false)});
        cases.put("one press, and then the guard anew", new Price[] {price(helper, "one press and the guard anew", full, stamina), new Price(0.0F, cost, false)});
        cases.put("one press, and the rule off", new Price[] {price(helper, "one press, switched off", full, stamina), new Price(0.0F, cost, false)});
        cases.put("the switch off", new Price[] {price(helper, "switched off", full, stamina), new Price(0.0F, cost, false)});
        cases.forEach((what, both) -> {
            if (!both[0].is(both[1].energy(), both[1].stamina(), both[1].broke())) {
                wrong.add(what + ": took " + both[0] + " and not " + both[1]);
            }
        });
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * An arrow whose damage reaches the guard is stopped inside the window. A plain block lets it through, as Epic Fight's Guard does. The
     * archer feels nothing. In the game a shot at bare hands never gets that far: {@code DefenseGameTests.aShotFromFarIsStoppedInTheWayOfTheStyle}.
     */
    @GameTest(template = "empty")
    public static void anArrowIsParriedButNotBlocked(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_parry_arrow");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        SorcererSkills.settle(player);
        ServerPlayerPatch patch = patchOf(helper, player);
        Zombie archer = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        Arrow arrow = helper.spawn(EntityType.ARROW, new BlockPos(1, 2, 1));

        raiseGuard(helper, player);
        helper.assertTrue(!patch.tryHurt(player.damageSources().arrow(arrow, archer), 3.0F).resultType.dealtDamage(),
            "an arrow in the first moment of the block got through");
        helper.assertTrue(lastVerdict(player) == Verdict.PARRIED, "the arrow was judged " + lastVerdict(player));
        helper.assertTrue(!TrainingDummy.isStunned(archer), "the archer was staggered from a distance");

        // The parry used this block's window up, so the next arrow meets a plain block.
        helper.assertTrue(patch.tryHurt(player.damageSources().arrow(arrow, archer), 3.0F).resultType.dealtDamage(),
            "a plain block stopped an arrow");

        patch.resetHolding();
        arrow.discard();
        archer.discard();
        data.reset();
        SorcererSkills.settle(player);
        helper.succeed();
    }

    /**
     * Nothing takes CE Guard out of a Sorcerer's guard slot: not the method Epic Fight's skill
     * screen and skill books end in, and not its three commands. The dodge slot with the dash of
     * the style is as firm, and a Human's guard slot is open.
     */
    @GameTest(template = "empty")
    public static void aSorcerersGuardSlotIsLocked(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_guard_lock");
        SkillContainer guard = slotOf(helper, player);
        Skill ceGuard = SorcerySkills.CE_GUARD.get();

        helper.assertFalse(SorcererSkills.settle(player), "a Human's guard slot was changed");
        helper.assertTrue(guard.setSkill(EpicFightSkills.PARRYING.get()), "a Human could not take Parrying");
        helper.assertFalse(guard.setSkill(ceGuard), "CE Guard took the place of a Human's own guard skill");
        helper.assertTrue(guard.setSkill(null), "a Human could not empty the slot");

        SorceryPlayers.get(player).awaken();
        helper.assertTrue(SorcererSkills.settle(player) && guard.getSkill() == ceGuard, "a Sorcerer was not given CE Guard");
        helper.assertFalse(guard.setSkill(EpicFightSkills.PARRYING.get()), "Parrying could be put over CE Guard");
        helper.assertFalse(guard.setSkill(null), "the slot could be emptied");
        // Epic Fight reloads every skill this way when a player joins or data packs are read again.
        helper.assertTrue(guard.setSkill(ceGuard, true), "CE Guard could not be reloaded");

        CommandSourceStack console = helper.getLevel().getServer().createCommandSourceStack();
        try {
            PlayerSkillCommand.removeSkill(console, List.of(player), SkillSlots.GUARD, null);
            PlayerSkillCommand.clearSkill(console, List.of(player));
        } catch (CommandSyntaxException e) {
            helper.fail("Epic Fight's command failed in an unexpected way: " + e.getMessage());
        }
        boolean refused = false;
        try {
            PlayerSkillCommand.addSkill(console, List.of(player), SkillSlots.GUARD, EpicFightSkills.IMPACT_GUARD);
        } catch (CommandSyntaxException e) {
            refused = true;
        }
        helper.assertTrue(refused, "/epicfight skill add did not report a failure");
        helper.assertTrue(guard.getSkill() == ceGuard, "after Epic Fight's commands the guard slot holds " + guard.getSkill());

        SkillContainer dodge = patchOf(helper, player).getPlayerSkills().getSkillContainerFor(SkillSlots.DODGE);
        helper.assertTrue(!dodge.setSkill(EpicFightSkills.ROLL.get()) && dodge.getSkill() == SorcerySkills.STYLE_DODGE.get(),
            "the dodge slot of a Sorcerer holds " + dodge.getSkill());

        SorceryPlayers.get(player).reset();
        SorcererSkills.settle(player);
        helper.succeed();
    }

    /**
     * A save with CE Guard in the slot is read back, also when Epic Fight reads its part before
     * the player is known to be a Sorcerer. A path change waits until the guard is down.
     */
    @GameTest(template = "empty")
    public static void ceGuardSurvivesASaveAndWaitsForTheGuardToDrop(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_guard_save");
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryPlayers.get(player).awaken();
        SorcererSkills.settle(player);
        CompoundTag save = patch.getPlayerSkills().write(new CompoundTag());

        ServerPlayer loaded = testPlayer(helper, "sorcery_guard_save_loaded");
        patchOf(helper, loaded).getPlayerSkills().read(save);
        helper.assertTrue(slotOf(helper, loaded).getSkill() == SorcerySkills.CE_GUARD.get(), "CE Guard did not come back from the save");
        SorceryPlayers.get(loaded).awaken();
        helper.assertFalse(SorcererSkills.settle(loaded), "the loaded Sorcerer's slot was not right");

        raiseGuard(helper, player);
        SorceryPlayers.get(player).setPath(SorceryPath.HUMAN);
        helper.assertFalse(SorcererSkills.settle(player), "CE Guard was taken away while the guard was up");
        patch.resetHolding();
        helper.assertTrue(SorcererSkills.settle(player), "CE Guard stayed with a Human");

        SorceryPlayers.get(loaded).reset();
        SorcererSkills.settle(loaded);
        helper.succeed();
    }

    /** CE Guard blocks with bare hands and a sword, cannot be picked in the skill screen of creative mode, and has no skill book. */
    @GameTest(template = "empty")
    public static void ceGuardIsRegisteredAndNotForPicking(GameTestHelper helper) {
        CeGuardSkill ceGuard = SorcerySkills.CE_GUARD.get();
        helper.assertTrue(ceGuard.getAvailableWeaponCategories().containsAll(List.of(WeaponCategories.FIST, WeaponCategories.SWORD)),
            "CE Guard does not block with bare hands or with a sword");
        Collection<Skill> offered = SkillReloadListener.getSkills(skill -> skill.getCategory() == SkillSlots.GUARD.category());
        helper.assertTrue(offered.contains(EpicFightSkills.PARRYING.get()), "the list of guard skills lost Parrying");
        helper.assertFalse(offered.contains(ceGuard), "CE Guard is on the list of skills to pick");
        helper.assertTrue(ceGuard.getCreativeTab() != null, "Epic Fight would make a skill book for CE Guard");
        helper.succeed();
    }
}
