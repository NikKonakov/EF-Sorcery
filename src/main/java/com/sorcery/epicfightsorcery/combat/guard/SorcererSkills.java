package com.sorcery.epicfightsorcery.combat.guard;

import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.HumanSkills;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPRemoveSkillAndLearn;
import yesman.epicfight.registry.EpicFightRegistries;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillCategories;
import yesman.epicfight.skill.SkillCategory;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.skill.PlayerSkills;
import yesman.epicfight.world.gamerule.EpicFightGameRules;

/**
 * Gives a Sorcerer the skills of a Sorcerer, and a Human their own back
 * (every limit is lifted and the skills equipped before return). It is the one place that
 * changes Epic Fight's skill slots because of the path. {@link SorcererSlots} lists what a
 * Sorcerer's slots hold, {@link SkillSlotRules} is the rule.
 * <p>
 * Two parts:
 * <ol>
 *   <li><b>Putting the slots right.</b> {@link #settle} compares what the slots hold with what
 *       they should hold: in the tick after the path has changed, and once a second. That covers
 *       every way in without a hook for each: the book, the awakening, a command, logging in,
 *       respawning when the world's rules take skills away, and an old save.</li>
 *   <li><b>Keeping it.</b> Every change of a slot in Epic Fight ends in one method,
 *       {@code SkillContainer.setSkill}: the skill screen, a skill book, {@code /epicfight skill
 *       add}, {@code remove} and {@code clear}. {@code mixin/SkillContainerMixin} asks
 *       {@link #refuses} there. After a refusal the player's client is told again what the slot
 *       holds, because Epic Fight's screen and commands change the client's copy first.</li>
 * </ol>
 * The screens show a locked slot as closed, so that nobody has to run into a refusal:
 * {@code mixin/client/SkillSlotButtonMixin} and {@code client/GuardSkillLock}. An open skill screen
 * follows every change made here ({@code mixin/client/SkillEditScreenMixin}).
 */
public final class SorcererSkills {
    private SorcererSkills() {}

    /** Shown when a change of a locked slot is refused, and as the reason on the closed slot of the skill screen. */
    public static String lockedKey(SkillCategory category) {
        return "message.epicfight_sorcery." + category.toString().toLowerCase(Locale.ROOT) + "_locked";
    }

    /** Shown when a Sorcerer tries to equip a forbidden skill. */
    public static final String FORBIDDEN_KEY = "message.epicfight_sorcery.skill_forbidden";

    /** Once a second is quick enough to feel instant and costs one comparison per player. */
    private static final int CHECK_EVERY_TICKS = 20;

    /** The slots that Epic Fight's rule {@code maxPassiveSkills} counts, first to last. */
    private static final List<String> PASSIVE_SLOTS = Arrays.stream(SkillSlots.values())
        .filter(slot -> slot.category() == SkillCategories.PASSIVE).map(SorcererSlots::nameOf).toList();

    /** True only while this class itself changes a slot. Read and written on the server thread alone. */
    private static boolean ownChange;

    /** The slots a player's client has to hear about again. By the player's id, so nothing outlives a player object. */
    private static final Map<UUID, Set<SkillSlot>> TELL_AGAIN = new HashMap<>();

    /** Called once from the mod constructor. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener(SorcererSkills::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SorcererSkills::onLogout);
        TestPanelSources.register(SorcererSkills::panelRows);
        // What hangs on the block and the dash: their sounds, and the shot that is waved aside.
        BlockSound.init();
        ShotAside.init();
        DashSound.init();
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Set<SkillSlot> again = TELL_AGAIN.isEmpty() ? null : TELL_AGAIN.remove(player.getUUID());
        ServerPlayerPatch patch = again == null ? null : EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch != null) {
            again.forEach(slot -> tellClients(player, patch.getSkill(slot)));
        }
        SorceryData data = SorceryPlayers.get(player);
        // Something is written down exactly while the player is a Sorcerer, so a difference means the path has changed.
        boolean pathChanged = data.isSorcerer() != data.getHumanSkills().isPresent();
        if (pathChanged || player.tickCount % CHECK_EVERY_TICKS == 0) {
            settle(player);
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TELL_AGAIN.remove(event.getEntity().getUUID());
    }

    // =====================================================================
    // Putting the slots right
    // =====================================================================

    /**
     * Puts the player's skill slots right if they are not. Returns true when it changed a slot.
     * Public for the GameTests, whose stand-in players have no ticks of their own.
     */
    public static boolean settle(ServerPlayer player) {
        SkillSlotRules rules = SorcererSlots.inUse();
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        // Epic Fight loses track of a held skill, such as a raised guard, that is taken out of its slot. Wait until it is down.
        if (patch == null || patch.isHoldingAny()) {
            return false;
        }
        SorceryData data = SorceryPlayers.get(player);
        Map<String, ResourceLocation> held = held(patch);
        return data.isSorcerer() ? settleSorcerer(player, patch, data, rules, held) : settleHuman(player, patch, data, rules, held);
    }

    private static boolean settleSorcerer(ServerPlayer player, ServerPlayerPatch patch, SorceryData data, SkillSlotRules rules,
                                          Map<String, ResourceLocation> held) {
        HumanSkills human = data.getHumanSkills().orElseGet(() -> rules.remember(held, guardOfOldSave(data)));
        Map<String, ResourceLocation> next = rules.asSorcerer(held);
        // What the mod puts in goes on the list of learned skills, as in Epic Fight's own command. What was not on it is lent.
        for (Map.Entry<String, ResourceLocation> entry : next.entrySet()) {
            Skill skill = entry.getValue().equals(held.get(entry.getKey())) ? null : skillById(entry.getValue());
            if (skill != null && !patch.getPlayerSkills().hasLearned(skill)) {
                human = human.withLent(entry.getValue());
                patch.getPlayerSkills().addLearnedSkill(skill);
            }
        }
        data.setHumanSkills(Optional.of(human));
        return change(player, patch, held, next);
    }

    private static boolean settleHuman(ServerPlayer player, ServerPlayerPatch patch, SorceryData data, SkillSlotRules rules,
                                       Map<String, ResourceLocation> held) {
        if (data.getHumanSkills().isEmpty() && !rules.holdsSorcererSkill(held)) {
            return false;
        }
        HumanSkills human = data.getHumanSkills().orElseGet(() -> rules.remember(held, guardOfOldSave(data)));
        PlayerSkills skills = patch.getPlayerSkills();
        Map<String, ResourceLocation> next = rules.asHuman(held, human, id -> {
            Skill skill = skillById(id);
            return skill != null && skills.hasLearned(skill);
        });
        next = SkillSlotRules.atMost(EpicFightGameRules.MAX_PASSIVE_SKILLS.getRuleValue(player.level()), PASSIVE_SLOTS, next, human);
        for (ResourceLocation id : rules.forgottenByAHuman(human)) {
            Skill skill = skillById(id);
            if (skill == null) {
                continue;
            }
            skills.removeLearnedSkill(skill);
            // The packet names a slot too: the client empties it if it holds the skill. The slot itself is told below.
            skills.getSkillContainersFor(skill.getCategory()).stream().findFirst().ifPresent(slot ->
                EpicFightNetworkManager.sendToPlayer(new SPRemoveSkillAndLearn(skill, slot.getSlot()), player));
        }
        data.setHumanSkills(Optional.empty());
        // The weapon in the hand has its own skill again, which it did not have for a Sorcerer.
        SpecialSlot.giveWeaponSkillBack(patch);
        return change(player, patch, held, next);
    }

    /** Brings the slots from {@code held} to {@code next} and tells the clients about each one that changed. */
    private static boolean change(ServerPlayer player, ServerPlayerPatch patch, Map<String, ResourceLocation> held, Map<String, ResourceLocation> next) {
        List<SkillContainer> changed = playersOwnSlots(patch).stream()
            .filter(slot -> !Objects.equals(held.get(nameOf(slot)), next.get(nameOf(slot)))).toList();
        if (changed.isEmpty()) {
            return false;
        }
        ownChange = true;
        try {
            // First all out, then all in: a skill that moves from one slot to another must not be in two at once.
            // The clients hear of both steps. Of the last one alone, they would empty the skill's old slot after filling the new one and lose it.
            changed.forEach(slot -> slot.setSkill(null));
            changed.forEach(slot -> tellClients(player, slot));
            changed.forEach(slot -> slot.setSkill(skillById(next.get(nameOf(slot)))));
        } finally {
            ownChange = false;
        }
        changed.forEach(slot -> tellClients(player, slot));
        FightLog.note(player, "Epic Fight's skill slots were changed by the path. They held " + describe(held) + ", now " + describe(next) + ".");
        return true;
    }

    /** What a save from before all slots were written down remembers: the guard skill alone. */
    private static Map<String, ResourceLocation> guardOfOldSave(SorceryData data) {
        return data.getGuardBeforeCeGuard().map(skill -> Map.of(SorcererSlots.nameOf(SkillSlots.GUARD), skill)).orElse(Map.of());
    }

    /** The slots a player fills on Epic Fight's skill screen, which are also the ones Epic Fight saves. */
    private static List<SkillContainer> playersOwnSlots(ServerPlayerPatch patch) {
        return patch.getPlayerSkills().listSkillContainers().filter(slot -> slot.getSlot().category().learnable()).toList();
    }

    private static Map<String, ResourceLocation> held(ServerPlayerPatch patch) {
        Map<String, ResourceLocation> held = new HashMap<>();
        for (SkillContainer slot : playersOwnSlots(patch)) {
            if (slot.hasSkill()) {
                held.put(nameOf(slot), slot.getSkill().getRegistryName());
            }
        }
        return held;
    }

    private static String nameOf(SkillContainer slot) {
        return SorcererSlots.nameOf(slot.getSlot());
    }

    /** Null for "no skill" and for a skill of a mod that is gone. */
    @Nullable
    private static Skill skillById(@Nullable ResourceLocation id) {
        return id == null ? null : EpicFightRegistries.SKILL.getOptional(id).orElse(null);
    }

    /** Tells the player's client, and every client that sees the player, what a slot holds. */
    private static void tellClients(ServerPlayer player, SkillContainer slot) {
        EpicFightNetworkManager.sendToPlayer(slot.createSyncPacketToLocalPlayer(), player);
        EpicFightNetworkManager.sendToAllPlayerTrackingThisEntity(slot.createSyncPacketToRemotePlayer(), player);
    }

    // =====================================================================
    // Keeping it
    // =====================================================================

    /**
     * Asked by {@code mixin/SkillContainerMixin} before any slot of any player changes. Only the
     * server refuses: a client's copy follows what the server says. While a player's save loads
     * nothing is refused, although the path is known by then: the player cannot be told anything
     * before the connection is there, and {@link #settle} has to see a skill to write it down.
     */
    public static boolean refuses(SkillContainer slot, @Nullable Skill next) {
        if (ownChange || !(slot.getExecutor() instanceof ServerPlayerPatch patch) || patch.getOriginal().connection == null) {
            return false;
        }
        ResourceLocation heldId = idOf(slot.getSkill());
        ResourceLocation nextId = idOf(next);
        ServerPlayer player = patch.getOriginal();
        boolean locked = SorcererSlots.inUse().refuses(nameOf(slot), heldId, nextId);
        // Only a slot the player fills himself: the ordinary attacks, for one, are a skill too, and Epic Fight puts them in.
        boolean forbidden = slot.getSlot().category().learnable() && SorcererSlots.inUse().forbids(nextId) && SorceryPlayers.get(player).isSorcerer();
        if (!locked && !forbidden) {
            return false;
        }
        TELL_AGAIN.computeIfAbsent(player.getUUID(), id -> new HashSet<>()).add(slot.getSlot());
        if (!locked) {
            player.displayClientMessage(Component.translatable(FORBIDDEN_KEY), true);
        } else if (isOnlyForSorcerers(slot.getSkill())) {
            player.displayClientMessage(Component.translatable(lockedKey(slot.getSlot().category())), true);
        }
        return true;
    }

    /** True for a skill the config forbids to every Sorcerer. The caller knows whether the player is one. */
    public static boolean isForbidden(Skill skill) {
        return SorcererSlots.inUse().forbids(skill.getRegistryName());
    }

    /** True for a slot whose skill a Sorcerer cannot change. */
    public static boolean isLocked(SkillContainer slot) {
        return SorcererSlots.inUse().isLocked(nameOf(slot));
    }

    /** True for a skill that only a Sorcerer can have, such as CE Guard. */
    public static boolean isOnlyForSorcerers(@Nullable Skill skill) {
        return SorcererSlots.inUse().isOnlyForSorcerers(idOf(skill));
    }

    /** True for a skill every Sorcerer gets from the mod without having learned it. */
    public static boolean isLent(Skill skill) {
        return SorcererSlots.inUse().isLent(skill.getRegistryName());
    }

    @Nullable
    private static ResourceLocation idOf(@Nullable Skill skill) {
        return skill == null ? null : skill.getRegistryName();
    }

    // =====================================================================
    // For the tester
    // =====================================================================

    /** What waits for the Human path, on the test panel. The panel only reads. */
    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        HumanSkills human = SorceryPlayers.get(player).getHumanSkills().orElse(null);
        panel.section("Epic Fight skills")
            .row("Come back as a Human", human == null ? "nothing waits" : describe(human.equipped()))
            .row("Lent by the mod", human == null || human.lent().isEmpty() ? "none"
                : human.lent().stream().map(ResourceLocation::getPath).sorted().collect(Collectors.joining(", ")))
            .row("Forbidden to a Sorcerer", SorceryConfig.GUARD.skillsForbidden.get().isEmpty() ? "none"
                : String.join(", ", SorceryConfig.GUARD.skillsForbidden.get()).replace("epicfight:", ""))
            .row("Weapon skills for a Sorcerer", SorceryConfig.GUARD.skillsWeaponSkills.get() ? "allowed" : "closed");
    }

    private static String describe(Map<String, ResourceLocation> slots) {
        return slots.isEmpty() ? "no skill" : new TreeMap<>(slots).entrySet().stream()
            .map(entry -> entry.getKey() + " " + entry.getValue().getPath()).collect(Collectors.joining(", "));
    }
}
