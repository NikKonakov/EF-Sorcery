package com.sorcery.epicfightsorcery.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.LongConsumer;

import com.sorcery.epicfightsorcery.client.book.window.BlackCrack;
import com.sorcery.epicfightsorcery.client.book.window.FrameWound;
import com.sorcery.epicfightsorcery.client.book.window.WindowArea;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The black lightning on an open book's Style page: asks {@link CrackClock} when one strikes and
 * {@link CrackTargets} what it strikes, and draws it and the wounds it leaves in the frame. A hint,
 * nothing else: it takes no click and no key.
 */
final class CrackView {

    /** Shared by all openings of the book: how long until the next one, and which parts it struck lately. */
    private static final CrackClock USUAL = CrackClock.usual(new Random());
    private static final CrackTargets TARGETS = new CrackTargets();

    /** The wounds in the Style page's frame that are not healed yet. Shared too: they go on healing while the book is closed. */
    private static final List<Wound> WOUNDS = new ArrayList<>();

    /** @param since when it was hit */
    private record Wound(FrameWound cracks, long since) {
    }

    private final Random random = new Random();
    private final CrackClock clock;
    /** True while the Style page with its diagram is on the screen, so that a new visit is noticed. */
    private boolean pageOpen;
    /** The lightning on the screen, or null, and when it began. */
    private BlackCrack crack;
    private long began;
    /** True while the lightning and the wounds are shown. */
    private boolean shown;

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
        this.shown = diagram != null && allowed();
        WOUNDS.removeIf(wound -> now - wound.since() >= FrameWound.LASTS);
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
                    WOUNDS.add(new Wound(new FrameWound(this.random.nextLong(), hit.end().x(), hit.end().y(), window.shape()), now + hit.after()));
                }
            }
        }
    }

    /** A server config has no values before the server has sent them. */
    static boolean allowed() {
        return !GhostTab.calm() && SorceryConfig.SPEC.isLoaded() && SorceryConfig.HINTS_ENABLED.get();
    }

    /** The wounds in the frame and the lightning on the page: after the frame, and before the texts, the steps and the tabs. */
    void drawBehindTexts(GuiGraphics graphics, int left, int top) {
        this.draw(graphics, left, top, now -> {
            for (Wound wound : WOUNDS) {
                wound.cracks().draw(graphics::fill, now - wound.since());
            }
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
