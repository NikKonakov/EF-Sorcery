package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.cooldown.Cooldowns;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The cursed sprint, a part of the cursed dash (the author: "you run, you press the strengthening key, you run faster"): whoever runs
 * and holds the skill key for a moment is faster for a stretch of way, counted in blocks and not in time (the author: "by the distance, not by the time"). It takes the price of the cursed dash once, at the start. The quick dash and the quick dodges
 * are there at the same time (the author: no either-or for now); one of them out of a sprint ends it ({@link QuickLegs}).
 * Both begin with the same key while he runs, so the sprint waits a moment: key and dodge key right after it are the dash alone, for one price.
 * <p>
 * Once it has begun the key may come up ({@link StartedSkills}): it ends with its way, or when he lets the run go, does something else or is hurt. A second press
 * does not end it, because out of a sprint the key belongs to the next dash or jump.
 * <p>
 * It is a way over open ground and no way out of a fight: the first blow that hurts him ends it, so does everything he does himself, and it does not begin
 * right after a blow. It protects from nothing. A blow out of it is not a Pierce, although the key may still be down: one press, one skill. In the Zone it does not come.
 * <p>
 * The speed is an attribute modifier, so every client hears of it from the game and nothing has to be sent; {@link #isRunning} reads it on both sides.
 */
public final class CursedRun {
    private CursedRun() {}

    private static final ResourceLocation FASTER = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "cursed_run");

    private static final TriedForm FORM = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.cursedRunOn.get());

    /** The clip with which he broke his run off, as long as it plays ({@link #tick} forgets it then). Server thread only; whoever is gone is forgotten. */
    private static final Map<ServerPlayer, Object> BLOW_OUT_OF_IT = new WeakHashMap<>();

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0.0F && event.getSource().getEntity() instanceof LivingEntity) {
                aBlowHurtHim(player);
            }
        });
    }

    /** Both sides, on a client only for its own player. Is this part of the skill switched on for him? */
    public static boolean isOn(Player player) {
        return player instanceof ServerPlayer onTheServer ? FORM.isOn(onTheServer)
            : SorceryConfig.ENERGY_SKILLS.cursedRunOn.get() != Cooldowns.told(player).isRunTurned();
    }

    /** Both sides, as above. Is the sprint his now: is he a Sorcerer, is the skill it belongs to there, and this part of it on? */
    public static boolean isHis(Player player) {
        return isOn(player) && QuickLegs.isAPartFor(player);
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isTurnedForTest(ServerPlayer player) {
        return FORM.isTurned(player);
    }

    public static void turnForTest(ServerPlayer player) {
        FORM.turn(player);
    }

    /** Both sides. */
    public static boolean isRunning(LivingEntity player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(FASTER);
    }

    /** Server. Is the clip he plays the one he broke his run off with? Public for the GameTests. */
    public static boolean isBlowOutOfIt(ServerPlayer player) {
        return BLOW_OUT_OF_IT.containsKey(player) && Objects.equals(BLOW_OUT_OF_IT.get(player), clipOf(EpicFightCapabilities.getServerPlayerPatch(player)));
    }

    /** One tick of one player. Public for the GameTests, whose stand-ins do not tick. */
    public static void tick(ServerPlayer player) {
        // The clip is over. The same clip played again later is another blow, and that one may pierce.
        if (BLOW_OUT_OF_IT.containsKey(player) && !isBlowOutOfIt(player)) {
            BLOW_OUT_OF_IT.remove(player);
        }
        boolean running = isRunning(player);
        boolean keyOn = SkillKey.isOn(player);
        // Most players in most ticks: nothing runs, nothing rests and no key is down.
        if (!running && !keyOn && !player.hasData(SorceryAttachments.CURSED_RUN)) {
            return;
        }
        CursedRunState state = player.getData(SorceryAttachments.CURSED_RUN);
        state.tick(keyOn);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        boolean busy = patch != null && (patch.getEntityState().inaction() || patch.isHoldingAny());
        boolean runs = player.isSprinting() && player.isAlive() && !player.isInWater() && !player.isPassenger() && !player.isFallFlying();
        boolean may = isHis(player) && !Zone.isIn(player);
        if (running) {
            state.goesTo(player.getX(), player.getZ());
            String why = busy ? "he did something else" : !runs ? "he stopped" : !keyOn && !StartedSkills.isOn(player) ? "the key came up" : !may ? "it does not come now" : state.blocksLeft() <= 0.0 ? "that was its way" : null;
            if (why != null) {
                // The key pressed anew is another skill, and that blow may pierce.
                if (busy && state.isStillThatPress()) {
                    BLOW_OUT_OF_IT.put(player, clipOf(patch));
                }
                end(player, why);
            }
            return;
        }
        if (may && runs && keyOn && !busy && player.onGround() && state.mayBegin(ticks(SorceryConfig.ENERGY_SKILLS.cursedRunWaitSeconds.get())) && EnergySkill.QUICK_LEGS.pay(player)) {
            BLOW_OUT_OF_IT.remove(player);
            state.begin(SorceryConfig.ENERGY_SKILLS.cursedRunBlocks.get(), player.getX(), player.getZ());
            setFaster(player, true);
            SpecialFx.quickLegs(player);
            EnergyVoice.flaresUp(player);
        }
    }

    private static void aBlowHurtHim(ServerPlayer player) {
        if (isRunning(player)) {
            end(player, "a blow hurt him");
        }
        if (SorceryPlayers.isSorcerer(player)) {
            player.getData(SorceryAttachments.CURSED_RUN).blowTaken(ticks(SorceryConfig.ENERGY_SKILLS.cursedRunCalmSeconds.get()));
        }
    }

    private static void end(ServerPlayer player, String why) {
        setFaster(player, false);
        player.getData(SorceryAttachments.CURSED_RUN).end(restTicks());
        FightLog.note(player, "Cursed sprint: over, " + why + ".");
    }

    private static int restTicks() {
        return ticks(SorceryConfig.ENERGY_SKILLS.cursedRunRestSeconds.get());
    }

    /** Server, for {@link com.sorcery.epicfightsorcery.combat.cooldown.Cooldown}: it begins when a run ends. */
    public static Rest rest(Player player) {
        int left = player.hasData(SorceryAttachments.CURSED_RUN) ? player.getData(SorceryAttachments.CURSED_RUN).restLeft() : 0;
        long until = player.level().getGameTime() + left;
        return left > 0 ? new Rest(until - Math.max(left, restTicks()), until) : Rest.OVER;
    }

    /** Server, for {@link com.sorcery.epicfightsorcery.combat.cooldown.Cooldown}. */
    public static void endRest(ServerPlayer player) {
        player.getData(SorceryAttachments.CURSED_RUN).hasRested();
    }

    private static void setFaster(ServerPlayer player, boolean faster) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        // Taken off first in every case: adding a modifier that is already there is an error.
        speed.removeModifier(FASTER);
        if (faster) {
            // Transient: the game does not save it, so nobody comes back faster after a relog.
            speed.addTransientModifier(new AttributeModifier(FASTER, timesAsFast(SorceryPlayers.get(player).getFightingStyle()) - 1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** The Powerhouse stays the slowest. */
    public static double timesAsFast(FightingStyle style) {
        return (style == FightingStyle.BRACED ? SorceryConfig.ENERGY_SKILLS.cursedRunSpeedBraced : SorceryConfig.ENERGY_SKILLS.cursedRunSpeed).get();
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * CeTuning.TICKS_PER_SECOND);
    }

    private static Object clipOf(ServerPlayerPatch patch) {
        return patch == null ? null : patch.getAnimator().getPlayerFor(null).getRealAnimation();
    }

    /** For the test panel: how it stands with this part of the skill. */
    static String panelWords(ServerPlayer player) {
        CursedRunState state = player.getData(SorceryAttachments.CURSED_RUN);
        int rest = state.restLeft();
        return isRunning(player) ? "he runs, " + NumberText.oneDecimal((float) state.blocksLeft()) + " blocks to go"
            : rest > 0 ? "rests for " + NumberText.oneDecimal((float) rest / CeTuning.TICKS_PER_SECOND) + " s"
            : Zone.isIn(player) ? "does not come in the Zone"
            : !EnergySkill.QUICK_LEGS.canPay(player) ? "too little energy" : "ready; run and hold the skill key for a moment";
    }
}
