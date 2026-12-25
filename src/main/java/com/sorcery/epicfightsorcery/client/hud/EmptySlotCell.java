package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.EmptySlotClient;
import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiElement;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import yesman.epicfight.api.utils.math.Vec2i;
import yesman.epicfight.config.ClientConfig;

/**
 * Draws the empty slot ({@code hotbar/EmptySlot}) beside the hotbar, for whoever has one.
 * {@link EmptySlotPlace} works out where. It is an element
 * of the interface like the bars, so a player whose hotbar looks different can move it with F7.
 */
public final class EmptySlotCell {
    private EmptySlotCell() {}

    /**
     * The picture: two cells, one below the other, first at rest and then chosen. A fist in a red
     * thread, in the colors of the book and the paper talisman (the author's pick of 2026-12-25).
     */
    private static final ResourceLocation PICTURE =
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "textures/gui/hud/empty_slot.png");
    static final int PICTURE_CELLS = 2;
    /**
     * A cell of the picture has one row more than the place of the slot: the lower line of the
     * bright frame. Beside the hotbar the screen ends above it, as with Minecraft's own frame;
     * anywhere else the frame is closed.
     */
    static final int PICTURE_HEIGHT = EmptySlotPlace.HEIGHT + 1;

    /** Epic Fight's stamina bar, and how far below its set place it is drawn while it is seen ({@code BattleModeGui}). */
    private static final int STAMINA_WIDTH = 118;
    private static final int STAMINA_HEIGHT = 4;
    private static final int STAMINA_LOWER = 4;

    private static UiElement cell;

    /** Called once, from {@link EmptySlotClient}. */
    public static void register() {
        cell = UiBuilder.element("empty_slot")
            .name("ui.epicfight_sorcery.empty_slot")
            .about("ui.epicfight_sorcery.empty_slot.about")
            .size(EmptySlotPlace.WIDTH, EmptySlotPlace.HEIGHT)
            .place(EmptySlotCell::usualPlace)
            .clearOf(EmptySlotCell::staminaBar)
            .shownWhen(EmptySlotClient::isThere)
            .above(VanillaGuiLayers.HOTBAR)
            .draw(EmptySlotCell::draw)
            .register();
    }

    private static UiPlace.Corner usualPlace(UiSize screen, UiSize element) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        boolean rightHanded = player == null || player.getMainArm() == HumanoidArm.RIGHT;
        boolean offhand = !rightHanded && !player.getOffhandItem().isEmpty();
        boolean indicator = rightHanded && minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR;
        return EmptySlotPlace.on(screen, element, offhand, indicator);
    }

    /**
     * Epic Fight's stamina bar in battle mode. On a narrow screen it reaches under the usual place
     * of the empty slot, and it is not seen while a player with full stamina moves the slot.
     */
    private static HudBox staminaBar(UiSize screen) {
        Vec2i stamina = ClientConfig.getStaminaPosition();
        return new HudBox(stamina.x, stamina.y + STAMINA_LOWER, STAMINA_WIDTH, STAMINA_HEIGHT);
    }

    /** True when the player hid the cell with F7. A choice nobody can see is not offered: {@link EmptySlotClient}. */
    public static boolean isHidden() {
        return cell.isHidden();
    }

    private static void draw(GuiGraphics graphics, UiSize size) {
        int cellOfPicture = EmptySlotClient.isChosen() ? 1 : 0;
        RenderSystem.enableBlend();
        // blit(picture, x, y, start in the picture, size to draw, size of the whole picture)
        graphics.blit(PICTURE, 0, 0, 0.0F, (float) cellOfPicture * PICTURE_HEIGHT, EmptySlotPlace.WIDTH, PICTURE_HEIGHT,
            EmptySlotPlace.WIDTH, PICTURE_CELLS * PICTURE_HEIGHT);
        RenderSystem.disableBlend();
    }
}
