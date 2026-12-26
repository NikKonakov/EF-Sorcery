package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.registry.HiddenCreativeTab;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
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
 * the enemy, aside, back or no key gets him out of a blow ({@link DefenseMove}). With a weapon in hand it is Epic
 * Fight's Step, unchanged. {@code cemoves/SorcererSlots} puts it into every Sorcerer's dodge slot.
 * <p>
 * It is Epic Fight's own dodge skill, which picks a clip from a list by the number the client sends ("direction") and
 * turns the body into the way he goes ("yRot"). Both are kept: the number then points at the clip of the style, and
 * for a dodge to the side the body goes on looking ahead, because the side step is drawn into the clip.
 */
public final class StyleDodgeSkill extends DodgeSkill {

    /** Degrees from where the player looks to where he goes. Written by his own client, see {@link #tellTheWay}. */
    private static final String WAY = "epicfight_sorcery:way";
    /** The place in Epic Fight's list of clips that holds the clip of the style, after its two steps. */
    private static final int OF_THE_STYLE = 2;

    public StyleDodgeSkill(DodgeSkill.Builder<?> builder) {
        super(builder);
    }

    /** The bare-hand style whose moves the key gives now; empty with a weapon in hand and for a Human. */
    public static Optional<FightingStyle> styleOf(PlayerPatch<?> patch) {
        return SpecialMoves.styleInHand(patch);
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
        arguments.putFloat(WAY, Mth.wrapDegrees(arguments.getFloat("yRot") - looksAt));
    }

    /** Which move this request asks for. A request without the way, as in the GameTests, goes straight. */
    public static DefenseMove moveOf(CompoundTag arguments) {
        return DefenseMove.of(arguments.getInt("direction") == 1, arguments.getFloat(WAY));
    }

    /** Both sides: every move has its own price. The server also refuses a dodge too soon after the last one. */
    @Override
    public boolean resourcePredicate(PlayerPatch<?> patch, SkillCastEvent event) {
        Optional<FightingStyle> style = styleOf(patch);
        if (style.isEmpty() || event.getArguments() == null) {
            return super.resourcePredicate(patch, event);
        }
        if (patch instanceof ServerPlayerPatch player && moveOf(event.getArguments()).isDodge() && !StyleDefense.mayDodge(player, style.get())) {
            return false;
        }
        return patch.consumeForSkill(this, this.resource, priceOf(patch, style.get(), moveOf(event.getArguments())), false, event.getArguments());
    }

    /** As Epic Fight does it for its own price: heavy armor makes a dodge dearer. */
    private static float priceOf(PlayerPatch<?> patch, FightingStyle style, DefenseMove move) {
        return patch.getModifiedStaminaConsume(SorceryConfig.defense(style).stamina(move));
    }

    /**
     * Both sides: the stamina one dodge costs now, with a weapon in hand that of Epic Fight's Step. The stamina bar
     * marks it. 0 for a player without this skill.
     */
    public static float dodgePrice(PlayerPatch<?> patch) {
        if (!(patch.getSkill(SkillSlots.DODGE).getSkill() instanceof StyleDodgeSkill skill)) {
            return 0.0F;
        }
        return styleOf(patch).map(style -> priceOf(patch, style, DefenseMove.BACK)).orElseGet(() -> skill.getDefaultConsumptionAmount(patch));
    }

    /**
     * Both sides: the style makes him wait before the next dodge. The player's own client hears of his dodge a moment
     * later than the server and so waits that much longer; it never shows a dodge as free that the server refuses.
     */
    public static boolean isResting(PlayerPatch<?> patch) {
        return styleOf(patch).filter(style -> !StyleDefense.mayDodge(patch, style)).isPresent();
    }

    /** The player's own client, when a press leaves for the server: the answer will not say what was asked for. */
    @Override
    public CustomPacketPayload getExecutionPacket(SkillContainer container, @Nullable CompoundTag arguments) {
        PlayerPatch<?> patch = container.getExecutor();
        StyleDefense.stateOf(patch.getOriginal())
            .asks(arguments != null && styleOf(patch).isPresent() && moveOf(arguments).isDodge());
        return super.getExecutionPacket(container, arguments);
    }

    /** The player's own client, when the server has let him: from now on it knows of his rest too. */
    @Override
    public void executeOnClient(SkillContainer container, CompoundTag arguments) {
        super.executeOnClient(container, arguments);
        Player player = container.getExecutor().getOriginal();
        StyleDefense.stateOf(player).granted(player.level().getGameTime());
    }

    @Override
    public void executeOnServer(SkillContainer container, CompoundTag arguments) {
        ServerPlayerPatch patch = container.getServerExecutor();
        styleOf(patch).ifPresent(style -> {
            DefenseMove move = moveOf(arguments);
            this.animations[OF_THE_STYLE] = StyleDefense.clipOf(patch, style, move, arguments.getFloat("yRot"));
            if (move.isDodge()) {
                StyleDefense.dodgeBegins(patch);
            }
            if (move == DefenseMove.LEFT || move == DefenseMove.RIGHT) {
                arguments.putFloat("yRot", Mth.wrapDegrees(arguments.getFloat("yRot") - arguments.getFloat(WAY)));
            }
            arguments.putInt("direction", OF_THE_STYLE);
        });
        super.executeOnServer(container, arguments);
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
