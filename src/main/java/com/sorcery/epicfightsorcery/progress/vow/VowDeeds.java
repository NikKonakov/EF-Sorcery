package com.sorcery.epicfightsorcery.progress.vow;

import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryItems;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The second way to a scroll, for whoever finds the chests of a structure empty: the guardian of the place gives it to the Sorcerer who kills it and does not
 * know its vow yet. The first way is the loot of the structure, {@code data/epicfight_sorcery/loot_modifiers/scroll_of_*.json}.
 */
public final class VowDeeds {
    private VowDeeds() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(VowDeeds::onDeath);
    }

    /** Whose death gives the scroll of a vow. */
    public static EntityType<?> guardianOf(AncientVow vow) {
        return switch (vow) {
            case STILL_CORE -> EntityType.BREEZE;
            case ASH_AND_BLOOD -> EntityType.PIGLIN_BRUTE;
            case WEIGHTLESSNESS -> EntityType.SHULKER;
            case BLIND_SIGHT -> EntityType.WARDEN;
            case OVERTIME -> EntityType.EVOKER;
            case CRUSHING_TIDE -> EntityType.ELDER_GUARDIAN;
        };
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getSource().getEntity() instanceof ServerPlayer player) {
            gives(player, event.getEntity());
        }
    }

    /**
     * Server. Drops the scroll where the guardian fell, if this death earns one. Public for the GameTests.
     *
     * @return the vow whose scroll it was
     */
    public static Optional<AncientVow> gives(ServerPlayer player, LivingEntity dead) {
        if (!SorceryConfig.VOWS.deedsOn.get() || !SorceryPlayers.isSorcerer(player)) {
            return Optional.empty();
        }
        for (AncientVow vow : AncientVow.values()) {
            // A guardian from a spawner that a farm kills is worth as little here as for every other deed.
            if (dead.getType() == guardianOf(vow) && SorceryConfig.VOWS.isOn(vow) && !AncientVows.of(player).found().contains(vow) && !holdsTheScroll(player, vow)
                    && CombatTracker.canFight(player) && CombatTracker.canBeOpponent(player, dead)) {
                dead.spawnAtLocation(new ItemStack(SorceryItems.VOW_SCROLLS.get(vow).get()));
                return Optional.of(vow);
            }
        }
        return Optional.empty();
    }

    /** He has it with him and has not read it: a second one is of no use. */
    private static boolean holdsTheScroll(ServerPlayer player, AncientVow vow) {
        return player.getInventory().contains(stack -> stack.is(SorceryItems.VOW_SCROLLS.get(vow).get()));
    }
}
