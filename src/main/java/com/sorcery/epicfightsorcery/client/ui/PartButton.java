package com.sorcery.epicfightsorcery.client.ui;

import net.minecraft.network.chat.Component;

/**
 * What a player can do to a part of the interface while F7 is open, one button each. A window has
 * them on its title bar ({@link WindowFrame}), every other part on a strip beside it
 * ({@link PartStrip}); both press the same button here, so a part behaves the same in either.
 * {@link UiElement#buttons} says which of them a part has, {@link UiElement#press} presses one and
 * saves what it changed in {@link HudPositions}.
 */
enum PartButton {
    /** Only on a part with several looks, {@link UiBuilder#look}. */
    PREVIOUS_LOOK {
        @Override
        UiIcon icon(UiElement part) {
            return UiIcon.PREVIOUS;
        }

        @Override
        Component hint(UiElement part, UiSize screen) {
            return lookHint(part);
        }

        @Override
        void change(UiElement part, UiSize screen) {
            part.changeLook(false, screen);
        }
    },
    NEXT_LOOK {
        @Override
        UiIcon icon(UiElement part) {
            return UiIcon.NEXT;
        }

        @Override
        Component hint(UiElement part, UiSize screen) {
            return lookHint(part);
        }

        @Override
        void change(UiElement part, UiSize screen) {
            part.changeLook(true, screen);
        }
    },
    SMALLER {
        @Override
        UiIcon icon(UiElement part) {
            return UiIcon.SMALLER;
        }

        @Override
        Component hint(UiElement part, UiSize screen) {
            return words("smaller", HudSpots.sizePercent(part.size(screen)));
        }

        @Override
        boolean enabled(UiElement part, UiSize screen) {
            return part.canStep(screen, false);
        }

        @Override
        void change(UiElement part, UiSize screen) {
            part.changeSize(screen, false);
        }
    },
    LARGER {
        @Override
        UiIcon icon(UiElement part) {
            return UiIcon.LARGER;
        }

        @Override
        Component hint(UiElement part, UiSize screen) {
            return words("larger", HudSpots.sizePercent(part.size(screen)));
        }

        @Override
        boolean enabled(UiElement part, UiSize screen) {
            return part.canStep(screen, true);
        }

        @Override
        void change(UiElement part, UiSize screen) {
            part.changeSize(screen, true);
        }
    },
    /** Back to the usual place, size and look. */
    RESET {
        @Override
        UiIcon icon(UiElement part) {
            return UiIcon.RESET;
        }

        @Override
        Component hint(UiElement part, UiSize screen) {
            return words("reset");
        }

        @Override
        boolean enabled(UiElement part, UiSize screen) {
            return HudPositions.isChanged(part.id());
        }

        @Override
        void change(UiElement part, UiSize screen) {
            HudPositions.reset(part.id());
        }
    },
    /** Fewer lines, or all of them again. Only on an element with {@link UiBuilder#hasShortView}. */
    VIEW {
        @Override
        UiIcon icon(UiElement part) {
            return HudPositions.isShort(part.id()) ? UiIcon.UNFOLD : UiIcon.FOLD;
        }

        @Override
        Component hint(UiElement part, UiSize screen) {
            return words(HudPositions.isShort(part.id()) ? "full_view" : "short_view");
        }

        /** Off while only the title bar is seen: a press would change nothing the player sees. */
        @Override
        boolean enabled(UiElement part, UiSize screen) {
            return !HudPositions.isMinimized(part.id());
        }

        @Override
        void change(UiElement part, UiSize screen) {
            HudPositions.setShort(part.id(), !HudPositions.isShort(part.id()));
        }
    },
    /** Only the title bar stays, or the window opens again in the view it had. */
    MINIMIZE {
        @Override
        UiIcon icon(UiElement part) {
            return HudPositions.isMinimized(part.id()) ? UiIcon.RESTORE : UiIcon.MINIMIZE;
        }

        @Override
        Component hint(UiElement part, UiSize screen) {
            return words(HudPositions.isMinimized(part.id()) ? "restore" : "minimize");
        }

        @Override
        void change(UiElement part, UiSize screen) {
            HudPositions.setMinimized(part.id(), !HudPositions.isMinimized(part.id()));
        }
    },
    /**
     * Nothing of the part stays in the game. While F7 is open a dim ghost of it is still at its
     * place, and there the same button brings it back.
     */
    HIDE {
        @Override
        UiIcon icon(UiElement part) {
            boolean hidden = part.isHidden();
            if (part.isWindow()) {
                return hidden ? UiIcon.SHOWN : UiIcon.CLOSE;
            }
            return hidden ? UiIcon.HIDDEN : UiIcon.SHOWN;
        }

        @Override
        Component hint(UiElement part, UiSize screen) {
            return words(part.isHidden() ? "show" : "hide", part.name());
        }

        @Override
        void change(UiElement part, UiSize screen) {
            HudPositions.setHidden(part.id(), !part.isHidden());
        }
    },
    /** Shows or hides the part that covers the whole screen and says the same as this one, {@link UiBuilder#wholeScreen}. */
    COMPANION {
        @Override
        UiIcon icon(UiElement part) {
            return part.companion().isHidden() ? UiIcon.EDGE_HIDDEN : UiIcon.EDGE;
        }

        @Override
        Component hint(UiElement part, UiSize screen) {
            return words(part.companion().isHidden() ? "show" : "hide", part.companion().name());
        }

        @Override
        void change(UiElement part, UiSize screen) {
            HudPositions.setHidden(part.companion().id(), !part.companion().isHidden());
        }
    };

    /** The sign it shows for this part right now. */
    abstract UiIcon icon(UiElement part);

    /** What pressing it does, for the mouse that rests on it. */
    abstract Component hint(UiElement part, UiSize screen);

    /** Changes the part, in memory only. */
    abstract void change(UiElement part, UiSize screen);

    boolean enabled(UiElement part, UiSize screen) {
        return true;
    }

    /** Of a hidden part only this is left: to bring it back, and what is about another part. */
    boolean worksWhileHidden() {
        return this == HIDE || this == COMPANION;
    }

    private static Component words(String lastWord, Object... values) {
        return Component.translatable("ui.epicfight_sorcery.part." + lastWord, values);
    }

    private static Component lookHint(UiElement part) {
        return words("look", part.lookName(part.lookIndex()), part.lookIndex() + 1, part.lookCount());
    }
}
