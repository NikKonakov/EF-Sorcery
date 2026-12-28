package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The dash or a dodge of a bare-hand fighting style. Epic Fight's dodge clip, with these differences:
 * <ul>
 *   <li>Blows miss him only for the first part of it, as long as {@link DefenseNumbers} says. Epic Fight's own
 *       protects from the first picture to the last. The second one of a pair begins a moment without protection.</li>
 *   <li>He does not slide over an edge.</li>
 *   <li>A speed effect does not make it longer: it ends where the drawing puts the feet.</li>
 *   <li>It can be the quick one of the style ({@link #playsFaster}), for cursed energy.</li>
 * </ul>
 */
public final class DefenseStep extends DodgeAnimation {

    /** Seconds in which he blends into the clip, before its first picture. */
    static final float BLEND = 0.05F;
    /** The room a standing player takes up, a little narrower: Epic Fight's own numbers for its Step. */
    private static final float WIDTH = 0.6F;
    private static final float HEIGHT = 1.65F;

    /** What a client does when anybody's step begins. Set by the client-only code; on a dedicated server nobody sets it. */
    private static volatile Consumer<LivingEntityPatch<?>> clientSide = patch -> {};

    private final FightingStyle style;
    private final DefenseMove move;
    private final float free;
    /** How many times as fast as it is drawn it plays. */
    private Supplier<Float> pace = () -> 1.0F;
    private boolean quick;

    /** In the quick step aside nobody sees him from the push of his legs until just before he lands: seconds of the clip. */
    private static final float GONE_FROM = 0.08F;
    private static final float GONE_UNTIL = 0.27F;

    /** @param free seconds in the clip from which he can punch, block, walk and dodge again; the way is done by then */
    public DefenseStep(AnimationAccessor<? extends DefenseStep> accessor, FightingStyle style, DefenseMove move, float free) {
        super(BLEND, free, accessor, WIDTH, HEIGHT, Armatures.BIPED);
        this.style = style;
        this.move = move;
        this.free = free;
        this.addProperty(ActionAnimationProperty.AFFECT_SPEED, false);
        this.addProperty(ActionAnimationProperty.COORD_GET, SpecialPaths.stopsAtEdges(0.0F, 2.5));
        // Its sound is the mod's own, played when the clip begins (combat/guard/DashSound).
    }

    /** Called once by the client-only code. At that moment he still stands as he stood before the step. */
    public static void onClient(Consumer<LivingEntityPatch<?>> handler) {
        clientSide = handler;
    }

    /**
     * Makes this step the quick one ({@code energy/skills/QuickLegs}). Asked while it plays. A dodge is quick until he is free; how he gathers himself after it
     * takes as long as in the plain one, so that the drawing does not end before its protection.
     */
    public DefenseStep playsFaster(Supplier<Float> times) {
        this.pace = times;
        this.quick = true;
        this.addProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER, (playing, patch, speed, before, now) -> this.isQuickAt(now) ? speed * times.get() : speed);
        return this;
    }

    public boolean isQuick() {
        return this.quick;
    }

    /** Is he in a quick dodge aside, and in that part of it in which he is not drawn ({@code client/VanishView})? He goes the way as in any dodge. */
    public static boolean isOutOfSight(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing != null && playing.getAnimation().get() instanceof DefenseStep step && step.quick && step.move.side() != 0
            && playing.getElapsedTime() >= GONE_FROM && playing.getElapsedTime() < GONE_UNTIL;
    }

    /** How many seconds of the clip go by in one second, until he is free. */
    public float pace() {
        return this.pace.get();
    }

    private boolean isQuickAt(float time) {
        return !this.move.isDodge() || time < this.free;
    }

    /** How long this step has played when it is at this moment of the clip. */
    float secondsUntil(float time) {
        return this.isQuickAt(time) ? time / this.pace() : this.free / this.pace() + time - this.free;
    }

    public FightingStyle style() {
        return this.style;
    }

    public DefenseMove move() {
        return this.move;
    }

    /** Seconds in the clip from which he can do something else. */
    public float free() {
        return this.free;
    }

    /**
     * He is free, and still gathers himself: do his legs wait at this moment of the clip although a movement key is held? Only in a dodge of
     * the plain style, and in a quick dodge as long as it protects him. A walk would cut the drawing off as soon as he is free, and he would stand
     * upright at once.
     */
    public boolean holdsTheLegsAt(float time) {
        if (!this.move.isDodge() || time < this.free) {
            return false;
        }
        return this.quick && time < this.protectedUntil() || this.style == FightingStyle.DIVERGENT && time < SorceryConfig.STYLE.divergentDodgeWalksFrom.get();
    }

    /** Do blows still miss him at this moment of the clip? Asked on both sides. */
    public boolean protectsAt(LivingEntityPatch<?> patch, float time) {
        return time < this.protectedUntil() && time >= StyleDefense.protectedFrom(patch);
    }

    /** In seconds of the clip. A quick dodge protects for as long as the plain one, so more of its clip; the quick dash, which goes farther, only for as much of the clip. */
    private float protectedUntil() {
        float seconds = SorceryConfig.STYLE.defense(this.style).protectedSeconds(this.move);
        if (!this.move.isDodge()) {
            return seconds;
        }
        return this.isQuickAt(seconds * this.pace()) ? seconds * this.pace() : this.free + seconds - this.free / this.pace();
    }

    @Override
    public void begin(LivingEntityPatch<?> patch) {
        if (patch.isLogicalClient()) {
            clientSide.accept(patch);
        }
        super.begin(patch);
        if (patch.getOriginal() instanceof Player player) {
            StyleDefense.sideBegins(player, this);
        }
        if (patch instanceof ServerPlayerPatch player) {
            StyleDefense.stepBegins(player, this);
        }
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        // Epic Fight makes this map anew for every question.
        ParameterizedHashMap<StateFactor<?>> states = super.getStatesMap(patch, time);
        if (!protectsAt(patch, time)) {
            states.remove(EntityState.ATTACK_RESULT);
            states.remove(EntityState.PROJECTILE_IMPACT_RESULT);
        }
        return states;
    }

    @Override
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        boolean protection = factor == EntityState.ATTACK_RESULT || factor == EntityState.PROJECTILE_IMPACT_RESULT;
        return protection && !protectsAt(patch, time) ? factor.defaultValue() : super.getState(factor, patch, time);
    }
}
