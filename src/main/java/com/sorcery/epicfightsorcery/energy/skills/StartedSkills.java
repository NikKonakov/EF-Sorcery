package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * A skill he has started goes on by itself (the author: cursed energy "gives you the choice, but if you yourself have started a move with it, you go on with it",
 * so that the player has less to hold). The skill key is asked when a skill begins and not again until it is over; each new skill asks anew. Every skill goes by
 * this rule:
 * <ul>
 *   <li>the cursed sprint runs its way ({@link CursedRun});</li>
 *   <li>the charge of a cursed jump ends with the jump key alone, and in the air that key alone pushes him off ({@link CursedJump}, {@link AirPushes});</li>
 *   <li>a dash or dodge pressed a little too early keeps the key it was pressed with ({@link QuickLegs});</li>
 *   <li>one press feeds the guard until it comes down ({@link #feedsHisGuard});</li>
 *   <li>a blow pierces, and a wall sends back whom it throws, when the key was on at any time in it ({@link #pierces}, {@link Rebound}).</li>
 * </ul>
 * The answers out of the block and the parry (Outburst, Redirect, Ricochet) are skills of their own and ask at their own moment.
 */
public final class StartedSkills {
    private StartedSkills() {}

    private static final TriedForm FORM = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.startedGoOn.get());

    /** His client says that he charges a fifth of a second after both keys went down, and the line may be slow. */
    private static final int LATELY = 10;

    /** Only of players who have or had the key on. Server thread only; whoever is gone is forgotten. */
    private static final Map<ServerPlayer, StartedSkillState> STATES = new WeakHashMap<>();
    /** The game time at which a dash or dodge begins that was pressed with the key on. */
    private static final Map<ServerPlayer, Long> DODGE_ASKS_AT = new WeakHashMap<>();

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                look(player);
            }
        });
    }

    /** Server. Does the rule count for him? */
    public static boolean isOn(ServerPlayer player) {
        return FORM.isOn(player);
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isTurnedForTest(ServerPlayer player) {
        return FORM.isTurned(player);
    }

    public static void turnForTest(ServerPlayer player) {
        FORM.turn(player);
    }

    /** Server, once a tick and as the key goes down: what does he do with the key on? Public for the GameTests, whose stand-ins do not tick. */
    public static void look(ServerPlayer player) {
        boolean keyOn = SkillKey.isOn(player);
        // Most players in most ticks.
        if (!keyOn && !STATES.containsKey(player)) {
            return;
        }
        long now = player.level().getGameTime();
        StartedSkillState state = STATES.computeIfAbsent(player, key -> new StartedSkillState());
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        AnimationPlayer playing = patch == null ? null : patch.getAnimator().getPlayerFor(null);
        state.tick(now, keyOn, patch != null && patch.getHoldingSkill() instanceof GuardSkill, blowOf(playing),
            playing != null && playing.getAnimation().get().isLinkAnimation(), playing == null ? 0.0F : playing.getElapsedTime());
        if (!keyOn && state.isOver(now, LATELY)) {
            STATES.remove(player);
        }
    }

    /** For the GameTests, in which a stand-in player goes from one case to the next. */
    public static void forget(ServerPlayer player) {
        STATES.remove(player);
        DODGE_ASKS_AT.remove(player);
    }

    @Nullable
    private static Object blowOf(@Nullable AnimationPlayer playing) {
        return playing != null && playing.getRealAnimation().get() instanceof AttackAnimation ? playing.getRealAnimation().registryName() : null;
    }

    /** Server. His guard goes up. */
    public static void guardGoesUp(ServerPlayer player) {
        if (SkillKey.isOn(player) || STATES.containsKey(player)) {
            STATES.computeIfAbsent(player, key -> new StartedSkillState()).guardGoesUp(SkillKey.isOn(player));
        }
    }

    /** Server. Is his guard fed with cursed energy now? From the first moment with the key on until it comes down. */
    public static boolean feedsHisGuard(ServerPlayer player) {
        StartedSkillState state = STATES.get(player);
        return SkillKey.isOn(player) || state != null && isOn(player) && state.feedsHisGuard();
    }

    /** Server, as a blow of his lands: was the key on in it? */
    static boolean pierces(ServerPlayer player) {
        StartedSkillState state = STATES.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return SkillKey.isOn(player) || state != null && patch != null && isOn(player) && state.pierces(blowOf(patch.getAnimator().getPlayerFor(null)));
    }

    /** Server. His client says that he charges a jump: were both keys down together? */
    static boolean mayCharge(ServerPlayer player) {
        StartedSkillState state = STATES.get(player);
        return SkillKey.isOn(player) || state != null && isOn(player) && state.wasTheKeyOn(player.level().getGameTime(), LATELY);
    }

    /** Server. The dash or dodge that begins now was pressed with the key on, as his client says. */
    public static void dodgeWasPressedWithTheKey(ServerPlayer player) {
        DODGE_ASKS_AT.put(player, player.level().getGameTime());
    }

    /** Server, once as a dash or dodge begins: does it ask for the quick one? */
    static boolean dodgeAsks(ServerPlayer player) {
        Long at = DODGE_ASKS_AT.remove(player);
        return SkillKey.isOn(player) || at != null && isOn(player) && at == player.level().getGameTime();
    }
}
