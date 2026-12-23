package com.sorcery.epicfightsorcery.client.book;

import java.util.Random;

import com.sorcery.epicfightsorcery.client.book.window.BlackCrack;
import com.sorcery.epicfightsorcery.client.book.window.WindowArea;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The black lightning on an open book's Style page: asks {@link CrackClock} when one strikes and
 * {@link CrackTargets} what it strikes, and draws it. A hint, nothing else: it takes no click and no key.
 */
final class CrackView {

    /** Shared by all openings of the book: how long until the next one, and which parts it struck lately. */
    private static final CrackClock USUAL = CrackClock.usual(new Random());
    private static final CrackTargets TARGETS = new CrackTargets();

    private final Random random = new Random();
    private final CrackClock clock;
    /** True while the Style page with its diagram is on the screen, so that a new visit is noticed. */
    private boolean pageOpen;
    /** The lightning on the screen, or null, and when it began. */
    private BlackCrack crack;
    private long began;

    /** @param testing true lets one strike after the other ({@code /sorcery debug crack}) */
    CrackView(boolean testing) {
        this.clock = testing ? CrackClock.testing(this.random) : USUAL;
    }

    /**
     * Once per frame, before the drawing.
     *
     * @param diagram the Style page's diagram, or null while another page is open or a Human looks at it
     * @param window  the Style page's window
     * @param left    the page's corner on the screen
     * @param top     the same
     */
    void update(StepDiagramView diagram, BookWindow window, int left, int top) {
        long now = Util.getMillis();
        if (diagram != null && !this.pageOpen) {
            this.clock.pageOpened(now);
        }
        this.pageOpen = diagram != null;
        // Read with every frame: the switch and Minecraft's "Hide Lightning Flashes" may change while the book is open.
        if (diagram == null || !allowed() || this.crack != null && now - this.began >= this.crack.lasts()) {
            this.crack = null;
        }
        int nameless = diagram == null ? -1 : diagram.firstNameless();
        if (nameless >= 0 && allowed() && this.clock.strikes(now, this.random)) {
            this.crack = new BlackCrack(TARGETS.next(diagram.xFrom(left - WindowArea.PAGE_X), diagram.yFrom(top - WindowArea.PAGE_Y),
                    nameless, this.random), window.shape());
            this.began = now;
        }
    }

    /** A server config has no values before the server has sent them. */
    static boolean allowed() {
        return !GhostTab.calm() && SorceryConfig.SPEC.isLoaded() && SorceryConfig.HINTS_ENABLED.get();
    }

    /** The part on the page: after the page's ground and before its texts and steps. */
    void drawOnPage(GuiGraphics graphics, int left, int top) {
        this.draw(graphics, left, top, true);
    }

    /** The part on the frame and the tabs: after the buttons. */
    void drawOnFrame(GuiGraphics graphics, int left, int top) {
        this.draw(graphics, left, top, false);
    }

    private void draw(GuiGraphics graphics, int left, int top, boolean page) {
        if (this.crack == null) {
            return;
        }
        long since = Util.getMillis() - this.began;
        graphics.pose().pushPose();
        graphics.pose().translate(left - WindowArea.PAGE_X, top - WindowArea.PAGE_Y, 0.0F);
        graphics.drawManaged(() -> {
            if (page) {
                this.crack.drawOnPage(graphics::fill, since);
            } else {
                this.crack.drawOnFrame(graphics::fill, since);
            }
        });
        graphics.pose().popPose();
    }
}
