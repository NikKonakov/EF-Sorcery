package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.client.CooldownsShown.Cooling;
import com.sorcery.epicfightsorcery.client.book.CooldownArt;
import com.sorcery.epicfightsorcery.client.fx.EffectSwitches;
import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.defense.ZoneReady;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialIcons;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Draws the slot of the special moves: the icon of the move a press gives now, with the movement
 * key that is held, in its own colors while a press works and gray while it does not. It stands in
 * a window in the color of the style ({@link SpecialWindow}), which lights up for a moment when the move begins.
 * <p>
 * Epic Fight's own drawing is not used. In 21.17.3 it paints a skill that is ready blue, which makes
 * the four styles look alike, and leaves one that is not in full color. Since nothing of it is
 * called, a newer Epic Fight that draws its icons differently changes nothing here.
 * <p>
 * A move on cooldown stands behind chains, with the seconds left ({@link SpecialCooldownView}).
 * <p>
 * A special that would be a Black Flash if he pressed now stands in a frame of black and red.
 * <p>
 * The frame also says which special a press gives: it burns in the colour of the Focus for the strengthened one, and it is bitten
 * for the Zone special ({@link SpecialFrame}). Round the last two runs the black lightning of the edge of the screen: thin for the
 * Zone, thick with white in it for a Black Flash ({@link SlotLightning}).
 * <p>
 * In the state after a Black Flash the special on the run shows what the Zone makes of it, unless the energy key is on ({@link FlashReady#iconInTheZone}).
 * <p>
 * While he blocks, the key is the Zone and no special, and so is the slot ({@link #drawZone}).
 */
public final class SpecialSlotIcon {
    private SpecialSlotIcon() {}

    /** The sign with its dark edge: one pixel more than Epic Fight's slot of 32 on every side. */
    private static final int SIGN = 34;
    private static final int SIGN_OVER = 1;

    /** The player's age in ticks when a move last began. Only one player is on this screen. */
    private static int begunAt = Integer.MIN_VALUE / 2;

    private static final CooldownsShown COOLDOWNS = new CooldownsShown();
    /** Whose cooldowns those are. */
    private static WeakReference<Player> cooldownsOf = new WeakReference<>(null);

    /** A gray icon is also darker, so that it does not read as a white sign. */
    private static final float GRAY_LIGHT = 0.8F;

    /** For how many ticks the slot flashes when the Zone is there, and how white the first moment is. */
    private static final double FLASH = 2.0;
    private static final double FLASH_WHITE = 0.6;
    /** The frame of the window lies so far outside of the icon. */
    private static final int FRAME_OVER = 3;
    /** The frame around a special that would be a Black Flash if he pressed now. */
    private static final int FLASH_BLACK = SpecialFrame.FLASH_BLACK;
    private static final int FLASH_RED = SpecialFrame.FLASH_RED;
    /** For how many ticks the fire of the frame keeps one of its pictures. */
    private static final int FIRE_BEAT = 3;
    /** The same for the lightning round it: about as often as the one at the edge of the screen. */
    private static final int LIGHTNING_BEAT = 2;

    /** The server has begun a special of the player on this screen. */
    public static void begun(SkillContainer slot) {
        begunAt = slot.getExecutor().getOriginal().tickCount;
    }

    /** The moves to draw as waiting, the newest first. */
    private static List<Cooling> cooling(Player player, float partialTick) {
        if (cooldownsOf.get() != player) {
            cooldownsOf = new WeakReference<>(player);
            COOLDOWNS.forget();
        }
        return COOLDOWNS.show(SpecialCooldowns.of(player), player.level().getGameTime(), partialTick);
    }

    /**
     * What the slot takes of the screen: its window, and over it the row of the moves that wait.
     *
     * @param x where Epic Fight puts the icon; y the same for its upper edge
     */
    public static HudBox room(int x, int y) {
        int above = SpecialCooldownView.GAP_TO_SLOT + SpecialCooldownView.SMALL;
        return new HudBox(x - SIGN_OVER - SpecialWindow.ICON, y - SIGN_OVER - SpecialWindow.ICON - above, SpecialWindow.SIZE, SpecialWindow.SIZE + above);
    }

    /** Called in every frame while the skill is in the slot. The slot's sliding in and out is in the pose already. */
    public static void draw(SkillContainer slot, GuiGraphics graphics, int x, int y, float partialTick) {
        List<Cooling> cooling = cooling(slot.getExecutor().getOriginal(), partialTick);
        Optional<ZoneReady> zone = slot.isDisabled() ? Optional.empty() : ZoneReady.of(slot.getExecutor(), partialTick);
        FightingStyle style = SpecialPress.styleInHand(slot.getExecutor()).orElse(FightingStyle.DEFAULT);
        int since = slot.getExecutor().getOriginal().tickCount - begunAt;
        if (zone.isPresent()) {
            drawZone(graphics, style, zone.get(), since, x - SIGN_OVER, y - SIGN_OVER);
            SpecialCooldownView.drawOthers(graphics, style, cooling, x - SIGN_OVER, y - SIGN_OVER);
            return;
        }
        // None for the moment between a weapon leaving the hand and the slot being emptied: the skill's own icon.
        Optional<SpecialMove> shown = SpecialPress.moveShown(slot.getExecutor(), HeldKeys.now());
        Player player = slot.getExecutor().getOriginal();
        ResourceLocation icon = shown.map(move -> FlashReady.iconInTheZone(player, move).orElseGet(() -> SpecialIcons.of(move))).orElseGet(slot.getSkill()::getSkillTexture);
        Optional<Cooling> onSlot = cooling.stream().filter(one -> shown.filter(one.move()::equals).isPresent()).findFirst();
        boolean waits = onSlot.filter(Cooling::waits).isPresent();
        // In the block and after a parry the key is the Zone or the counter, and not this move.
        boolean works = !slot.isDisabled() && !StyleDefense.takesTheSpecialKey(slot.getExecutor()) && SpecialPress.moveNow(slot.getExecutor(), HeldKeys.now()).isPresent();
        boolean aBlackFlash = works && shown.filter(move -> isABlackFlashNow(slot.getExecutor(), move, style)).isPresent();
        // A move that cannot come or rests behind its chains has neither fire nor bites: they would promise it.
        SpecialFrame.Look look = works && !waits && shown.isPresent() ? lookOf(player, shown.get(), aBlackFlash) : SpecialFrame.Look.ORDINARY;
        List<Cooling> others = cooling.stream().filter(one -> !onSlot.filter(one::equals).isPresent()).toList();
        boolean lightning = EffectSwitches.ONE_LIGHTNING.isOn() && (look == SpecialFrame.Look.BITTEN || aBlackFlash);
        drawWindow(graphics, style, SpecialWindow.stateOf(since, works), look == SpecialFrame.Look.BITTEN ? Optional.of(aBlackFlash && !lightning) : Optional.empty(), icon,
            works, waits, x - SIGN_OVER, y - SIGN_OVER);
        if (lightning) {
            boolean calm = Minecraft.getInstance().options.hideLightningFlash().get();
            int beat = calm ? 0 : Math.floorMod(player.tickCount / LIGHTNING_BEAT, SlotLightning.BEATS);
            drawPieces(graphics, SlotLightning.pieces(aBlackFlash, SpecialCooldownView.windowsOver(others, y - SIGN_OVER), beat), x - SIGN_OVER, y - SIGN_OVER);
        } else if (look == SpecialFrame.Look.BITTEN) {
            // The rings are in the bitten picture already, with the bites through them.
            drawPieces(graphics, SpecialFrame.bits(), x - SIGN_OVER, y - SIGN_OVER);
        } else if (aBlackFlash) {
            drawBlackFlashFrame(graphics, x - SIGN_OVER, y - SIGN_OVER);
        }
        if (look == SpecialFrame.Look.BURNING) {
            int beat = Math.floorMod(player.tickCount / FIRE_BEAT, SpecialFrame.BEATS);
            drawPieces(graphics, SpecialFrame.burning(SpecialCooldownView.windowsOver(others, y - SIGN_OVER), beat), x - SIGN_OVER, y - SIGN_OVER);
        }
        onSlot.ifPresent(one -> SpecialCooldownView.drawOnSlot(graphics, one.since(), one.left(), x - SIGN_OVER, y - SIGN_OVER));
        SpecialCooldownView.drawOthers(graphics, style, others, x - SIGN_OVER, y - SIGN_OVER);
    }

    /**
     * What the frame says about the move a press gives now. A special that would be a Black Flash does not burn: the Black Flash
     * comes in place of the strengthened form, and the rings say so.
     */
    private static SpecialFrame.Look lookOf(Player player, SpecialMove move, boolean aBlackFlash) {
        if (!EffectSwitches.SPECIAL_FRAMES.isOn()) {
            return SpecialFrame.Look.ORDINARY;
        }
        if (FlashReady.iconInTheZone(player, move).isPresent()) {
            return SpecialFrame.Look.BITTEN;
        }
        return !aBlackFlash && FlashReady.isStrengthenedNow(player, move) ? SpecialFrame.Look.BURNING : SpecialFrame.Look.ORDINARY;
    }

    /** @param x the left edge of the icon; y its upper edge */
    private static void drawPieces(GuiGraphics graphics, List<SpecialFrame.Piece> pieces, int x, int y) {
        int left = x - SpecialWindow.ICON;
        int top = y - SpecialWindow.ICON;
        graphics.drawManaged(() -> pieces.forEach(piece ->
            graphics.fill(left + piece.x(), top + piece.y(), left + piece.x() + piece.width(), top + piece.y() + piece.height(), piece.colour())));
    }

    /** The energy key is on, and with a press now this special would be a Black Flash: his gauge is full, and still will be when the blow lands. */
    private static boolean isABlackFlashNow(PlayerPatch<?> patch, SpecialMove move, FightingStyle style) {
        Player player = patch.getOriginal();
        // A Zone special comes only when the Zone lasts until its blow, and the gauge stays full for as long as the Zone lasts.
        return FlashReady.comesNow(player, move) && (FlashReady.iconInTheZone(player, move).isPresent()
            ? SorceryPlayers.view(player).flash().isLocked(player.level().getGameTime()) : FlashReady.isPromised(patch, move, style));
    }

    /** A black frame with a red line in it, around the window of the style. */
    private static void drawBlackFlashFrame(GuiGraphics graphics, int x, int y) {
        for (int ring = 0; ring < 3; ring++) {
            int over = FRAME_OVER + ring;
            graphics.renderOutline(x - over, y - over, SIGN + 2 * over, SIGN + 2 * over, ring == 1 ? FLASH_RED : FLASH_BLACK);
        }
    }

    /**
     * The window with a sign in it: in color while a press works, darker behind chains, else gray.
     *
     * @param bitten empty for the whole window; else the bitten one, with the rings of a Black Flash in it or without. The sign is
     *               drawn whole over the bites, so that none of them takes a part of it away
     */
    private static void drawWindow(GuiGraphics graphics, FightingStyle style, SpecialWindow.State state, Optional<Boolean> bitten, ResourceLocation icon, boolean works,
            boolean waits, int x, int y) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (bitten.isPresent()) {
            SpecialWindow.drawBitten(graphics, style, state, bitten.get(), x, y);
        } else {
            SpecialWindow.draw(graphics, style, state, x, y);
        }
        float light = waits ? SpecialCooldownView.BEHIND_CHAINS : works ? 1.0F : GRAY_LIGHT;
        graphics.setColor(light, light, light, 1.0F);
        blit(graphics, works || waits ? BrawlerColour.ofIcon(icon) : DerivedTexture.of(icon, "gray", SpecialSlotIcon::gray), x, y, SIGN);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /**
     * The Zone of the style: gray while he waits behind his guard for a blow, in color with a lit frame and a short
     * flash while the key gives it, behind chains while it rests. {@code hud/ZoneArrows} says the same at the crosshair.
     */
    private static void drawZone(GuiGraphics graphics, FightingStyle style, ZoneReady zone, int sinceBegun, int x, int y) {
        SpecialWindow.State state = zone.isThere() ? SpecialWindow.State.USED : SpecialWindow.stateOf(sinceBegun, false);
        drawWindow(graphics, style, state, Optional.empty(), SpecialIcons.zone(style), zone.isThere(), zone.rests(), x, y);
        if (zone.isThere() && zone.since() < FLASH && !Minecraft.getInstance().options.hideLightningFlash().get()) {
            int white = (int) Math.round(255.0 * FLASH_WHITE * (1.0 - zone.since() / FLASH));
            graphics.fill(x - FRAME_OVER, y - FRAME_OVER, x + SIGN + FRAME_OVER, y + SIGN + FRAME_OVER, white << 24 | 0xFFFFFF);
        }
        if (zone.restLeft() > -CooldownArt.OVER) {
            SpecialCooldownView.drawOnSlot(graphics, zone.restSince(), zone.restLeft(), x, y);
        }
    }

    /** The whole picture, whatever its size: from 0, 0 one whole of one whole. */
    private static void blit(GuiGraphics graphics, ResourceLocation picture, int x, int y, int size) {
        graphics.blit(picture, x, y, size, size, 0.0F, 0.0F, 1, 1, 1, 1);
    }

    private static NativeImage gray(NativeImage icon) {
        icon.applyToAllPixels(IconLook::gray);
        return icon;
    }
}
