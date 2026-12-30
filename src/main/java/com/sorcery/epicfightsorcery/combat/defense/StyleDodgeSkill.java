package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.combat.rules.Stamina;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.energy.skills.StartedSkills;
import com.sorcery.epicfightsorcery.registry.HiddenCreativeTab;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.item.CreativeModeTab;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.dodge.DodgeSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The dodge key of a Sorcerer. With bare hands it is the dash and the dodges of the fighting style: forward goes to
 * the enemy, aside, back or no key gets him out of a blow, forward and aside does so past the enemy ({@link DefenseMove}). With a weapon in hand it is Epic
 * Fight's Step, unchanged. {@code combat/guard/SorcererSlots} puts it into every Sorcerer's dodge slot.
 * <p>
 * It is Epic Fight's own dodge skill, which picks a clip from a list by the number the client sends ("direction") and
 * turns the body into the way he goes ("yRot"). Both are kept: the number then points at the clip of the style, and
 * for a dodge to the side or on the slant the body goes on looking ahead, because the side step is drawn into the clip.
 */
public final class StyleDodgeSkill extends DodgeSkill {

    /** Degrees from where the player looks to where he goes. Written by his own client, see {@link #tellTheWay}. */
    private static final String WAY = "epicfight_sorcery:way";
    /** Whether he held a movement key. Without one there is no second dodge. */
    private static final String KEY_HELD = "epicfight_sorcery:key_held";
    /** Whether the skill key was on as he pressed, see {@link #tellTheSkillKey}. */
    private static final String SKILL_KEY = "epicfight_sorcery:skill_key";
    /** Set by the server itself for a dodge that is already paid for ({@link #arguments}): no skill of cursed energy is asked again. */
    private static final String PAID = "epicfight_sorcery:paid";
    /** The place in Epic Fight's list of clips that holds the clip of the style, after its two steps. */
    private static final int OF_THE_STYLE = 2;

    public StyleDodgeSkill(DodgeSkill.Builder<?> builder) {
        super(builder);
    }

    /** The bare-hand style whose moves the key gives now; empty with a weapon in hand and for a Human. */
    public static Optional<FightingStyle> styleOf(PlayerPatch<?> patch) {
        return SpecialPress.styleInHand(patch);
    }

    /**
     * The player's own client, once Epic Fight has read the keys: completes what it sends to the server.
     *
     * @param anyMovementKey with none held he goes back, away from the enemy
     * @param looksAt        the yaw the player looks at
     */
    public static void tellTheWay(CompoundTag arguments, boolean anyMovementKey, float looksAt) {
        if (!anyMovementKey) {
            arguments.putInt("direction", 1);
        }
        arguments.putBoolean(KEY_HELD, anyMovementKey);
        arguments.putFloat(WAY, Mth.wrapDegrees(arguments.getFloat("yRot") - looksAt));
    }

    /** The player's own client: a press that came too early is tried again, and the key may have come up since. */
    public static void tellTheSkillKey(CompoundTag arguments, boolean wasOn) {
        arguments.putBoolean(SKILL_KEY, wasOn);
    }

    /** The way {@link #tellTheWay} wrote; 0 = straight, also for a request without one. */
    public static float wayOf(CompoundTag arguments) {
        return arguments.getFloat(WAY);
    }

    /** A request as the player's own client would send it, for a single dodge: {@code energy/skills/BreakFree} dodges out of a stun with it. */
    public static CompoundTag arguments(boolean backward, float yaw, float way) {
        CompoundTag arguments = new CompoundTag();
        arguments.putInt("direction", backward ? 1 : 0);
        arguments.putFloat("yRot", yaw);
        arguments.putFloat(WAY, way);
        arguments.putBoolean(PAID, true);
        return arguments;
    }

    /** Which move this request asks for. A request without the way, as in the GameTests, goes straight. */
    public static DefenseMove moveOf(CompoundTag arguments) {
        return DefenseMove.of(arguments.getInt("direction") == 1, arguments.getFloat(WAY));
    }

    /** Both sides: would this request be the second of a pair now? */
    private static boolean isSecond(PlayerPatch<?> patch, FightingStyle style, CompoundTag arguments) {
        return arguments.getBoolean(KEY_HELD) && StyleDefense.maySecond(patch, style);
    }

    /** Server. A move too soon after the last one is refused, in creative mode too, where Epic Fight does not ask {@link #resourcePredicate}. */
    static void refusesWhoRests(SkillCastEvent event) {
        if (event.getPlayerPatch() instanceof ServerPlayerPatch patch && event.getArguments() != null
                && event.getSkillContainer().getSkill() instanceof StyleDodgeSkill) {
            styleOf(patch).filter(style -> !isSecond(patch, style, event.getArguments()) && !StyleDefense.hasRested(patch, style, moveOf(event.getArguments())))
                .ifPresent(style -> event.cancel());
        }
    }

    /** Both sides: every move has its own price. */
    @Override
    public boolean resourcePredicate(PlayerPatch<?> patch, SkillCastEvent event) {
        Optional<FightingStyle> style = styleOf(patch);
        if (style.isEmpty() || event.getArguments() == null) {
            return super.resourcePredicate(patch, event);
        }
        DefenseMove move = moveOf(event.getArguments());
        boolean second = isSecond(patch, style.get(), event.getArguments());
        float before = patch.getStamina();
        boolean canPay = patch.consumeForSkill(this, this.resource, priceOf(patch, style.get(), move, second), false, event.getArguments());
        if (patch instanceof ServerPlayerPatch server) {
            // Measured, not the price: some of Epic Fight's skills let him pay with something else.
            PerfectDodges.pays(server.getOriginal(), before - patch.getStamina());
        }
        return canPay;
    }

    /** As Epic Fight does it for its own price: heavy armor makes a dodge dearer. The second of a pair costs more. */
    private static float priceOf(PlayerPatch<?> patch, FightingStyle style, DefenseMove move, boolean second) {
        float times = second ? SorceryConfig.STYLE.foldingSecondStamina.get().floatValue() : 1.0F;
        return patch.getModifiedStaminaConsume(SorceryConfig.STYLE.defense(style).stamina(move) * times);
    }

    /**
     * Both sides: the stamina one dodge costs now, with a weapon in hand that of Epic Fight's Step. The stamina bar
     * marks it. 0 for a player without this skill.
     */
    public static float dodgePrice(PlayerPatch<?> patch) {
        if (!(patch.getSkill(SkillSlots.DODGE).getSkill() instanceof StyleDodgeSkill skill)) {
            return 0.0F;
        }
        return Stamina.priceFactor(patch.getOriginal())
            * styleOf(patch).map(style -> priceOf(patch, style, DefenseMove.BACK, StyleDefense.maySecond(patch, style))).orElseGet(() -> skill.getDefaultConsumptionAmount(patch));
    }

    /**
     * Both sides: the style makes him wait before the next dodge. The player's own client hears of his dodge a moment
     * later than the server and so waits that much longer; it never shows a dodge as free that the server refuses.
     * Asked for the dodge aside: for one back Step-in may have to wait longer ({@link SideDodges}).
     */
    public static boolean isResting(PlayerPatch<?> patch) {
        return styleOf(patch).filter(style -> !StyleDefense.maySecond(patch, style) && !StyleDefense.hasRested(patch, style, DefenseMove.LEFT)).isPresent();
    }

    /** The player's own client, when a press leaves for the server: the answer will not say what was asked for. */
    @Override
    public CustomPacketPayload getExecutionPacket(SkillContainer container, @Nullable CompoundTag arguments) {
        PlayerPatch<?> patch = container.getExecutor();
        StyleDefense.stateOf(patch.getOriginal()).asks(arguments == null ? null
            : styleOf(patch).map(style -> new DefenseState.Asked(moveOf(arguments), isSecond(patch, style, arguments))).orElse(null));
        return super.getExecutionPacket(container, arguments);
    }

    /** The player's own client, when the server has let him: from now on it knows of his rest too. */
    @Override
    public void executeOnClient(SkillContainer container, CompoundTag arguments) {
        super.executeOnClient(container, arguments);
        PlayerPatch<?> patch = container.getExecutor();
        StyleDefense.stateOf(patch.getOriginal()).granted()
            .ifPresent(asked -> styleOf(patch).ifPresent(style -> StyleDefense.moveBegins(patch, style, asked.move(), asked.second())));
    }

    @Override
    public void executeOnServer(SkillContainer container, CompoundTag arguments) {
        ServerPlayerPatch patch = container.getServerExecutor();
        boolean isPaid = arguments.getBoolean(PAID);
        styleOf(patch).ifPresent(style -> {
            DefenseMove move = moveOf(arguments);
            boolean second = isSecond(patch, style, arguments);
            if (move.side() != 0) {
                arguments.putFloat("yRot", Mth.wrapDegrees(arguments.getFloat("yRot") - arguments.getFloat(WAY)));
            }
            if (arguments.getBoolean(SKILL_KEY)) {
                StartedSkills.dodgeWasPressedWithTheKey(patch.getOriginal());
            }
            // A client that set PAID itself would only lose its quick dash and what a perfect dodge gives back.
            this.animations[OF_THE_STYLE] = StyleDefense.clipOf(patch, style, move, second, arguments.getFloat("yRot"), !arguments.getBoolean(PAID));
            StyleDefense.moveBegins(patch, style, move, second);
            arguments.putInt("direction", OF_THE_STYLE);
        });
        super.executeOnServer(container, arguments);
        PerfectDodges.isPressed(patch.getOriginal(), isPaid); // The clip has begun.
    }

    /** No skill book: the skill comes with the path. */
    @Override
    public CreativeModeTab getCreativeTab() {
        return HiddenCreativeTab.get();
    }

    /** What {@code registry/SorcerySkills} builds the skill from. The third place is filled when the key is pressed. */
    public static DodgeSkill.Builder<?> createBuilder() {
        return DodgeSkill.createDodgeBuilder(StyleDodgeSkill::new)
            .setAnimations(Animations.BIPED_STEP_FORWARD, Animations.BIPED_STEP_BACKWARD, null);
    }
}
