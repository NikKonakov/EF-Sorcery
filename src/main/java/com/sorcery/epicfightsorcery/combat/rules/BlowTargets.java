package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargetRules.Who;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Whom may a blow or a skill meet? The one place that says it: every special, energy skill, wave and aim of the mod asks here, and adds only
 * what is its own, such as how far it reaches or whether he is seen. No rule of the mod asks for {@code Enemy} or {@code canHarmPlayer} to find its target by itself.
 * <ul>
 * <li>{@link #isEnemy}: what spreads by itself to those beside the target, a wave, a splash, a scratch.
 * <li>{@link #isMeant}: what looks for somebody, goes after him or strikes all round: an enemy, or another player the game lets him fight.
 * <li>{@link #mayHurt}: what takes whoever stands first in its way, villagers and cattle too, as a punch does.
 * <li>{@link #isWorthAChase}: whom a leap goes after, asked on the player's own screen too.
 * </ul>
 * The first three are never an animal of his own, a mob of his team, or a player he may not hurt.
 */
public final class BlowTargets {
    private BlowTargets() {}

    /**
     * Server. A hostile mob, or any mob that goes for the player. Villagers, pets and grazing animals are none, and neither are endermen and piglins who are not
     * angry at him.
     */
    public static boolean isEnemy(Player player, LivingEntity other) {
        return BlowTargetRules.isEnemy(who(player, other));
    }

    /** Server. An enemy, or another player whom the game lets him fight: not in creative, not a team mate where the team spares its own, and only where players may fight at all. */
    public static boolean isMeant(Player player, LivingEntity other) {
        Who who = who(player, other);
        return BlowTargetRules.isEnemy(who) || BlowTargetRules.isRival(who);
    }

    /**
     * Anybody but himself, his own animals and friends, and players he may not hurt. Both sides; a client does not know whether the server lets
     * players fight, and takes it that they may.
     */
    public static boolean mayHurt(Player player, LivingEntity other) {
        return BlowTargetRules.mayHurt(who(player, other));
    }

    /**
     * Is this somebody to leap after? A monster, a player, or whoever the player aims at. It is wider than {@link #isMeant} because it runs on
     * the player's own client, which does not know whom a mob is angry at, and both sides have to go the same way.
     */
    public static boolean isWorthAChase(LivingEntityPatch<?> patch, LivingEntity other) {
        return other instanceof Enemy || other instanceof Player || other == patch.getTarget();
    }

    private static Who who(Player player, LivingEntity other) {
        // Whether a player of his own team may be hurt is the game's to say, below: a team may allow it.
        boolean isHisOwn = other == player || !(other instanceof Player) && other.isAlliedTo(player) || other.isPassengerOfSameVehicle(player)
            || other instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID());
        boolean mayBeFought = other instanceof Player rival && !rival.isSpectator() && !rival.getAbilities().invulnerable && player.canHarmPlayer(rival);
        return new Who(isHisOwn, other instanceof Player, mayBeFought, other instanceof Enemy, other instanceof NeutralMob,
            other instanceof Mob mob && mob.getTarget() == player);
    }
}
