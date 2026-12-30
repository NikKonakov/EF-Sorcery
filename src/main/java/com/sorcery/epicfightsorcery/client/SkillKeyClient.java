package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.skills.SkillKeyHeard;
import com.sorcery.epicfightsorcery.energy.skills.SkillKeyPayload;
import com.sorcery.epicfightsorcery.energy.skills.SkillKeyState;
import com.sorcery.epicfightsorcery.energy.skills.SurfaceStride;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Client-only entry point for the skill key, the key of the skills of cursed energy (the author: "a second key").
 * It registers the key and tells the server when it goes down and when it comes up. Which move becomes a
 * skill is decided by the server ({@code energy/skills/SkillKey}). This client also lets its own player hear his key light the energy and put it out.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SkillKeyClient {

    /**
     * Default: mouse button 5, the second side button under the thumb, which browsers use for "forward"; the energy key is
     * on button 4 beside it. Like that key it has to be held while the other fingers move, block and dodge, and
     * docs/agents/checks.md (section 2) finds the button free in vanilla, Epic Fight and the addons it lists. Weak sides: a mouse
     * with one side button or none has no place for it, and the thumb cannot hold both side buttons at once.
     * <p>
     * A plain key mapping, so it also counts outside battle mode. IN_GAME: only while no screen is open.
     */
    public static final KeyMapping KEY = new KeyMapping("key.epicfight_sorcery.skill",
        KeyConflictContext.IN_GAME, InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_5, "key.categories.epicfight_sorcery");

    private static final KeyTold TOLD = new KeyTold();
    /** The same count the server keeps, for what the client has to know before the server answers. */
    private static SkillKeyState shown = new SkillKeyState();
    /** What the player of this client hears of his key, and for which player object it is counted. */
    private static final SkillKeyHeard HEARD = new SkillKeyHeard();
    private static Object heardBy;
    /** His key lit what is lit now, his forearms or the guard he feeds. */
    private static boolean lit;

    public SkillKeyClient(IEventBus modEventBus) {
        modEventBus.addListener(SkillKeyClient::registerKeys);
        NeoForge.EVENT_BUS.addListener(SkillKeyClient::onClientTick);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            TOLD.forget();
            shown = new SkillKeyState();
            HEARD.forget();
            heardBy = null;
            return;
        }
        boolean held = look(player);
        if (TOLD.changes(player, held)) {
            PacketDistributor.sendToServer(new SkillKeyPayload(held));
        }
        SurfaceStride.tick(player, isOn(player));
        hears(player);
    }

    /**
     * His cursed energy is lit, or goes out: a short rise of its voice, or a short fall, for him alone. He hears his own key,
     * and only where the server shows its energy on his forearms: a key that lights nothing, because his bar holds the price
     * of no skill, is silent. When it is heard is in {@link SkillKeyHeard}.
     */
    private static void hears(LocalPlayer player) {
        // A server config has no values for a moment while a world is joined.
        if (player != heardBy || !player.isAlive() || !SorceryConfig.SPEC.isLoaded()) {
            // A death puts the energy out without him; the player object after it counts its ticks from the start again.
            HEARD.forget();
            heardBy = player;
            return;
        }
        boolean isShown = SorceryPlayers.view(player).skillKey();
        // One press feeds the guard until it comes down, and then the energy goes out.
        lit = shown.isOn(SorceryConfig.ENERGY.keyToggle.get()) || lit && isShown && holdsHisGuard(player);
        SkillKeyHeard.Says says = HEARD.tick(lit, isShown, player.tickCount,
            Math.round(SorceryConfig.ENERGY_SKILLS.keySoundAfterSeconds.get() * 20.0), Math.round(SorceryConfig.ENERGY_SKILLS.keySoundPauseSeconds.get() * 20.0));
        if (says != SkillKeyHeard.Says.NOTHING) {
            SoundEvent sound = says == SkillKeyHeard.Says.LIT ? SorcerySounds.ENERGY_KEY_ON.get() : SorcerySounds.ENERGY_KEY_OFF.get();
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), sound, player.getSoundSource(), 1.0F, 1.0F, false);
        }
    }

    private static boolean holdsHisGuard(LocalPlayer player) {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        return patch != null && patch.getOriginal() == player && patch.getHoldingSkill() instanceof GuardSkill;
    }

    private static boolean look(LocalPlayer player) {
        // isDown() is false while a screen is open, so opening the inventory lets the key go.
        // A Human has no cursed energy to spend, so their presses are not sent at all.
        boolean held = KEY.isDown() && SorceryPlayers.view(player).isSorcerer();
        if (held && !shown.isHeld()) {
            shown.down(SorceryConfig.ENERGY.keyToggle.get());
        } else if (!held && shown.isHeld()) {
            shown.up();
        }
        return held;
    }

    /** Is his next move a skill, as far as his own client knows? The jump asks: it is the client that jumps, in the very tick in which the key goes down. */
    public static boolean isOn(LocalPlayer player) {
        look(player);
        return shown.isOn(SorceryConfig.ENERGY.keyToggle.get());
    }
}
