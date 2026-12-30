package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.KeptShot;
import com.sorcery.epicfightsorcery.energy.skills.Ricochet;
import com.sorcery.epicfightsorcery.energy.skills.SentShot;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import javax.annotation.Nullable;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** The Ricochet: a parried shot flies back into whoever shot it, for a tenth of the bar, and only when the player asks for it. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RicochetGameTests {

    private RicochetGameTests() {
    }

    private static final float CLOSE = 0.01F;
    /** More ticks than an arrow needs for six blocks. */
    private static final int FLIES_FOR = 20;
    /** Ticks an arrow needs from {@link DefenseGameTests#shot} five blocks ahead, where he sees it, to his body. */
    private static final int SEEN_BEFORE = 3;

    /** What one parried shot led to. */
    private record Seen(String clip, boolean held, float paid, float focus, float archerLost, float otherLost, boolean his, boolean shown) {
        private boolean wentAside() {
            return !held && paid == 0.0F && archerLost == 0.0F && otherLost == 0.0F && !his && !shown;
        }
    }

    /** One shot from an archer six blocks ahead, and what became of it. */
    private static final class Shot {
        private final GameTestHelper helper;
        private final ServerPlayerPatch patch;
        private final ServerPlayer player;
        private Mob archer;
        @Nullable
        private Mob other;
        private EntityType<? extends Projectile> type = EntityType.ARROW;
        private boolean archerIsBehind;

        private Shot(GameTestHelper helper, FightingStyle style, boolean parry) {
            this.helper = helper;
            this.patch = DefenseGameTests.shotAt(helper, style, parry);
            this.player = patch.getOriginal();
            this.archer = tough(DefenseGameTests.toughZombie(helper, 6.0));
            SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
            SorceryPlayers.get(player).setFocus(0.0F);
            SkillKey.setHeld(player, true);
            DefenseGameTests.staminaPaysForBlocks(player);
        }

        /** A second enemy: so far to his left and ahead. */
        private Shot another(double left, double ahead) {
            other = tough(DefenseGameTests.toughZombie(helper, ahead));
            other.setPos(player.position().add(left, 0.0, ahead));
            return this;
        }

        /** Somebody else shoots, with what he shoots. */
        private Shot by(EntityType<? extends Mob> shooter, EntityType<? extends Projectile> what) {
            archer.discard();
            archer = tough(SpecialMoveGameTests.put(helper, shooter, 6.0));
            archer.getAttribute(Attributes.MAX_HEALTH).setBaseValue(DefenseGameTests.TOUGH);
            archer.setHealth(DefenseGameTests.TOUGH);
            type = what;
            return this;
        }

        /** The archer has run behind him while the arrow was on its way: it cannot go back to him. */
        private Shot archerRunsBehind() {
            archerIsBehind = true;
            return this;
        }

        private static Mob tough(Mob mob) {
            mob.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
            return mob;
        }

        /** One tick of the game: it keeps where the shot was before it lets it fly, and by that the skill knows one that stands. */
        private static void aTick(Projectile shot) {
            Ricochet.tick();
            shot.setOldPosAndRot();
            shot.tick();
        }

        private Seen flies() {
            Projectile shot = DefenseGameTests.shot(helper, type, archer, player, 5.0);
            if (archerIsBehind) {
                archer.setPos(player.position().add(0.0, 0.0, -6.0));
            }
            DefenseGameTests.looksOut(player);
            String clip = String.valueOf(patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName());
            SpecialFxPayload shownBefore = SpecialFx.lastSent();
            DefenseGameTests.impact(shot, player);
            boolean held = Ricochet.isHeld(shot);
            boolean shown = DefenseGameTests.wasShown(FxMoment.SHOT_TURNS_ROUND, shownBefore) && SpecialFx.lastSent().targets().getFirst() == shot.getId();
            if (held) {
                for (int tick = 0; tick < FLIES_FOR && shot.isAlive(); tick++) {
                    aTick(shot);
                }
            }
            Seen seen = new Seen(clip, held, SorceryConfig.ceTuning().capacity() - SorceryPlayers.get(player).getCursedEnergy(), SorceryPlayers.get(player).getFocus(),
                DefenseGameTests.TOUGH - archer.getHealth(), other == null ? 0.0F : DefenseGameTests.TOUGH - other.getHealth(), shot.getOwner() == player, shown);
            shot.discard();
            archer.discard();
            if (other != null) {
                other.discard();
            }
            SkillKey.setHeld(player, false);
            DefenseGameTests.leave(patch);
            return seen;
        }
    }

    private static float price() {
        return EnergySkill.RICOCHET.price() * SorceryConfig.ceTuning().capacity();
    }

    /**
     * Every style: the arrow goes back into the archer, also past somebody nearer; he pays a tenth and his Focus fills as with any parry. Only when the archer
     * is not in front of him any more the nearest enemy is hit.
     */
    @GameTest(template = "empty")
    public static void aParriedArrowFliesBackIntoTheArcher(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            Seen back = new Shot(helper, style, true).flies();
            boolean ahead = back.clip().equals(clip(style, true, false)) || back.clip().equals(clip(style, false, false));
            if (!ahead || !back.held() || Math.abs(back.paid() - price()) > CLOSE || !(back.focus() > 0.0F) || !(back.archerLost() > 0.0F) || !back.his() || !back.shown()) {
                wrong.add(style.id() + ", only the archer: " + back);
            }
            // Yaw 0: his left is where x is greater.
            for (double left : new double[] {2.5, -2.5}) {
                Seen past = new Shot(helper, style, true).another(left, 3.0).flies();
                if (!(past.archerLost() > 0.0F) || past.otherLost() != 0.0F || Math.abs(past.paid() - price()) > CLOSE) {
                    wrong.add(style.id() + ", past somebody nearer, " + left + " to his left: " + past);
                }
                Seen near = new Shot(helper, style, true).another(left, 3.0).archerRunsBehind().flies();
                if (!near.clip().equals(clip(style, left < 0.0, true)) || Math.abs(near.paid() - price()) > CLOSE || !(near.otherLost() > 0.0F) || near.archerLost() != 0.0F) {
                    wrong.add(style.id() + ", the archer is behind him and somebody " + left + " to his left: " + near);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** What a blaze, a ghast and a llama throw comes back too, and hurts them although fire does nothing to a blaze. */
    @GameTest(template = "empty")
    public static void fireballsAndSpitComeBackToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Map<EntityType<? extends Mob>, EntityType<? extends Projectile>> shooters = Map.of(
            EntityType.BLAZE, EntityType.SMALL_FIREBALL, EntityType.GHAST, EntityType.FIREBALL, EntityType.LLAMA, EntityType.LLAMA_SPIT);
        shooters.forEach((shooter, what) -> {
            Seen seen = new Shot(helper, FightingStyle.DIVERGENT, true).by(shooter, what).flies();
            // A ghast dies of its own fireball, as when a player strikes it back.
            boolean enough = shooter == EntityType.GHAST ? seen.archerLost() == DefenseGameTests.TOUGH : seen.archerLost() > 0.0F;
            if (!seen.held() || !enough || Math.abs(seen.paid() - price()) > CLOSE) {
                wrong.add(shooter + ": " + seen);
            }
        });
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** An enemy who touches him, one an arm's length away and one far round to the side: the shot does not start inside the enemy, and not through the player. */
    @GameTest(template = "empty")
    public static void anEnemyVeryNearOrFarRoundIsHitToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double[] place : new double[][] {{0.0, 0.7}, {0.3, 1.1}, {-0.4, 1.4}, {2.0, 0.3}, {-2.0, 0.3}, {-1.0, 0.6}}) {
            Shot shot = new Shot(helper, FightingStyle.DIVERGENT, true).another(place[0], place[1]).archerRunsBehind();
            float health = shot.player.getHealth();
            Seen seen = shot.flies();
            if (!seen.held() || !(seen.otherLost() > 0.0F) || seen.archerLost() != 0.0F || shot.player.getHealth() != health) {
                wrong.add(place[0] + " to his left, " + place[1] + " ahead: " + seen + ", he has " + shot.player.getHealth() + " of " + health);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static String clip(FightingStyle style, boolean rightArm, boolean aside) {
        return SorceryDefense.sendsBack(style, rightArm, aside).registryName().toString();
    }

    /** With the key up, an empty bar, a plain block or the skill switched off it is the parry or block as before, and nothing is paid. */
    @GameTest(template = "empty")
    public static void withoutTheKeyOrTheEnergyAShotGoesAside(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : List.of(FightingStyle.DIVERGENT, FightingStyle.BRACED)) {
            for (String what : List.of("key up", "a plain block", "switched off")) {
                Shot shot = new Shot(helper, style, !what.equals("a plain block"));
                SkillKey.setHeld(shot.player, !what.equals("key up"));
                Seen seen;
                SorceryConfig.ENERGY_SKILLS.ricochetOn.set(!what.equals("switched off"));
                try {
                    seen = shot.flies();
                } finally {
                    SorceryConfig.ENERGY_SKILLS.ricochetOn.set(true);
                }
                if (!seen.wentAside()) {
                    wrong.add(style.id() + ", " + what + ": " + seen);
                }
            }
            Shot poor = new Shot(helper, style, true);
            float little = price() / 2.0F;
            SorceryPlayers.get(poor.player).setCursedEnergy(little);
            Seen seen = poor.flies();
            // The bar fills by itself, so there may be a little more in it.
            if (seen.held() || seen.archerLost() != 0.0F || SorceryConfig.ceTuning().capacity() - seen.paid() < little - CLOSE) {
                wrong.add(style.id() + ", with too little energy: " + seen);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * How long before a blow or an arrow the guard may go up: the arrow has the shorter window, seen from far or not and with a sword too, and it is counted
     * until the arrow is there. One that the Ricochet sends back has the window of the blow. Other numbers in the settings count at once.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void anArrowHasAShorterParryThanABlow(GameTestHelper helper) {
        double blow = SorceryConfig.GUARD.parryWindowSeconds.get();
        double shot = SorceryConfig.GUARD.shotsParryWindowSeconds.get();
        List<String> wrong = new ArrayList<>();
        try {
            for (double[] windows : new double[][] {{blow, shot}, {0.5, 0.3}, {0.3, 0.0}}) {
                SorceryConfig.GUARD.parryWindowSeconds.set(windows[0]);
                SorceryConfig.GUARD.shotsParryWindowSeconds.set(windows[1]);
                int longer = (int) Math.round(windows[0] * 20.0);
                int shorter = (int) Math.round(windows[1] * 20.0);
                for (String what : List.of("a blow", "an arrow", "an arrow from near", "an arrow at a sword", "an arrow with the key")) {
                    int window = what.equals("a blow") || what.endsWith("key") ? longer : shorter;
                    TreeSet<Integer> parried = new TreeSet<>();
                    for (int ticks = 0; ticks <= longer + 1; ticks++) {
                        if (isParried(helper, what, ticks)) {
                            parried.add(ticks);
                        }
                    }
                    TreeSet<Integer> expected = new TreeSet<>();
                    // An arrow from far needs three ticks from the place where it is seen: the guard was up before that, or goes up now.
                    for (int ticks = isFromFar(what) ? SEEN_BEFORE : 0; ticks < window; ticks++) {
                        expected.add(ticks);
                    }
                    if (!parried.equals(expected)) {
                        wrong.add(what + " with " + windows[0] + " s and " + windows[1] + " s: parried with the guard up for " + parried + " ticks and not " + expected);
                    }
                }
            }
        } finally {
            SorceryConfig.GUARD.parryWindowSeconds.set(blow);
            SorceryConfig.GUARD.shotsParryWindowSeconds.set(shot);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static boolean isFromFar(String what) {
        return what.equals("an arrow") || what.endsWith("key");
    }

    /** @param ticks so long the guard is up when it is there */
    private static boolean isParried(GameTestHelper helper, String what, int ticks) {
        int still = isFromFar(what) ? SEEN_BEFORE : 0;
        if (ticks < still) {
            return false;
        }
        Shot fight = new Shot(helper, FightingStyle.BRACED, true);
        fight.player.removeData(SorceryAttachments.LAST_PARRY_CHECK);
        SkillKey.setHeld(fight.player, what.endsWith("key"));
        if (what.endsWith("sword")) {
            fight.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        }
        fight.player.getData(SorceryAttachments.PARRY_TIMER).raised(fight.player.level().getGameTime() - (ticks - still), 0, true);
        Projectile shot = what.equals("a blow") ? null : DefenseGameTests.shot(helper, EntityType.ARROW, fight.archer, fight.player, still > 0 ? 5.0 : 1.0);
        if (shot == null) {
            fight.patch.tryHurt(fight.player.damageSources().mobAttack(fight.archer), 3.0F);
        } else if (what.endsWith("sword")) {
            // A weapon has no arm that waves it aside: the arrow's damage comes to the guard.
            fight.patch.tryHurt(fight.player.damageSources().arrow((AbstractArrow) shot, fight.archer), 3.0F);
        } else if (still > 0) {
            DefenseGameTests.looksOut(fight.player);
        } else {
            DefenseGameTests.impact(shot, fight.player);
        }
        boolean parried = CeGuardGameTests.lastVerdict(fight.player) == ParryTimer.Verdict.PARRIED;
        if (shot != null) {
            shot.discard();
        }
        fight.archer.discard();
        SkillKey.setHeld(fight.player, false);
        DefenseGameTests.leave(fight.patch);
        return parried;
    }

    /**
     * A skeleton's arrow stays one that nobody can pick up. Somebody else's trident is the player's until it has hit, so that the hit counts as his, and then its
     * owner's again.
     */
    @GameTest(template = "empty")
    public static void whatFliesBackIsNoLoot(GameTestHelper helper) {
        for (EntityType<? extends AbstractArrow> type : List.of(EntityType.ARROW, EntityType.TRIDENT)) {
            Shot shot = new Shot(helper, FightingStyle.BRACED, true);
            AbstractArrow arrow = (AbstractArrow) DefenseGameTests.shot(helper, type, shot.archer, shot.player, 5.0);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            DefenseGameTests.looksOut(shot.player);
            DefenseGameTests.impact(arrow, shot.player);
            boolean his = arrow.getOwner() == shot.player;
            for (int tick = 0; tick < FLIES_FOR && arrow.isAlive(); tick++) {
                Shot.aTick(arrow);
            }
            Ricochet.tick();
            DamageSource hit = shot.archer.getLastDamageSource();
            boolean hisHit = hit != null && hit.getEntity() == shot.player;
            boolean givenBack = type != EntityType.TRIDENT || arrow.getOwner() == shot.archer;
            float lost = DefenseGameTests.TOUGH - shot.archer.getHealth();
            AbstractArrow.Pickup pickup = arrow.pickup;
            arrow.discard();
            shot.archer.discard();
            SkillKey.setHeld(shot.player, false);
            DefenseGameTests.leave(shot.patch);
            helper.assertTrue(his && hisHit && givenBack && lost > 0.0F && pickup == AbstractArrow.Pickup.DISALLOWED,
                type + ": his " + his + ", the hit is his " + hisHit + ", the archer lost " + lost + ", given back " + givenBack + ", pickup " + pickup);
        }
        helper.succeed();
    }

    // =====================================================================
    // Its variations
    // =====================================================================

    /** What a shot of these tests does by itself: a plain arrow that flies two blocks a tick. */
    private static final float AN_ARROW = 4.0F;

    private static Shot trying(GameTestHelper helper, TestSwitch variation) {
        Shot shot = new Shot(helper, FightingStyle.BRACED, true);
        shot.player.removeData(SorceryAttachments.SHOT_IN_ORB);
        if (!variation.isOn(shot.player)) {
            helper.assertTrue(variation.flip(shot.player), "the switch did not give him " + variation.shownName());
        }
        return shot;
    }

    private static void leaves(Shot shot, TestSwitch variation) {
        his(shot).forEach(Projectile::discard);
        shot.archer.discard();
        shot.player.removeData(SorceryAttachments.SHOT_IN_ORB);
        if (variation.isOn(shot.player)) {
            variation.flip(shot.player);
        }
        SkillKey.setHeld(shot.player, false);
        DefenseGameTests.leave(shot.patch);
    }

    /** An arrow of the archer comes and is parried. It is at his arm for as long as it turns there. */
    private static Projectile parried(Shot shot) {
        Projectile arrow = DefenseGameTests.shot(shot.helper, EntityType.ARROW, shot.archer, shot.player, 5.0);
        DefenseGameTests.looksOut(shot.player);
        DefenseGameTests.impact(arrow, shot.player);
        return arrow;
    }

    private static List<AbstractArrow> his(Shot shot) {
        return shot.player.level().getEntitiesOfClass(AbstractArrow.class, shot.player.getBoundingBox().inflate(12.0), arrow -> arrow.isAlive() && arrow.getOwner() == shot.player);
    }

    private static void fly(List<AbstractArrow> arrows) {
        for (int tick = 0; tick < FLIES_FOR; tick++) {
            arrows.stream().filter(Projectile::isAlive).forEach(arrow -> {
                arrow.setOldPosAndRot();
                arrow.tick();
            });
        }
    }

    /**
     * Arrow catch: the arrow leaves the world for the price of a Ricochet, also with nobody to send it to. The next one goes back as ever, because his
     * shoulder is taken. His next blow sends the first one off with more than twice its damage, past a shield, and whoever it meets is stunned.
     */
    @GameTest(template = "empty")
    public static void theArrowCatchKeepsAShotForHisNextBlow(GameTestHelper helper) {
        Shot shot = trying(helper, TestSwitch.ARROW_CATCH);
        float full = SorceryPlayers.get(shot.player).getCursedEnergy();
        double ahead = shot.archer.getZ();
        shot.archer.setPos(shot.archer.getX(), shot.archer.getY(), shot.player.getZ() - 6.0);
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        Projectile first = parried(shot);
        boolean shown = DefenseGameTests.wasShown(FxMoment.SHOT_KEPT, shownBefore);
        Ricochet.tick();
        Ricochet.tick();
        boolean kept = first.isRemoved() && KeptShot.waits(shot.player);
        float paid = full - SorceryPlayers.get(shot.player).getCursedEnergy();

        shot.archer.setPos(shot.archer.getX(), shot.archer.getY(), ahead);
        boolean hasRoom = KeptShot.waits(shot.player);
        Projectile second = DefenseGameTests.shot(helper, EntityType.ARROW, shot.archer, shot.player, 5.0);
        boolean goesBack = hasRoom && Ricochet.comes(shot.player, second);
        shot.archer.setPos(shot.archer.getX(), shot.archer.getY(), shot.player.getZ() - 6.0);
        boolean butNotKept = !Ricochet.comes(shot.player, second);
        second.discard();
        shot.archer.setPos(shot.archer.getX(), shot.archer.getY(), ahead);

        VariationGameTests.swing(shot.patch, SorceryStyleHits.of(FightingStyle.BRACED).combo().get(0));
        List<AbstractArrow> spear = his(shot);
        boolean gone = spear.size() == 1 && !KeptShot.waits(shot.player);
        fly(spear);
        float lost = DefenseGameTests.TOUGH - shot.archer.getHealth();
        float meant = AN_ARROW * SorceryConfig.ENERGY_SKILLS.arrowCatchDamage.get().floatValue();
        DamageSource hit = shot.archer.getLastDamageSource();
        boolean pastAShield = hit != null && hit.is(SentShot.DAMAGE_TYPE) && hit.is(DamageTypeTags.BYPASSES_SHIELD) && hit.getEntity() == shot.player;
        boolean stunned = TrainingDummy.isStunned(shot.archer);
        leaves(shot, TestSwitch.ARROW_CATCH);
        helper.assertTrue(shown && kept && Math.abs(paid - price()) < CLOSE, "shown " + shown + ", kept " + kept + ", paid " + paid + " of " + price());
        helper.assertTrue(goesBack && butNotKept, "a second shot goes back " + goesBack + " and is not kept " + butNotKept);
        helper.assertTrue(gone && Math.abs(lost - meant) < CLOSE && pastAShield && stunned,
            "arrows that left with the blow " + spear.size() + ", the archer lost " + lost + " of " + meant + ", past a shield " + pastAShield + ", stunned " + stunned);
        helper.succeed();
    }

    /** The shot in the orb falls apart when its time is over, and the next blow is one like any other. */
    @GameTest(template = "empty")
    public static void theShotInTheOrbFallsApart(GameTestHelper helper) {
        Shot shot = trying(helper, TestSwitch.ARROW_CATCH);
        parried(shot);
        Ricochet.tick();
        Ricochet.tick();
        KeptShot.look(shot.player);
        boolean waits = KeptShot.waits(shot.player);
        // The world's clock stands still inside a test, so its time comes to it.
        shot.player.setData(SorceryAttachments.SHOT_IN_ORB, shot.player.getData(SorceryAttachments.SHOT_IN_ORB)
            .map(orb -> new KeptShot.InOrb(orb.type(), orb.written(), orb.speed(), helper.getLevel().getGameTime())));
        KeptShot.look(shot.player);
        boolean over = !KeptShot.waits(shot.player);
        VariationGameTests.swing(shot.patch, SorceryStyleHits.of(FightingStyle.BRACED).combo().get(0));
        int left = his(shot).size();
        leaves(shot, TestSwitch.ARROW_CATCH);
        helper.assertTrue(waits && over && left == 0, "waits at first " + waits + ", falls apart " + over + ", arrows that left with the blow " + left);
        helper.succeed();
    }

    /**
     * Scatter: three needles, each with a part of the arrow's damage. From far only the middle one meets the archer, near him all three do. The two
     * others are no arrows to pick up.
     */
    @GameTest(template = "empty")
    public static void theScatterSendsThreeNeedlesBack(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double[] near : new double[][] {{6.0, 1.0}, {1.6, 3.0}}) {
            Shot shot = trying(helper, TestSwitch.SCATTER);
            shot.archer.setPos(shot.player.position().add(0.0, 0.0, near[0]));
            SpecialFxPayload shownBefore = SpecialFx.lastSent();
            Projectile arrow = DefenseGameTests.shot(helper, EntityType.ARROW, shot.archer, shot.player, 5.0);
            ((AbstractArrow) arrow).pickup = AbstractArrow.Pickup.ALLOWED;
            DefenseGameTests.looksOut(shot.player);
            DefenseGameTests.impact(arrow, shot.player);
            Ricochet.tick();
            Ricochet.tick();
            boolean shown = DefenseGameTests.wasShown(FxMoment.SHOT_SCATTERS, shownBefore);
            List<AbstractArrow> needles = his(shot);
            long loot = needles.stream().filter(needle -> needle.pickup == AbstractArrow.Pickup.ALLOWED).count();
            fly(needles);
            float lost = DefenseGameTests.TOUGH - shot.archer.getHealth();
            float meant = (float) near[1] * AN_ARROW * SorceryConfig.ENERGY_SKILLS.scatterDamage.get().floatValue();
            if (!shown || needles.size() != 3 || loot != 1 || Math.abs(lost - meant) > CLOSE) {
                wrong.add("the archer at " + near[0] + ": shown " + shown + ", needles " + needles.size() + ", to pick up " + loot + ", he lost " + lost + " of " + meant);
            }
            leaves(shot, TestSwitch.SCATTER);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
