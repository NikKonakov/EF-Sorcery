package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.FlashModel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec2;

/**
 * The edge of the player's own picture, as a small sheet of large pixels on which signs are painted anew in every frame. The
 * middle stays free, for there the enemy is; only the sparks before a Black Flash strike over it, for a moment. Shades are made as in old pixel art, by mixing pixels of a few colours in a pattern.
 * <p>
 * Where two signs meet, the stronger pixel stays.
 */
final class ScreenEdge {

    /** Rows of pixels from the top of the screen to its bottom; the columns follow from the shape of the screen. */
    static final int ROWS = 135;
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "screen_edge");
    /** The pattern in which a shade comes in: 4 times 4 thresholds, all different. */
    private static final int[] PATTERN = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    /** A closing edge, from thin to thick: the brightness of the colour, and how much of the world it covers, of 255. */
    private static final int[] CLOSING_TONES = {1, 2, 2, 3};
    private static final int[] CLOSING_COVERS = {107, 140, 199, 217};
    private static final int[] MARK_COVERS = {102, 140, 179, 204};
    private static final int TONGUE_COVERS = 235;
    private static final int TIP_COVERS = 179;
    private static final int BOLT_COVERS = 250;
    /** The heart covers more than the glow of the next piece and that more than its rim, which would else paint over it. */
    private static final int BOLT_GLOW_COVERS = 252;
    private static final int BOLT_HEART_COVERS = 255;

    /** Seconds that lightning from the side stands. */
    private static final double SIDE_BOLT_LASTS = 0.15;

    enum Side { LEFT, RIGHT, TOP, BOTTOM }

    @Nullable private DynamicTexture texture;
    private int columns;
    private int[] pixels = new int[0];
    private boolean painted;

    /** A clean sheet for this screen. */
    void begin(GuiGraphics graphics) {
        int fits = Math.max(1, Math.round((float) ROWS * graphics.guiWidth() / Math.max(1, graphics.guiHeight())));
        if (texture == null || fits != columns) {
            columns = fits;
            pixels = new int[columns * ROWS];
            // The manager closes the older one of the same name.
            texture = new DynamicTexture(columns, ROWS, true);
            Minecraft.getInstance().getTextureManager().register(TEXTURE, texture);
        } else if (painted) {
            Arrays.fill(pixels, 0);
        }
        painted = false;
    }

    void end(GuiGraphics graphics) {
        NativeImage image = texture == null ? null : texture.getPixels();
        if (!painted || image == null) {
            return;
        }
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < columns; x++) {
                image.setPixelRGBA(x, y, pixels[y * columns + x]);
            }
        }
        texture.upload();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(TEXTURE, 0, 0, graphics.guiWidth(), graphics.guiHeight(), 0.0F, 0.0F, columns, ROWS, columns, ROWS);
        RenderSystem.disableBlend();
    }

    int columns() {
        return columns;
    }

    /**
     * The edge closes in from all sides.
     *
     * @param power 0 to 1
     * @param deep  how far it comes in at full power; 1 would nearly reach the middle
     */
    void closes(EffectColors colors, double power, double deep) {
        double begins = 1.42 - deep * power;
        double wide = Math.max(deep * power, 0.001);
        everywhere((x, y) -> Math.min(1.1, (Math.sqrt(4.0 * x * x + 4.2 * y * y) - begins) / wide) * power * 3.4, colors, CLOSING_COVERS);
    }

    /** A ring that runs over the picture. @param radius 1 = it touches the middle of each edge */
    void ring(EffectColors colors, double power, double radius) {
        everywhere((x, y) -> (1.0 - Math.abs(Math.sqrt(4.0 * x * x + 4.2 * y * y) - radius) / 0.16) * power * 3.4, colors, CLOSING_COVERS);
    }

    /**
     * A bow at one side: from there a blow came.
     *
     * @param toX where that side is, seen from the middle of the picture: 1 = right
     * @param toY the same downwards; together one long
     */
    void bow(EffectColors colors, double power, double toX, double toY) {
        double wide = 0.17 * power;
        everywhere((x, y) -> {
            double along = x * toX + y * toY + 0.85;
            double across = (x * toY - y * toX) * 0.75;
            return Math.min(1.1, (Math.sqrt(along * along + across * across) - 1.36 + wide) / 0.17) * Math.min(1.0, 0.3 + power) * 3.6;
        }, colors, MARK_COVERS);
    }

    private interface Shade {
        /** @return how strong it is at this place, both from -0.5 to 0.5 with the middle at 0; a whole number is one tone more */
        double at(double x, double y);
    }

    private void everywhere(Shade shade, EffectColors colors, int[] covers) {
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < columns; x++) {
                double strong = shade.at((x + 0.5) / columns - 0.5, (y + 0.5) / ROWS - 0.5);
                int tone = (int) Math.floor(strong + (PATTERN[(y & 3) * 4 + (x & 3)] + 0.5) / 16.0);
                if (tone > 0) {
                    int step = Math.min(tone, covers.length) - 1;
                    paint(x, y, colors.at(CLOSING_TONES[step]), covers[step]);
                }
            }
        }
    }

    /**
     * Pointed tongues along one edge, lower toward its middle: there are the hearts and the hotbar.
     *
     * @param power 0 to 1
     * @param deep  the share of the screen that the highest tongue reaches
     * @param wide  a tongue in pixels
     * @param sways whether they move like fire
     */
    void tongues(Side side, EffectColors colors, double power, double deep, double wide, boolean sways, double seconds) {
        boolean upright = side == Side.LEFT || side == Side.RIGHT;
        int along = upright ? ROWS : columns;
        double highest = deep * (upright ? columns : ROWS) * power;
        for (int i = 0; i < along; i++) {
            double place = along == 1 ? 0.0 : (double) i / (along - 1);
            double share = upright ? Math.pow(Math.sin(Math.PI * place), 0.45) : Math.pow(Math.clamp((Math.abs(2.0 * place - 1.0) - 0.34) / 0.5, 0.0, 1.0), 0.8);
            double height = share * highest * Math.max(tongue(i, side, wide, sways, seconds, 0), 0.62 * tongue(i, side, wide * 0.62, sways, seconds, 1));
            for (int q = 0; q < height; q++) {
                double inside = (height - q) / Math.max(highest, 0.001);
                int tone = inside < 0.10 ? 0 : inside < 0.30 ? 1 : inside < 0.62 ? 2 : inside < 0.85 ? 3 : 4;
                int x = upright ? (side == Side.LEFT ? q : columns - 1 - q) : i;
                int y = upright ? i : (side == Side.TOP ? q : ROWS - 1 - q);
                paint(x, y, colors.at(tone), tone == 0 ? TIP_COVERS : TONGUE_COVERS);
            }
        }
    }

    /** @return the height of the row of tongues here, 0 to 1. Each has its own, and in fire a new one some ten times a second */
    private static double tongue(int at, Side side, double wide, boolean sways, double seconds, int row) {
        double place = (at + side.ordinal() * 13 + (sways ? 1.2 * Math.sin(seconds * 7.0 + at * 0.11) : 0.0)) / wide;
        int which = (int) Math.floor(place);
        double fromItsMiddle = 2.0 * Math.abs(place - which - 0.5);
        int turn = sways ? (int) (seconds * 10.0) : 0;
        int mixed = (which * 73856093 ^ (turn + 1) * 19349663 ^ (row * 7 + side.ordinal() + 1) * 83492791) >>> 7 & 1023;
        return (0.45 + 0.55 * mixed / 1023.0) * Math.pow(Math.max(0.0, 1.0 - fromItsMiddle), 0.625);
    }

    /**
     * The gauge of Black Flash: bolts out of the corners along the edges, a black heart in red. They stand for a tenth of a second
     * and are then others.
     *
     * @param stage thin ones in the lower corners, then thicker ones in all four, the lower ones the longer, then they run toward
     *              each other along the edges and never meet: a closed frame would be no lightning
     * @param share 0 to 1, how far they have grown in this stage; of a locked gauge the time that is left
     */
    void bolts(FlashModel.Stage stage, double share, double seconds) {
        boolean thin = stage == FlashModel.Stage.LOWER_CORNERS;
        boolean locked = stage == FlashModel.Stage.LOCKED;
        RandomSource random = RandomSource.create();
        for (int corner = thin ? 2 : 0; corner < 4; corner++) {
            for (int way = 0; way < 2; way++) {
                random.setSeed((long) (seconds * 10.0) * 341873128712L + (corner * 2L + way) * 132897987541L);
                random.nextFloat();
                boolean lower = corner >= 2;
                double length = thin ? ROWS * (0.12 + 0.30 * share) * (way == 0 ? 1.0 : 0.8)
                    : locked ? (way == 0 ? columns : ROWS) * 0.5 * (0.16 + 0.50 * share)
                    : ROWS * (lower ? 0.42 + 0.10 * share : 0.08 + 0.40 * share);
                double aside = ROWS * (thin ? 0.035 : locked ? 0.07 : 0.06);
                bolt(corner % 2 == 1, lower, way == 0, new Course(0.0, length * (0.88 + 0.16 * random.nextDouble()), 0.0, aside), thin ? 1.0 : locked ? 2.0 : 1.5, false, random);
                if (locked) {
                    bolt(corner % 2 == 1, lower, way == 0, new Course(0.0, length * 0.5 * (0.88 + 0.16 * random.nextDouble()), 0.0, aside), 1.0, false, random);
                }
            }
        }
    }

    /**
     * Lightning that strikes in from the left and the right edge and is gone at once: at a third of the gauge one at a time, then one side
     * after the other and forked, at a full gauge from both sides, twice in quick succession. Whoever sees himself from behind looks at the
     * middle, and the corners alone are too far out.
     */
    void sideBolts(FlashModel.Stage stage, double share, double seconds) {
        boolean first = stage == FlashModel.Stage.LOWER_CORNERS;
        boolean locked = stage == FlashModel.Stage.LOCKED;
        double every = first ? 1.1 : locked ? 0.62 : 1.0;
        double reach = ROWS * (first ? 0.20 + 0.06 * share : locked ? 0.36 : 0.27 + 0.07 * share);
        RandomSource random = RandomSource.create();
        for (int beat = 0; beat < (first ? 1 : 2); beat++) {
            double since = seconds - beat * (locked ? 0.20 : 0.5);
            long which = (long) Math.floor(since / every);
            double age = since - which * every;
            for (int side = 0; side < 2 && age < SIDE_BOLT_LASTS; side++) {
                if (!locked && side != (first ? Math.floorMod(which, 2L) : beat)) {
                    continue;
                }
                long number = which * 341873128712L + (beat * 2L + side) * 132897987541L;
                random.setSeed(number);
                random.nextFloat();
                double height = ROWS * (0.22 + 0.40 * random.nextDouble());
                // Three pictures: whole, a little shorter, then only a thin rest at the edge. It stays white to the end.
                int picture = (int) (age / SIDE_BOLT_LASTS * 3.0);
                double length = reach * (picture == 0 ? 1.0 : picture == 1 ? 0.85 : 0.5);
                double wide = (first ? 1.4 : locked ? 2.4 : 1.8) * (picture < 2 ? 1.0 : 0.5);
                random.setSeed(number + picture + 1);
                random.nextFloat();
                bolt(side == 1, false, true, new Course(0.0, length, height, ROWS * 0.11), wide, true, random);
                if (!first) {
                    double fork = height + ROWS * (random.nextBoolean() ? 0.05 : -0.13);
                    bolt(side == 1, false, true, new Course(length * 0.22, length * 0.8, fork, ROWS * 0.15), wide * 0.6, true, random);
                }
            }
        }
    }

    /**
     * Lightning in all directions from one place, over the middle too: it stands for a few pictures and is gone.
     *
     * @param onPaper the picture behind it is bright: then it is black inside, else white
     */
    void spark(ScreenSpark spark, boolean onPaper, long seed) {
        RandomSource random = RandomSource.create(seed * 341873128712L + spark.fromTheEnd() * 132897987541L);
        random.nextFloat();
        double turned = random.nextDouble() * Math.PI;
        double large = Math.min(1.0, spark.reach());
        for (int i = 0; i < spark.bolts(); i++) {
            double angle = turned + 2.0 * Math.PI * (i + 0.6 * random.nextDouble()) / spark.bolts();
            // The screen is wider than high.
            double length = ROWS * spark.reach() * (0.55 + 0.6 * random.nextDouble()) * (Math.abs(Math.cos(angle)) > 0.6 ? 1.25 : 0.8);
            double wide = (1.2 + 2.0 * large) * (0.8 + 0.4 * random.nextDouble());
            Vec2 from = new Vec2((float) (spark.x() * columns), (float) (spark.y() * ROWS));
            List<Vec2> bolt = across(from, angle, length, wide, 4.0 + 7.0 * large, onPaper, random);
            for (int fork = 0; fork < (large > 0.5 ? 2 : 1); fork++) {
                double aside = angle + (0.7 + 0.5 * random.nextDouble()) * (random.nextBoolean() ? 1.0 : -1.0);
                across(bolt.get(1 + random.nextInt(bolt.size() - 1)), aside, length * 0.42, 0.8 + 0.9 * large, 3.0 + 3.0 * large, onPaper, random);
            }
        }
    }

    /** A bolt from one pixel in any direction, ever thinner. @return its corners */
    private List<Vec2> across(Vec2 from, double angle, double length, double wide, double jagged, boolean onPaper, RandomSource random) {
        List<Vec2> corners = new ArrayList<>(List.of(from));
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double turn = random.nextBoolean() ? 1.0 : -1.0;
        double along = 0.0;
        double x = from.x;
        double y = from.y;
        while (along < length) {
            double to = Math.min(length, along + 6.0 + 15.0 * Math.pow(random.nextDouble(), 1.5));
            // Long and short pieces, now and then two to the same side: an even zigzag looks like a saw.
            double aside = to < length ? turn * jagged * (0.15 + 1.05 * random.nextDouble()) : 0.0;
            turn = random.nextFloat() < 0.75F ? -turn : turn;
            double nextX = from.x + cos * to - sin * aside;
            double nextY = from.y + sin * to + cos * aside;
            int pixels = (int) Math.ceil(Math.max(1.0, Math.max(Math.abs(nextX - x), Math.abs(nextY - y))));
            for (int i = 0; i < pixels; i++) {
                double share = (double) i / pixels;
                dot((int) (x + (nextX - x) * share), (int) (y + (nextY - y) * share), wide * (1.0 - 0.85 * (along + (to - along) * share) / length), onPaper);
            }
            along = to;
            x = nextX;
            y = nextY;
            corners.add(new Vec2((float) x, (float) y));
        }
        return corners;
    }

    private void dot(int x, int y, double wide, boolean onPaper) {
        int reach = (int) Math.ceil(wide + 1.0);
        double heart = wide < 0.45 ? 0.0 : wide * 0.5;
        for (int b = -reach; b <= reach; b++) {
            for (int a = -reach; a <= reach; a++) {
                double away = a * a + b * b - 0.3;
                if (heart > 0.0 && away <= heart * heart) {
                    paint(x + a, y + b, EffectColors.BLACK_FLASH.at(onPaper ? 0 : 4), BOLT_HEART_COVERS);
                } else if (away <= wide * wide) {
                    paint(x + a, y + b, EffectColors.BLACK_FLASH.at(onPaper ? 2 : 3), BOLT_GLOW_COVERS);
                } else if (away <= (wide + 1.0) * (wide + 1.0)) {
                    paint(x + a, y + b, EffectColors.BLACK_FLASH.at(onPaper ? 3 : 2), BOLT_COVERS);
                }
            }
        }
    }

    /**
     * Where a bolt runs, in pixels.
     *
     * @param from   along the edge or away from it, where it begins
     * @param to     where it ends
     * @param beside how far beside that line all of it lies
     * @param jagged how far it goes to and fro
     */
    private record Course(double from, double to, double beside, double jagged) {}

    /**
     * @param level it runs along the upper or lower edge, else along the left or right one
     * @param hot   white inside, else black
     */
    private void bolt(boolean right, boolean lower, boolean level, Course course, double wide, boolean hot, RandomSource random) {
        double length = course.to();
        double farthestAside = course.jagged();
        double from = course.from();
        double aside = farthestAside * random.nextDouble();
        while (from < length) {
            double to = Math.min(length, from + 3.5 + 5.5 * random.nextDouble());
            double nextAside = Math.abs(aside + (random.nextBoolean() ? 1.0 : -1.0) * (0.4 + 0.6 * random.nextDouble()) * farthestAside * 0.85);
            if (nextAside > farthestAside * 1.15) {
                // Thrown back and not stopped there: a bolt has no straight pieces.
                nextAside = farthestAside * 2.3 - nextAside;
            }
            int pixels = (int) Math.ceil(Math.max(to - from, Math.abs(nextAside - aside)));
            for (int i = 0; i < pixels; i++) {
                double share = (double) i / pixels;
                int along = (int) (from + (to - from) * share);
                int across = (int) (course.beside() + aside + (nextAside - aside) * share);
                // Thinner toward its end, where only the glow is left.
                double heart = wide * (1.0 - 0.8 * along / length);
                int reach = (int) Math.ceil(heart) + 1;
                for (int b = -reach; b <= reach; b++) {
                    double away = Math.abs(b + 0.5) - 0.5;
                    if (away <= heart + 0.5) {
                        int a = across + b;
                        int x = level ? along : a;
                        int y = level ? a : along;
                        boolean inHeart = away < heart - 0.5;
                        paint(right ? columns - 1 - x : x, lower ? ROWS - 1 - y : y, EffectColors.BLACK_FLASH.at(inHeart ? hot ? 4 : 0 : away < heart ? 3 : 2), inHeart ? BOLT_HEART_COVERS : BOLT_COVERS);
                    }
                }
            }
            from = to;
            aside = nextAside;
        }
    }

    /**
     * One pixel; outside of the sheet nothing happens.
     *
     * @param color  as 0xRRGGBB
     * @param covers how much of the world it covers, of 255
     */
    void paint(int x, int y, int color, int covers) {
        if (x < 0 || y < 0 || x >= columns || y >= ROWS || pixels[y * columns + x] >>> 24 > covers) {
            return;
        }
        // The game's images have blue first.
        pixels[y * columns + x] = covers << 24 | (color & 255) << 16 | color & 0xFF00 | color >> 16 & 255;
        painted = true;
    }
}
