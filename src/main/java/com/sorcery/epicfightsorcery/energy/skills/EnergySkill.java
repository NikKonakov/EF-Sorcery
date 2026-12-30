package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.CeCost;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.vow.AshAndBlood;
import com.sorcery.epicfightsorcery.energy.vow.BlindSight;
import com.sorcery.epicfightsorcery.energy.vow.CrushingTide;
import com.sorcery.epicfightsorcery.energy.vow.Overtime;
import com.sorcery.epicfightsorcery.progress.tree.SkillNode;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import com.sorcery.epicfightsorcery.progress.tree.SkillVariation;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The skills of cursed energy: what a Sorcerer spends the violet bar on. One constant for each, with its
 * name, its switch and its price, so that who has a skill and what it costs is asked in one place.
 * <p>
 * A skill belongs to whoever has its node in the skill tree ({@code progress/tree/SkillTree}); only the {@link #CURSED_JUMP} is free. Whoever wants
 * to know whether a player has a skill asks {@link #has} and nothing else.
 */
public enum EnergySkill {
    /** The Zone out of the block with energy: further, and everybody falls ({@link Outburst}). */
    OUTBURST("Outburst", SkillNode.OUTBURST, SorceryConfig.ENERGY_SKILLS.outburstOn, SorceryConfig.ENERGY_SKILLS.outburstPrice),
    /** In the block a part of each blow goes back to whoever struck ({@link Thorns}). The price is for one blow. */
    THORNS("Thorns", SkillNode.THORNS, SorceryConfig.ENERGY_SKILLS.thornsOn, SorceryConfig.ENERGY_SKILLS.thornsPrice),
    /** The dodge key in a stun or on the floor puts him back into the fight, and then it rests ({@link BreakFree}). */
    BREAK_FREE("Breaking free", SkillNode.BREAK_FREE, SorceryConfig.ENERGY_SKILLS.breakFreeOn, SorceryConfig.ENERGY_SKILLS.breakFreePrice),
    /** Whoever runs on with the skill key held is faster for some blocks ({@link CursedRun}). */
    CURSED_SPRINT("Cursed sprint", SkillNode.CURSED_SPRINT, SorceryConfig.ENERGY_SKILLS.cursedRunOn, SorceryConfig.ENERGY_SKILLS.quickLegsPrice),
    /** The dash with energy: farther and over sooner ({@link QuickLegs}). */
    CURSED_DASH_FORWARD("Cursed dash", SkillNode.CURSED_DASH_FORWARD, SorceryConfig.ENERGY_SKILLS.quickLegsOn, SorceryConfig.ENERGY_SKILLS.quickLegsPrice),
    /** The dodge aside, straight or past the enemy, is over sooner ({@link QuickLegs}). */
    CURSED_SIDE_DODGES("Cursed dodges", SkillNode.CURSED_SIDE_DODGES, SorceryConfig.ENERGY_SKILLS.quickLegsDodges, SorceryConfig.ENERGY_SKILLS.quickLegsDodgePrice),
    /** A variation of the Ricochet: a parry with energy also leads a blow of the hand into the enemy beside the attacker ({@link Redirect}). */
    REDIRECT("Redirect", SkillVariation.REDIRECT, SorceryConfig.ENERGY_SKILLS.redirectOn, SorceryConfig.ENERGY_SKILLS.redirectPrice),
    /** A parry of a shot sends it into the nearest enemy ({@link Ricochet}). The price is for one shot that flies back. */
    RICOCHET("Ricochet", SkillNode.RICOCHET, SorceryConfig.ENERGY_SKILLS.ricochetOn, SorceryConfig.ENERGY_SKILLS.ricochetPrice),
    /** An ordinary attack goes through its target and scratches the enemies beside him ({@link Pierce}). The price is for one point of the blow's damage. */
    PIERCE("Pierce", SkillNode.PIERCE, SorceryConfig.ENERGY_SKILLS.pierceOn, SorceryConfig.ENERGY_SKILLS.piercePrice),
    /** He tears a stone out of the ground and throws it, from standing in place of the special ({@link Rubble}). The price is for one block. */
    RUBBLE("Rubble", SkillNode.RUBBLE, SorceryConfig.ENERGY_SKILLS.rubbleOn, SorceryConfig.ENERGY_SKILLS.rubblePrice),
    /** The stone is a chunk of two by two blocks ({@link Rubble#formOf}). The price is for one chunk, in place of that of a block. */
    RUBBLE_CHUNK("The big chunk", SkillNode.RUBBLE_CHUNK, SorceryConfig.ENERGY_SKILLS.rubbleOn, SorceryConfig.ENERGY_SKILLS.rubbleChunkPrice),
    /** A wall sends a thrown enemy back to his fists ({@link Rebound}). The price is for one bounce. */
    REBOUND("Rebound", SkillNode.REBOUND, SorceryConfig.ENERGY_SKILLS.reboundOn, SorceryConfig.ENERGY_SKILLS.reboundPrice),
    /** A blow that would kill gives him time to earn his life back ({@link BorrowedTime}). The price is for one second of that time: the bar is its clock. */
    BORROWED_TIME("Borrowed time", SkillNode.BORROWED_TIME, SorceryConfig.ENERGY_SKILLS.borrowedTimeOn, SorceryConfig.ENERGY_SKILLS.borrowedTimePrice),
    /** Held, the jump key charges a jump that goes higher the longer he holds it ({@link CursedJump}). The price is for a full charge. */
    CURSED_JUMP("Cursed jump", SorceryConfig.ENERGY_SKILLS.cursedJumpOn, SorceryConfig.ENERGY_SKILLS.cursedJumpPrice),
    /** In the air the jump key pushes him off the air once more ({@link AirPushes}). The price is for one push. */
    AIR_PUSHES("Air pushes", SkillNode.AIR_PUSHES, SorceryConfig.ENERGY_SKILLS.airPushesOn, SorceryConfig.ENERGY_SKILLS.airPushPrice),
    /** The charged jump takes him to an enemy who stands higher, with a blow ({@link JumpAtEnemy}). The jump is what he pays for: this is its price. */
    JUMP_AT_ENEMY("Jump at an enemy", SkillNode.JUMP_AT_ENEMY, SorceryConfig.ENERGY_SKILLS.jumpAtEnemyOn, SorceryConfig.ENERGY_SKILLS.cursedJumpPrice),
    /** A variation of the Thorns: the guard keeps a part of every blow, and all of it bursts out as it comes down ({@link StoredPulse}). The price is for one blow. */
    STORED_PULSE("Stored pulse", SkillVariation.STORED_PULSE, SorceryConfig.ENERGY_SKILLS.storedPulseOn, SorceryConfig.ENERGY_SKILLS.storedPulsePrice),
    /** A variation of the Thorns: whoever strikes the guard is slow for a while and not hurt ({@link ShockSlow}). The price is for one blow. */
    SHOCK_SLOW("Shock slow", SkillVariation.SHOCK_SLOW, SorceryConfig.ENERGY_SKILLS.shockSlowOn, SorceryConfig.ENERGY_SKILLS.shockSlowPrice),
    /** A variation of the Pierce: the blow wears down the guard of the one it hits and goes past a part of his armor ({@link CrushingTouch}). */
    CRUSHING_TOUCH("Crushing touch", SkillVariation.CRUSHING_TOUCH, SorceryConfig.ENERGY_SKILLS.crushingTouchOn, SorceryConfig.ENERGY_SKILLS.crushingTouchPrice),
    /** A variation of the Pierce: a blow that would meet nobody meets the enemy straight ahead ({@link PhantomReach}). */
    PHANTOM_REACH("Phantom reach", SkillVariation.PHANTOM_REACH, SorceryConfig.ENERGY_SKILLS.phantomReachOn, SorceryConfig.ENERGY_SKILLS.phantomReachPrice),
    /** A variation of the Outburst: it pulls everybody into one heap in front of his fists ({@link Implosion}). */
    IMPLOSION("Implosion", SkillVariation.IMPLOSION, SorceryConfig.ENERGY_SKILLS.implosionOn, SorceryConfig.ENERGY_SKILLS.implosionPrice),
    /** A variation of the Outburst: shorter, but the guard need not have stopped a blow ({@link OutburstForm#INSTANT_PULSE}). */
    INSTANT_PULSE("Instant pulse", SkillVariation.INSTANT_PULSE, SorceryConfig.ENERGY_SKILLS.instantPulseOn, SorceryConfig.ENERGY_SKILLS.instantPulsePrice),
    /** A variation of breaking free: a wave throws everybody round him back ({@link BreakFreeForm#BLAST_ESCAPE}). */
    BLAST_ESCAPE("Blast escape", SkillVariation.BLAST_ESCAPE, SorceryConfig.ENERGY_SKILLS.blastEscapeOn, SorceryConfig.ENERGY_SKILLS.blastEscapePrice),
    /** A variation of breaking free: for a moment he goes through bodies ({@link PhantomSlip}). */
    PHANTOM_SLIP("Phantom slip", SkillVariation.PHANTOM_SLIP, SorceryConfig.ENERGY_SKILLS.phantomSlipOn, SorceryConfig.ENERGY_SKILLS.phantomSlipPrice),
    /** A variation of Rebound: in the open a seal in the air sends him back like a wall ({@link ReboundForm#SEAL}). */
    PHANTOM_WALL("Phantom wall", SkillVariation.PHANTOM_WALL, SorceryConfig.ENERGY_SKILLS.phantomWallOn, SorceryConfig.ENERGY_SKILLS.phantomWallPrice),
    /** A variation of Rebound: the wall holds him and hurts him once more ({@link ReboundForm#CRUSH}). */
    WALL_CRUSH("Wall crush", SkillVariation.WALL_CRUSH, SorceryConfig.ENERGY_SKILLS.wallCrushOn, SorceryConfig.ENERGY_SKILLS.wallCrushPrice),
    /** A variation of Borrowed Time: it saves him from blasts and magic too, and blows on any enemy pay. It runs at the price of the skill itself. */
    ANY_BLOOD_PAYS("Any blood pays", SkillVariation.ANY_BLOOD_PAYS, SorceryConfig.ENERGY_SKILLS.anyBloodPaysOn, SorceryConfig.ENERGY_SKILLS.borrowedTimePrice),
    /** A variation of Borrowed Time: the clock runs faster, and he strikes harder and does not tire while he owes. */
    DEBTORS_FURY("Debtor's fury", SkillVariation.DEBTORS_FURY, SorceryConfig.ENERGY_SKILLS.debtorsFuryOn, SorceryConfig.ENERGY_SKILLS.debtorsFuryPrice),
    /** A variation of the Ricochet: the shot waits at his shoulder, and his next blow sends it off through any guard ({@link KeptShot}). At the price of the Ricochet. */
    ARROW_CATCH("Arrow catch", SkillVariation.ARROW_CATCH, SorceryConfig.ENERGY_SKILLS.arrowCatchOn, SorceryConfig.ENERGY_SKILLS.ricochetPrice),
    /** A variation of the Ricochet: the shot flies back as three needles. At the price of the Ricochet. */
    SCATTER("Scatter", SkillVariation.SCATTER, SorceryConfig.ENERGY_SKILLS.scatterOn, SorceryConfig.ENERGY_SKILLS.ricochetPrice),
    /** A ring on the ground that parries once for him and keeps harmful effects off him while he stands in it ({@link WardingRing}). */
    WARDING_RING("Warding ring", SkillNode.WARDING_RING, SorceryConfig.ENERGY_SKILLS.wardingRingOn, SorceryConfig.ENERGY_SKILLS.wardingRingPrice),
    /** A quick tap of the energy key melts cursed energy into a cell of Focus ({@link EnergySurge}). */
    ENERGY_SURGE("Energy surge", SkillNode.ENERGY_SURGE, SorceryConfig.ENERGY_SKILLS.energySurgeOn, SorceryConfig.ENERGY_SKILLS.energySurgePrice),
    /** A variation of the Energy Surge: the same tap burns the whole Focus for cursed energy. */
    SURGE_BACK("Surge back", SkillVariation.SURGE_BACK, SorceryConfig.ENERGY_SKILLS.surgeBackOn, SorceryConfig.ENERGY_SKILLS.surgeBackPrice),
    /** Standing still with both keys held: creepers near him lose their fuse and weak mobs stumble back ({@link CursedPresence}). */
    CURSED_PRESENCE("Cursed presence", SkillNode.CURSED_PRESENCE, SorceryConfig.ENERGY_SKILLS.cursedPresenceOn, SorceryConfig.ENERGY_SKILLS.cursedPresencePrice),
    /** A moment in which blasts and magic do little and nothing moves him ({@link CursedShroud}). */
    CURSED_SHROUD("Cursed shroud", SkillNode.CURSED_SHROUD, SorceryConfig.ENERGY_SKILLS.cursedShroudOn, SorceryConfig.ENERGY_SKILLS.cursedShroudPrice),
    /** He sees who is near through walls, and which way the nearest Cursed mob is ({@link CursedSense}). */
    CURSED_SENSE("Cursed sense", SkillNode.CURSED_SENSE, SorceryConfig.ENERGY_SKILLS.cursedSenseOn, SorceryConfig.ENERGY_SKILLS.cursedSensePrice),
    /** He sprints over water and fights on it ({@link SurfaceStride}). Its price is for one second. */
    SURFACE_STRIDE("Surface stride", SkillNode.SURFACE_STRIDE, SorceryConfig.ENERGY_SKILLS.surfaceStrideOn, SorceryConfig.ENERGY_SKILLS.surfaceStridePrice),
    /** A kick off a wall, up and away, and a blow out of it that throws an enemy down ({@link WallVault}). */
    WALL_VAULT("Wall vault", SkillNode.WALL_VAULT, SorceryConfig.ENERGY_SKILLS.wallVaultOn, SorceryConfig.ENERGY_SKILLS.wallVaultPrice),
    /** Blows in the air hold him and the enemy up ({@link SkyHang}). */
    SKY_HANG("Sky hang", SkillNode.SKY_HANG, SorceryConfig.ENERGY_SKILLS.skyHangOn, SorceryConfig.ENERGY_SKILLS.skyHangPrice),
    /** Where he lands the ground slows enemies and keeps them from jumping ({@link HeavyGround}). */
    HEAVY_GROUND("Heavy ground", SkillNode.HEAVY_GROUND, SorceryConfig.ENERGY_SKILLS.heavyGroundOn, SorceryConfig.ENERGY_SKILLS.heavyGroundPrice),
    /** The second impact in an enemy who flies stuns those round him ({@link LivingBomb}). */
    LIVING_BOMB("Living bomb", SkillNode.LIVING_BOMB, SorceryConfig.ENERGY_SKILLS.livingBombOn, SorceryConfig.ENERGY_SKILLS.livingBombPrice),
    /** The dodge back leaves an image of him that mobs go for ({@link AfterimageFeint}). */
    AFTERIMAGE_FEINT("Afterimage feint", SkillNode.AFTERIMAGE_FEINT, SorceryConfig.ENERGY_SKILLS.afterimageFeintOn,
        SorceryConfig.ENERGY_SKILLS.afterimageFeintPrice),
    /** One push off the air more ({@link AirPushes}), at the price of the others. */
    AIR_MASTER("Air master", SkillNode.AIR_MASTER, SorceryConfig.ENERGY_SKILLS.airMasterOn, SorceryConfig.ENERGY_SKILLS.airPushPrice),
    /** Close to death he pays less and strikes faster ({@link RiskVow}). Always on, and free. */
    RISK_VOW("Risk vow", SkillNode.RISK_VOW, SorceryConfig.ENERGY_SKILLS.riskVowOn, () -> CeCost.flat(0.0F)),
    /** In place of that: no guard, and more from every blow and dodge. */
    NO_GUARD_VOW("No-guard vow", SkillVariation.NO_GUARD_VOW, SorceryConfig.ENERGY_SKILLS.noGuardVowOn, () -> CeCost.flat(0.0F));

    private final String shownName;
    private final ModConfigSpec.BooleanValue on;
    private final Supplier<CeCost> cost;
    /** What a player has to have in his skill tree for it. */
    private final Predicate<SkillTree> chosen;
    private final Optional<SkillNode> node;
    private final Optional<SkillVariation> variation;

    /** A skill that is free for every Sorcerer. */
    EnergySkill(String shownName, ModConfigSpec.BooleanValue on, Supplier<CeCost> cost) {
        this(shownName, on, cost, tree -> true, Optional.empty(), Optional.empty());
    }

    /** A skill that costs a point of the skill tree. */
    EnergySkill(String shownName, SkillNode node, ModConfigSpec.BooleanValue on, Supplier<CeCost> cost) {
        this(shownName, on, cost, tree -> tree.has(node), Optional.of(node), Optional.empty());
    }

    /** Another way a skill of the tree can work. */
    EnergySkill(String shownName, SkillVariation variation, ModConfigSpec.BooleanValue on, Supplier<CeCost> cost) {
        this(shownName, on, cost, tree -> tree.has(variation), Optional.empty(), Optional.of(variation));
    }

    EnergySkill(String shownName, ModConfigSpec.BooleanValue on, Supplier<CeCost> cost, Predicate<SkillTree> chosen, Optional<SkillNode> node,
        Optional<SkillVariation> variation) {
        this.shownName = shownName;
        this.on = on;
        this.cost = cost;
        this.chosen = chosen;
        this.node = node;
        this.variation = variation;
    }

    /** The skill this node of the tree opens; empty for one that has no code yet. */
    public static Optional<EnergySkill> of(SkillNode node) {
        return Arrays.stream(values()).filter(skill -> skill.node.filter(node::equals).isPresent()).findFirst();
    }

    /** Is it chosen on its skill and not by a node of its own? */
    public boolean isVariation() {
        return this.variation.isPresent();
    }

    /** The same for a variation of one. */
    public static Optional<EnergySkill> of(SkillVariation variation) {
        return Arrays.stream(values()).filter(skill -> skill.variation.filter(variation::equals).isPresent()).findFirst();
    }

    /** Both sides, while a world is running. Has this server the skill of the node at all? For the rules of the tree. */
    public static boolean isInUse(SkillNode node) {
        return of(node).filter(skill -> skill.on.get()).isPresent();
    }

    /** The same for a variation. */
    public static boolean isInUse(SkillVariation variation) {
        return of(variation).filter(skill -> skill.on.get()).isPresent();
    }

    /** The end of its keys in the lang file: the book names it and says what sets it off ({@code client/book/EnergyView}). */
    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** Does it need the skill key ({@link SkillKey}), or does it come by itself or with another one? */
    public boolean comesWithTheKey() {
        return switch (this) {
            case BREAK_FREE, BLAST_ESCAPE, PHANTOM_SLIP, BORROWED_TIME, ANY_BLOOD_PAYS, DEBTORS_FURY, RISK_VOW, NO_GUARD_VOW -> false;
            default -> true;
        };
    }

    /** Does it only change another skill, whose line in the book is enough for both? */
    public boolean isPartOfAnother() {
        return switch (this) {
            case RUBBLE_CHUNK, JUMP_AT_ENEMY, STORED_PULSE, SHOCK_SLOW, CRUSHING_TOUCH, PHANTOM_REACH, IMPLOSION, INSTANT_PULSE, BLAST_ESCAPE,
                PHANTOM_SLIP, PHANTOM_WALL, WALL_CRUSH, ANY_BLOOD_PAYS, DEBTORS_FURY, ARROW_CATCH, SCATTER, SURGE_BACK, AIR_MASTER, NO_GUARD_VOW -> true;
            default -> false;
        };
    }

    /** As a tester reads it in the fight log and on the test panel. */
    public String shownName() {
        return this.shownName;
    }

    /**
     * Both sides, on a client only for its own player. Is this skill his? It is when he is a Sorcerer, has chosen it in the skill tree and the server has it
     * switched on. A tester can have one the other way round ({@link SkillTrials}), and his own client hears of that. Every skill is decided on the
     * server; the client asks for its keys, the icons and the book.
     */
    public boolean has(Player player) {
        return SorceryPlayers.isSorcerer(player) && this.isOnFor(player) && !this.isSealedFor(player);
    }

    /** Both sides. An Ancient Vow takes the skill from him for as long as he keeps it. */
    private boolean isSealedFor(Player player) {
        return this == RUBBLE && BlindSight.sealsWhatFlies(player) || this == CURSED_SPRINT && CrushingTide.sealsTheRun(player);
    }

    /** Both sides. Does this style know the skill at all? The Trickster tears nothing out of the ground. */
    public boolean suits(FightingStyle style) {
        return this != RUBBLE || style != FightingStyle.FOLDING;
    }

    /** The same without asking whether he is a Sorcerer yet, for {@code dev/testui/TestSwitch} too. */
    public boolean isOnFor(Player player) {
        return (this.on.get() && this.chosen.test(SorceryPlayers.skillTree(player))) != SkillTrials.isTurned(player, this);
    }

    /** For {@code dev/testui/TestSwitch}: takes the skill from this tester, or lets him try it, and back. */
    public void turn(ServerPlayer player) {
        SkillTrials.turn(player, this);
    }

    /** For {@code dev/testui/TestSwitch}: whether he has it the other way round from the server now. */
    public boolean isTurned(ServerPlayer player) {
        return SkillTrials.isTurned(player, this);
    }

    /** Its price in cursed energy, with this bar and in this balance profile. */
    public float price() {
        return CeModel.priceOf(this.cost.get(), SorceryConfig.ceTuning());
    }

    /** Both sides, on a client for its own player: what it costs him now. The {@link RiskVow} makes it cheaper close to death, {@link Overtime} dearer among many. */
    public float priceFor(Player player) {
        return Overtime.priceFor(player, RiskVow.priceFor(player, this, this.price()));
    }

    /** Server. Does his bar hold the price? Asks only. */
    public boolean canPay(ServerPlayer player) {
        return this.canPay(player, 1.0F);
    }

    /** The same for a skill whose price is for one of something, such as a point of damage: does the bar hold it so many times? */
    public boolean canPay(ServerPlayer player, float times) {
        return SorceryPlayers.isSorcerer(player) && CeModel.canPay(AshAndBlood.couldPay(player, this, SorceryPlayers.get(player).getCursedEnergy()), this.priceFor(player) * times);
    }

    /** Both sides, for the player's own client too: does the bar hold the price, as far as this side knows it? */
    public boolean seemsPayable(Player player) {
        return this.seemsPayable(player, 1.0F);
    }

    /** The same for a part of the price or for more than one. */
    public boolean seemsPayable(Player player, float times) {
        return CeModel.canPay(AshAndBlood.couldPay(player, this, SorceryPlayers.view(player).cursedEnergy()), this.priceFor(player) * times);
    }

    /**
     * Server. A skill that comes in place of a plain move while the skill key is on ({@link SkillKey}): does it come now?
     * Takes the price if it does.
     */
    public boolean takesWithTheKey(ServerPlayer player) {
        return EnergyRules.comes(has(player), SkillKey.isOn(player), canPay(player)) && pay(player);
    }

    /** Server. Takes the price, or nothing when he has too little. */
    public boolean pay(ServerPlayer player) {
        return this.pay(player, 1.0F);
    }

    /** Server. Takes the price so many times over ({@link #canPay(ServerPlayer, float)}), or nothing. */
    public boolean pay(ServerPlayer player, float times) {
        float price = this.priceFor(player) * times;
        // The bar first: with the vow of Ash and Blood his health pays only what is missing.
        return CursedEnergy.spend(player, price, this.shownName) || AshAndBlood.pays(player, this, price, this.shownName);
    }
}
