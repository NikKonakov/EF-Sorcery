package com.sorcery.epicfightsorcery.client.ui;

import net.minecraft.network.chat.Component;

/**
 * The buttons on a window's title bar, as on a window of Windows (the author's request of
 * 2026-12-22). What each does is written here once: the title bar and the list on F7
 * ({@link ArrangeScreen}) press the same button, so both always show the same state. The state
 * itself is in {@link HudPositions} and is saved with every press.
 * <p>
 * A button's sign and words say what pressing it does, not how the window is now.
 */
enum WindowButton {
    /** Fewer lines, or all of them again. Only on an element with {@link UiBuilder#hasShortView}. */
    VIEW {
        @Override
        UiIcon icon(String id) {
            return HudPositions.isShort(id) ? UiIcon.UNFOLD : UiIcon.FOLD;
        }

        @Override
        String words(String id) {
            return HudPositions.isShort(id) ? "full_view" : "short_view";
        }

        /** Off while only the title bar is seen: a press would change nothing the player sees. */
        @Override
        boolean enabled(String id) {
            return !HudPositions.isMinimized(id);
        }

        @Override
        void change(String id) {
            HudPositions.setShort(id, !HudPositions.isShort(id));
        }
    },
    /** Only the title bar stays, or the window opens again in the view it had. */
    MINIMIZE {
        @Override
        UiIcon icon(String id) {
            return HudPositions.isMinimized(id) ? UiIcon.RESTORE : UiIcon.MINIMIZE;
        }

        @Override
        String words(String id) {
            return HudPositions.isMinimized(id) ? "restore" : "minimize";
        }

        @Override
        void change(String id) {
            HudPositions.setMinimized(id, !HudPositions.isMinimized(id));
        }
    },
    /** Nothing of the window stays. It comes back from the strip of {@link WindowsScreen} or from the list on F7. */
    HIDE {
        @Override
        UiIcon icon(String id) {
            return UiIcon.CLOSE;
        }

        @Override
        String words(String id) {
            return "hide";
        }

        @Override
        void change(String id) {
            HudPositions.setHidden(id, true);
        }
    };

    /** The sign it shows for this element right now. */
    abstract UiIcon icon(String id);

    /** The last word of the key in en_us.json for what pressing it does. */
    abstract String words(String id);

    abstract void change(String id);

    boolean enabled(String id) {
        return true;
    }

    Component hint(String id) {
        return Component.translatable("ui.epicfight_sorcery.window." + this.words(id));
    }

    /** Does it and saves it: a game closed right after must not lose it. */
    void press(String id) {
        if (this.enabled(id)) {
            this.change(id);
            HudPositions.save();
        }
    }
}
