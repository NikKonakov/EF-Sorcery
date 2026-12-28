package com.sorcery.epicfightsorcery.client.book;

import java.util.Random;
import java.util.function.LongConsumer;

import com.sorcery.epicfightsorcery.client.book.window.BlackCrack;
import com.sorcery.epicfightsorcery.client.book.window.WindowArea;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The black lightning on an open book's Style page: asks {@link CrackClock} when one strikes and
 * {@link CrackTargets} what it strikes, and draws it. Where it hits the frame the window answers
 * ({@code window/StrikeEdge}). A hint, nothing else: it takes no click and no key.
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
    /** True while lightnings may be shown. */
    private boolean shown;

    /** @param testing true lets one strike after the other ({@code /sorcery test lightning}) */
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
        this.shown = diagram != null && allowed();
        // Read with every frame: the switch and Minecraft's "Hide Lightning Flashes" may change while the book is open.
        if (!this.shown || this.crack != null && now - this.began >= this.crack.lasts()) {
            this.crack = null;
        }
        int nameless = this.shown ? diagram.firstNameless() : -1;
        if (nameless >= 0 && this.clock.strikes(now, this.random)) {
            this.crack = new BlackCrack(TARGETS.next(diagram.xFrom(left - WindowArea.PAGE_X), diagram.yFrom(top - WindowArea.PAGE_Y),
                    nameless, this.random), window.shape());
            this.began = now;
            for (BlackCrack.Hit hit : this.crack.hits()) {
                if (hit.end().kind() == BlackCrack.Kind.FRAME) {
                    window.struck(this.random.nextLong(), hit.end().x(), hit.end().y(), now + hit.after());
                }
            }
        }
    }

    /** A server config has no values before the server has sent them. */
    static boolean allowed() {
        return !GhostTab.calm() && SorceryConfig.SPEC.isLoaded() && SorceryConfig.WORLD.hintsEnabled.get();
    }

    /** The lightning on the page: after the page's ground, and before the texts, the steps and the tabs. */
    void drawBehindTexts(GuiGraphics graphics, int left, int top) {
        this.draw(graphics, left, top, now -> {
            if (this.crack != null) {
                this.crack.drawOnPage(graphics::fill, now - this.began);
            }
        });
    }

    /** The lightning on the frame and the tabs: after the buttons. */
    void drawOverTabs(GuiGraphics graphics, int left, int top) {
        this.draw(graphics, left, top, now -> {
            if (this.crack != null) {
                this.crack.drawOnFrame(graphics::fill, now - this.began);
            }
        });
    }

    private void draw(GuiGraphics graphics, int left, int top, LongConsumer picture) {
        if (!this.shown) {
            return;
        }
        long now = Util.getMillis();
        graphics.pose().pushPose();
        graphics.pose().translate(left - WindowArea.PAGE_X, top - WindowArea.PAGE_Y, 0.0F);
        graphics.drawManaged(() -> picture.accept(now));
        graphics.pose().popPose();
    }
}
