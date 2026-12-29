package com.sorcery.epicfightsorcery.client.fx;

import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A special that carries the whole body: speed lines round him while he really is fast, so a rush that a wall stops has none. */
final class RushLines implements DrawnEffect {

    private final MoveClip move;
    private final AirLook look;
    private final BodyLines lines;

    static void at(@Nullable Entity player, Optional<ResourceLocation> clip) {
        if (EffectSwitches.RUSH_LINES.isOn()) {
            MoveClip.of(player, clip).ifPresent(move -> DrawnEffects.start(new RushLines(move), 0.0F));
        }
    }

    private RushLines(MoveClip move) {
        this.move = move;
        this.look = AirLook.of(move.player());
        this.lines = new BodyLines(look, move.player().getBbWidth(), move.player().getBbHeight());
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        Player player = move.player();
        move.playing();
        boolean goesOn = !move.isOver(seconds);
        if (goesOn) {
            lines.goesOn(player.getPosition(partialTick).add(0.0, player.getBbHeight() / 2.0, 0.0), seconds);
        }
        if (!move.isHidden(partialTick)) {
            Vec3 eyes = player.getEyePosition(partialTick);
            (LimbPlace.isHisOwnView(player) ? lines.lines(seconds, eyes) : lines.lines(seconds)).forEach(line -> line.draw(brush, look.colors()));
        }
        return goesOn || lines.isSeen(seconds);
    }
}
