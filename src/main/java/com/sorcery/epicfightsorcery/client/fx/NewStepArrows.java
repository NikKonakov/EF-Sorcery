package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * A player has reached a new step: yellow and green arrows of small blocks shoot up round him, over two rings on the floor.
 * Who has the camera in his own eyes would stand inside them, so for him they rise at both sides of his view.
 */
final class NewStepArrows implements DrawnEffect {

    private static final int ARROWS = 20;
    private static final int SPARKS = 30;
    private static final float WAVE_LASTS = 0.42F;
    private static final float SECOND_WAVE = 0.12F;
    /** The blocks of one arrow, from its tip down: to the side, up, and 1 for the bright ones in its middle. */
    private static final int[][] SHAPE = {{0, 4, 1}, {-1, 3, 0}, {0, 3, 1}, {1, 3, 0}, {-2, 2, 0}, {-1, 2, 0}, {0, 2, 1}, {1, 2, 0}, {2, 2, 0}, {0, 1, 0}, {0, 0, 0}};
    /** For his own eyes: to the side and how high it goes, in blocks. */
    private static final double[][] BESIDE_HIS_VIEW = {{-0.95, 1.35}, {0.92, 1.4}, {-1.32, 1.6}, {1.28, 1.5}, {-0.72, 1.1}, {0.70, 1.15}, {-1.12, 1.75}, {1.5, 1.7}, {-1.55, 1.3}, {1.05, 1.8}};

    /**
     * @param begins seconds after the start
     * @param from   seen from his feet
     * @param rises  blocks
     * @param size   of one of its blocks
     * @param turned radians at the start; it turns to the camera while it rises
     */
    private record Arrow(EffectColors colors, double begins, double lasts, Vec3 from, double rises, double size, double turned) {}

    private record Spark(EffectColors colors, double begins, double lasts, Vec3 from, double rises) {}

    private final Vec3 feet;
    private final boolean fromHisEyes;
    private final List<Arrow> arrows = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();

    private NewStepArrows(Entity player, boolean fromHisEyes) {
        this.feet = player.position();
        this.fromHisEyes = fromHisEyes;
        RandomSource random = RandomSource.create();
        if (fromHisEyes) {
            Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
            Vec3 right = Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F);
            for (int i = 0; i < BESIDE_HIS_VIEW.length; i++) {
                Vec3 from = ahead.scale(1.75).add(right.scale(BESIDE_HIS_VIEW[i][0])).add(0.0, 0.25 + 0.1 * (i % 3), 0.0);
                arrows.add(new Arrow(colorOf(i), 0.035 * i, 0.66, from, BESIDE_HIS_VIEW[i][1], 0.032, random.nextDouble() - 0.5));
            }
        } else {
            for (int i = 0; i < ARROWS; i++) {
                double angle = i * 2.4 + between(random, -0.3, 0.3);
                double away = 0.62 * between(random, 0.75, 1.15);
                arrows.add(new Arrow(colorOf(i), 0.55 * Math.pow((double) i / ARROWS, 1.3), between(random, 0.50, 0.72),
                    new Vec3(Math.sin(angle) * away, between(random, 0.05, 0.6), Math.cos(angle) * away), 2.0 * between(random, 0.8, 1.2),
                    0.058 * between(random, 0.8, 1.25), random.nextDouble() - 0.5));
            }
            for (int i = 0; i < SPARKS; i++) {
                sparks.add(new Spark(colorOf(i), 0.5 * random.nextDouble(), 0.7,
                    new Vec3(between(random, -0.8, 0.8), 0.1, between(random, -0.8, 0.8)), between(random, 1.2, 2.4)));
            }
        }
    }

    /** At this player, or at nobody when the client does not know him any more. */
    static void at(@Nullable Entity player) {
        if (player == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean himself = player == minecraft.player;
        if (himself) {
            ScreenSigns.newStep();
        }
        if (EffectSwitches.NEW_STEP.isOn()) {
            DrawnEffects.start(new NewStepArrows(player, himself && minecraft.options.getCameraType().isFirstPerson()), 0.0F);
        }
    }

    private static EffectColors colorOf(int which) {
        return which % 2 == 0 ? EffectColors.STEP_GREEN : EffectColors.STEP_YELLOW;
    }

    private static double between(RandomSource random, double least, double most) {
        return least + (most - least) * random.nextDouble();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        boolean goesOn = false;
        if (!fromHisEyes) {
            wave(brush, false, seconds, 1.25, 0.30);
            wave(brush, true, seconds - SECOND_WAVE, 1.0, 0.24);
            goesOn = seconds < SECOND_WAVE + WAVE_LASTS;
        }
        for (Arrow arrow : arrows) {
            goesOn |= seconds < arrow.begins() + arrow.lasts();
            double age = (seconds - arrow.begins()) / arrow.lasts();
            if (age >= 0.0 && age < 1.0) {
                draw(brush, arrow, age);
            }
        }
        for (Spark spark : sparks) {
            goesOn |= seconds < spark.begins() + spark.lasts();
            double age = (seconds - spark.begins()) / spark.lasts();
            if (age >= 0.0 && age < 1.0) {
                brush.block(feet.add(spark.from()).add(0.0, spark.rises() * age, 0.0), 0.05 * (1.0 - age), new Quaternionf().rotationY((float) (age * 5.0)), spark.colors());
            }
        }
        return goesOn;
    }

    private void draw(Brush brush, Arrow arrow, double age) {
        double risen = arrow.rises() * (1.0 - Math.pow(1.0 - age, 3.2));
        double size = arrow.size() * Math.min(1.0, 0.5 + age * arrow.lasts() / 0.05) * (age < 0.72 ? 1.0 : Math.max(0.05, (1.0 - age) / 0.28));
        double turned = brush.turnToTheView() + arrow.turned() * (1.0 - age);
        Quaternionf turn = new Quaternionf().rotationY((float) turned);
        Vec3 side = new Vec3(Math.cos(turned), 0.0, -Math.sin(turned));
        Vec3 foot = feet.add(arrow.from()).add(0.0, risen, 0.0);
        double tail = Math.pow(1.0 - age, 2.2) * arrow.rises() * 0.42;
        if (tail > 0.04) {
            brush.block(foot.add(0.0, -tail / 2.0, 0.0), size * 0.6, tail, turn, arrow.colors()::at, LightTexture.FULL_BRIGHT);
        }
        int hot = age < 0.25 ? 1 : 0;
        for (int[] block : SHAPE) {
            brush.block(foot.add(side.scale(block[0] * size)).add(0.0, block[1] * size, 0.0), size * 1.02, size * 1.02, turn,
                brightness -> arrow.colors().at(brightness + block[2] + hot), LightTexture.FULL_BRIGHT);
        }
    }

    private void wave(Brush brush, boolean green, float seconds, double widest, double depth) {
        double age = seconds / WAVE_LASTS;
        if (age >= 0.0 && age < 1.0) {
            double way = 1.0 - Math.pow(1.0 - age, 2.4);
            brush.wave(EffectSheet.stepWave(green, (int) (age * EffectSheet.WAVE_PICTURES)), feet.add(0.0, 0.12 + 0.5 * way, 0.0), new Vec3(0.0, 1.0, 0.0),
                0.3 + (widest - 0.3) * way, depth * (1.0 - 0.55 * age), 0.2);
        }
    }
}
