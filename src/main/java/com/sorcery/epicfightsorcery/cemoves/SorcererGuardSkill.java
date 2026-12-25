package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPRemoveSkillAndLearn;
import yesman.epicfight.registry.EpicFightRegistries;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * A Sorcerer always blocks with CE Guard ({@link CeGuardSkill}) and cannot swap it for another
 * guard skill (the author's request of Dec 23). A Human keeps Epic Fight's own choice.
 * <p>
 * Two parts:
 * <ol>
 *   <li><b>Putting the slot right.</b> Once a second every player's guard slot is compared with
 *       {@link GuardSlotRules#next}. That covers every way in without a hook for each: becoming a
 *       Sorcerer (book, awakening, command), logging in, respawning when the world's rules take
 *       skills away, and an old save in which a Sorcerer still has Epic Fight's Guard or
 *       Parrying. The skill that was there is remembered in {@link SorceryData} and comes back
 *       when the player is Human again.</li>
 *   <li><b>Keeping it.</b> Every change of a slot in Epic Fight ends in one method,
 *       {@code SkillContainer.setSkill}: the skill screen, a skill book, {@code /epicfight skill
 *       add}, {@code remove} and {@code clear}. {@code mixin/SkillContainerMixin} asks
 *       {@link #refuses} there. After a refusal the player's client is told again what the slot
 *       holds, because Epic Fight's screen and commands change the client's copy first.</li>
 * </ol>
 * The screens are closed for a Sorcerer too, so that nobody has to run into a refusal:
 * {@code mixin/client/SkillSlotButtonMixin} and {@code client/GuardSkillLock}.
 */
public final class SorcererGuardSkill {
    private SorcererGuardSkill() {}

    /** Shown when a change is refused, and as the reason on the closed slot of the skill screen. */
    public static final String LOCKED_KEY = "message.epicfight_sorcery.guard_locked";

    /** Once a second is quick enough to feel instant and costs one comparison per player. */
    private static final int CHECK_EVERY_TICKS = 20;

    /** True only while this class itself changes a slot. Read and written on the server thread alone. */
    private static boolean ownChange;

    /** Players whose client has to hear again what the slot holds. By id, so nothing outlives a player object. */
    private static final Set<UUID> TELL_AGAIN = new HashSet<>();

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(SorcererGuardSkill::onPlayerTick);
        BlockSound.init();
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!TELL_AGAIN.isEmpty() && TELL_AGAIN.remove(player.getUUID())) {
            tellClients(player);
        }
        if (player.tickCount % CHECK_EVERY_TICKS == 0) {
            settle(player);
        }
    }

    // =====================================================================
    // Putting the slot right
    // =====================================================================

    /**
     * Puts the player's guard slot right if it is not. Returns true when it changed something.
     * Public for the GameTests, whose stand-in players have no ticks of their own.
     */
    public static boolean settle(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        SkillContainer slot = patch == null ? null : patch.getPlayerSkills().getSkillContainerFor(SkillSlots.GUARD);
        if (slot == null) {
            return false;
        }
        SorceryData data = SorceryPlayers.get(player);
        Skill held = slot.getSkill();
        GuardSlotRules.Step step = GuardSlotRules.next(data.isSorcerer(), held == null, isCeGuard(held));
        // Epic Fight loses track of a held guard whose skill is taken out of the slot. Wait until it is down.
        if (step == GuardSlotRules.Step.NOTHING || patch.isHoldingAny()) {
            return false;
        }
        ownChange = true;
        try {
            switch (step) {
                case REMEMBER_AND_GIVE -> {
                    data.setGuardBeforeCeGuard(Optional.of(held.getRegistryName()));
                    give(player, slot);
                }
                case GIVE -> give(player, slot);
                case GIVE_BACK -> giveBack(player, patch, slot, data);
                default -> { }
            }
        } finally {
            ownChange = false;
        }
        return true;
    }

    /**
     * CE Guard goes in. It is not put on the server's list of learned skills: that list is what
     * Epic Fight's screen offers, and a Human must not find it there. The player's client adds
     * it to its own list when it is told; {@link #giveBack} takes it off again.
     */
    private static void give(ServerPlayer player, SkillContainer slot) {
        slot.setSkill(SorcerySkills.CE_GUARD.get());
        tellClients(player);
        FightLog.note(player, "CE Guard was put into the guard slot: a Sorcerer always has it.");
    }

    /** CE Guard goes out, and the skill from before comes back if the player still knows it. */
    private static void giveBack(ServerPlayer player, ServerPlayerPatch patch, SkillContainer slot, SorceryData data) {
        Skill ceGuard = SorcerySkills.CE_GUARD.get();
        // Epic Fight lists every skill it finds in a slot of a save as learned, on both sides.
        patch.getPlayerSkills().removeLearnedSkill(ceGuard);
        EpicFightNetworkManager.sendToPlayer(new SPRemoveSkillAndLearn(ceGuard, SkillSlots.GUARD), player);

        Skill before = data.getGuardBeforeCeGuard().map(SorcererGuardSkill::skillById).orElse(null);
        // A skill that was lost meanwhile (a death in a world that takes skills, a command) stays lost.
        boolean back = before != null && patch.getPlayerSkills().hasLearned(before);
        slot.setSkill(back ? before : null);
        data.setGuardBeforeCeGuard(Optional.empty());
        tellClients(player);
        FightLog.note(player, back
            ? "CE Guard was taken out of the guard slot, " + before.getRegistryName() + " is back."
            : "CE Guard was taken out of the guard slot. It is empty, as it was before.");
    }

    /** Null for a skill of a mod that is gone, and for a skill that is no guard. */
    @Nullable
    private static Skill skillById(ResourceLocation id) {
        Skill skill = EpicFightRegistries.SKILL.getOptional(id).orElse(null);
        return skill != null && skill.getCategory() == SkillSlots.GUARD.category() && !isCeGuard(skill) ? skill : null;
    }

    /** Tells the player's client, and every client that sees the player, what the guard slot holds. */
    private static void tellClients(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null) {
            return;
        }
        SkillContainer slot = patch.getPlayerSkills().getSkillContainerFor(SkillSlots.GUARD);
        EpicFightNetworkManager.sendToPlayer(slot.createSyncPacketToLocalPlayer(), player);
        EpicFightNetworkManager.sendToAllPlayerTrackingThisEntity(slot.createSyncPacketToRemotePlayer(), player);
    }

    // =====================================================================
    // Keeping it
    // =====================================================================

    /**
     * Asked by {@code mixin/SkillContainerMixin} before any slot of any player changes. Only the
     * server refuses: a client's copy follows what the server says.
     */
    public static boolean refuses(SkillContainer slot, @Nullable Skill next) {
        if (!(slot.getExecutor() instanceof ServerPlayerPatch patch)
                || !GuardSlotRules.refuses(slot.getSlot() == SkillSlots.GUARD, slot.getSkill() == null,
                    isCeGuard(slot.getSkill()), isCeGuard(next), ownChange)) {
            return false;
        }
        ServerPlayer player = patch.getOriginal();
        TELL_AGAIN.add(player.getUUID());
        if (isCeGuard(slot.getSkill())) {
            player.displayClientMessage(Component.translatable(LOCKED_KEY), true);
        }
        return true;
    }

    public static boolean isCeGuard(@Nullable Skill skill) {
        return skill instanceof CeGuardSkill;
    }

    /**
     * Puts one of Epic Fight's own skills into a slot of a player and tells the clients. The
     * steps are the ones of Epic Fight's {@code /epicfight skill add} command
     * ({@code server/commands/PlayerSkillCommand.java}): set the skill, mark it as learned, and
     * tell the player's client and the clients that see the player. Used by {@link SorcererDodgeSkill}.
     *
     * @return false when Epic Fight refused the skill for this slot
     */
    static boolean putIntoSlot(ServerPlayer player, ServerPlayerPatch patch, SkillContainer slot, Skill skill) {
        if (!slot.setSkill(skill)) {
            return false;
        }
        if (skill.getCategory().learnable()) {
            patch.getPlayerSkills().addLearnedSkill(skill);
        }
        EpicFightNetworkManager.sendToPlayer(slot.createSyncPacketToLocalPlayer(), player);
        EpicFightNetworkManager.sendToAllPlayerTrackingThisEntity(slot.createSyncPacketToRemotePlayer(), player);
        return true;
    }
}
