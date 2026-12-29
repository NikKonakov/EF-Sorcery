package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.client.CooldownsShown.Cooling;
import com.sorcery.epicfightsorcery.client.book.CooldownArt;
import com.sorcery.epicfightsorcery.client.fx.EffectSwitches;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.defense.ZoneReady;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialCharge;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialIcons;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.ZoneForm;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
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
 * The frame says which special a press gives: it burns in the colour of the Focus for the strengthened one, and it is bitten
 * for the Zone special ({@link SpecialFrame}).
 * <p>
 * The slot is also the one place for everything about the Black Flash: how full its gauge is and how long it stays so, which keys
 * give one, and whether a press now is one ({@link SpecialSeal}, {@link SealStamps}).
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
    /** For how many ticks the fire of the frame keeps one of its pictures. */
    private static final int FIRE_BEAT = 3;

    /** A tester can take the stamps away to see the slot without them. */
    public static final ClientSwitch STAMPS = ClientSwitch.of("flashmoves", "Flash moves",
        "While the gauge of Black Flash is full, and in the Zone, small stamps on the special's slot: the keys with which the special key gives one");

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
        SpecialSeal.Ink ink = inkOf(slot.getExecutor().getOriginal());
        if (zone.isPresent()) {
            drawZone(graphics, style, zone.get(), ink, since, x - SIGN_OVER, y - SIGN_OVER);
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
        boolean aBlackFlash = works && shown.filter(move -> FlashReady.comesNow(slot.getExecutor(), move, style)).isPresent();
        // A move that cannot come or rests behind its chains has neither fire nor bites: they would promise it.
        SpecialFrame.Look look = works && !waits && shown.isPresent() ? lookOf(player, shown.get(), aBlackFlash) : SpecialFrame.Look.ORDINARY;
        List<Cooling> others = cooling.stream().filter(one -> !onSlot.filter(one::equals).isPresent()).toList();
        boolean isBitten = ink.isFull() || look == SpecialFrame.Look.BITTEN;
        drawWindow(graphics, style, SpecialWindow.stateOf(since, works), isBitten, icon, works, waits, x - SIGN_OVER, y - SIGN_OVER);
        drawPieces(graphics, SpecialSeal.ring(ink, isBitten), x - SIGN_OVER, y - SIGN_OVER);
        if (look == SpecialFrame.Look.BITTEN) {
            drawPieces(graphics, SpecialFrame.bits(), x - SIGN_OVER, y - SIGN_OVER);
        } else if (look == SpecialFrame.Look.BURNING) {
            int beat = Math.floorMod(player.tickCount / FIRE_BEAT, SpecialFrame.BEATS);
            drawPieces(graphics, SpecialFrame.burning(SpecialCooldownView.windowsOver(others, y - SIGN_OVER), beat, isBitten), x - SIGN_OVER, y - SIGN_OVER);
        }
        if (aBlackFlash) {
            drawPieces(graphics, SpecialSeal.glow(isBitten), x - SIGN_OVER, y - SIGN_OVER);
        }
        if (works && !waits) {
            shown.ifPresent(move -> drawPieces(graphics, beads(player, move, aBlackFlash), x - SIGN_OVER, y - SIGN_OVER));
        }
        onSlot.ifPresent(one -> SpecialCooldownView.drawOnSlot(graphics, one.since(), one.left(), x - SIGN_OVER, y - SIGN_OVER));
        SpecialCooldownView.drawOthers(graphics, style, others, x - SIGN_OVER, y - SIGN_OVER);
        drawPieces(graphics, stamps(slot.getExecutor(), style), x - SIGN_OVER, y - SIGN_OVER);
    }

    /** The gauge of Black Flash as it stands in the border of the slot. */
    private static SpecialSeal.Ink inkOf(Player player) {
        return EffectSwitches.FLASH_GAUGE.isOn() ? SpecialSeal.Ink.of(SorceryPlayers.view(player).flash(), player.level().getGameTime()) : SpecialSeal.Ink.NONE;
    }

    /**
     * What this special takes from the Focus, for one that Focus makes something of. The Zone special takes none: it has beads only when it is a
     * Black Flash, as every other that is one.
     */
    private static List<SpecialFrame.Piece> beads(Player player, SpecialMove move, boolean aBlackFlash) {
        SpecialCard card = SpecialCard.of(move);
        boolean takesFocus = SorceryPlayers.view(player).styleStep().isAtLeast(SorceryConfig.SPECIAL.energyFrom()) && card.turnsWithFocus()
            && FlashReady.iconInTheZone(player, move).isEmpty();
        if (!takesFocus && !aBlackFlash) {
            return List.of();
        }
        int count = card.price() == SpecialCard.Price.THE_WHOLE_FOCUS ? SpecialSeal.BEADS : SpecialSeal.beadsFor(SpecialCharge.priceOfALeap(move == SpecialMove.CHASE_OFF, false));
        return SpecialSeal.beads(count, aBlackFlash ? SpecialSeal.Bead.FREE : FlashReady.hasFocusFor(player, move) ? SpecialSeal.Bead.ENOUGH : SpecialSeal.Bead.TOO_LITTLE);
    }

    /** The keys that give a Black Flash: while the gauge is full, and for as long as the Zone lasts. While it fills nothing stands there. */
    private static List<SpecialFrame.Piece> stamps(PlayerPatch<?> patch, FightingStyle style) {
        SorceryView view = SorceryPlayers.view(patch.getOriginal());
        if (!STAMPS.isOn() || SpecialPress.styleInHand(patch).isEmpty() || !view.flash().isLocked(patch.getOriginal().level().getGameTime()) && !view.inZone()) {
            return List.of();
        }
        return SealStamps.pieces(SealStamps.states(SealStamps.ways(style, ZoneForm.shown(patch.getOriginal()).isPresent()), view.flash().usedUp(), way -> FlashReady.isReady(patch, way, style)));
    }

    /**
     * What the frame says about the move a press gives now. A special that would be a Black Flash does not burn: the Black Flash
     * comes in place of the strengthened form, and the glow says so.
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

    /**
     * The window with a sign in it: in color while a press works, darker behind chains, else gray.
     *
     * @param isBitten with the bites of {@link SpecialFrame} out of it. The sign is drawn whole over them, so that none takes a part of it away
     */
    private static void drawWindow(GuiGraphics graphics, FightingStyle style, SpecialWindow.State state, boolean isBitten, ResourceLocation icon, boolean works,
            boolean waits, int x, int y) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (isBitten) {
            SpecialWindow.drawBitten(graphics, style, state, x, y);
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
     * The ink of the gauge stays: it runs on while he blocks.
     */
    private static void drawZone(GuiGraphics graphics, FightingStyle style, ZoneReady zone, SpecialSeal.Ink ink, int sinceBegun, int x, int y) {
        SpecialWindow.State state = zone.isThere() ? SpecialWindow.State.USED : SpecialWindow.stateOf(sinceBegun, false);
        drawWindow(graphics, style, state, ink.isFull(), SpecialIcons.zone(style), zone.isThere(), zone.rests(), x, y);
        drawPieces(graphics, SpecialSeal.ring(ink, ink.isFull()), x, y);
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
