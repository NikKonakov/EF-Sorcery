package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * The one texture of all effects, {@code textures/effect/effects.png}, and where in it each picture is. One texture means
 * that every effect of a frame is drawn in one go, however many there are.
 * <p>
 * It is pixel art without half transparent pixels: an effect goes away by getting smaller and by tearing into pixels, never by
 * fading. So nothing has to be sorted by its distance, and it looks like a part of the game's world. Only an afterimage is seen through
 * ({@link #SEEN_THROUGH}).
 */
final class EffectSheet extends RenderType {

    private static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "textures/effect/effects.png");
    private static final float WIDTH = 256.0F;
    private static final float HEIGHT = 512.0F;

    /**
     * How the sheet is drawn: with the shader of the game's particles, which shader packs know too, seen from both sides, and
     * hidden by what stands before it.
     */
    static final RenderType RENDER_TYPE = drawn("effects", false);
    /** The same for what the world is seen through; the game puts the nearest side last. */
    static final RenderType SEEN_THROUGH = drawn("effects_seen_through", true);

    /** The same for what is seen through walls: it does not ask what stands before it. */
    static final RenderType THROUGH_WALLS = drawn("effects_through_walls", false, NO_DEPTH_TEST);

    private static RenderType drawn(String name, boolean isSeenThrough) {
        return drawn(name, isSeenThrough, LEQUAL_DEPTH_TEST);
    }

    private static RenderType drawn(String name, boolean isSeenThrough, DepthTestStateShard depth) {
        return create(EpicFightSorcery.MOD_ID + ":" + name, DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS, 1536, false, isSeenThrough,
            CompositeState.builder()
                .setShaderState(new ShaderStateShard(GameRenderer::getParticleShader))
                .setTextureState(new TextureStateShard(FILE, false, false))
                .setTransparencyState(isSeenThrough ? TRANSLUCENT_TRANSPARENCY : NO_TRANSPARENCY)
                .setCullState(NO_CULL)
                .setLightmapState(LIGHTMAP)
                .setDepthTestState(depth)
                .createCompositeState(false));
    }

    /** A place in the sheet, in shares of its width and height. */
    record Cell(float left, float top, float right, float bottom) {

        private static Cell of(int x, int y, int width, int height) {
            return new Cell(x / WIDTH, y / HEIGHT, (x + width) / WIDTH, (y + height) / HEIGHT);
        }
    }

    /** Pictures of one hit, from the first moment to the last. */
    static final int HIT_PICTURES = 6;
    /** Pictures of a tongue of fire that dies. */
    static final int LICK_PICTURES = 6;
    /** Rows of blocks that a shock wave loses one after the other. */
    static final int WAVE_PICTURES = 6;

    /** Pictures of a flame that burns on. */
    static final int FLAME_PICTURES = 8;

    /** Blocks across the cracks, so that their pixels are as large as those of the floor. */
    static final double CRACKS_BLOCKS = 43.0 / 16.0;

    /** A plain white pixel, for whatever brings its colour itself. */
    static final Cell WHITE = Cell.of(244, 4, 1, 1);

    private static final int HIT_SIZE = 32;
    private static final int WAVE_LEFT = 192;
    private static final int WAVE_WIDTH = 48;
    private static final int WAVE_HEIGHT = 8;
    private static final int FIRE_TOP = 256;
    private static final int FIRE_SIZE = 16;
    private static final int LICKS_LEFT = 128;
    private static final int COATS_TOP = 288;
    private static final int COAT_SIZE = 32;
    private static final int BLADES_LEFT = 64;
    private static final int BLADE_WIDTH = 48;
    private static final int BLADE_HEIGHT = 12;
    private static final int VIOLET_WAVES_LEFT = 112;
    private static final int STEP_WAVES_LEFT = 176;
    private static final int CRACKS_TOP = 352;
    private static final int CRACKS_APART = 48;
    private static final int CRACKS_SIZE = 43;
    private static final int BLACK_CRACKS_TOP = 448;
    private static final int BLACK_CRACKS_APART = 64;
    private static final int BLACK_CRACKS_SIZE = 60;
    private static final int RASPBERRY_HITS_LEFT = 128;
    private static final int RASPBERRY_HITS_TOP = 448;
    private static final int RASPBERRY_HITS_A_ROW = 4;
    private static final int RASPBERRY_WAVES_TOP = 392;
    private static final int GLASS_TOP = 400;
    private static final int GLASS_APART = 48;
    private static final int GLASS_SIZE = 44;
    static final int GLASS_PICTURES = 4;

    private EffectSheet(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setUp, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setUp, clear);
        throw new UnsupportedOperationException("Only its constants are used; it extends RenderType because its parts are protected");
    }

    /**
     * The shape a style's blow leaves.
     *
     * @param focus in the blue of the Focus and not in the colour of the style
     */
    static Cell hit(FightingStyle style, boolean focus, int picture) {
        if (isRaspberry(style, focus)) {
            return Cell.of(RASPBERRY_HITS_LEFT + picture % RASPBERRY_HITS_A_ROW * HIT_SIZE, RASPBERRY_HITS_TOP + picture / RASPBERRY_HITS_A_ROW * HIT_SIZE, HIT_SIZE, HIT_SIZE);
        }
        return Cell.of(picture * HIT_SIZE, (row(style) + (focus ? FightingStyle.values().length : 0)) * HIT_SIZE, HIT_SIZE, HIT_SIZE);
    }

    /** The skin of a shock wave. Its upper edge is the rim that runs ahead. */
    static Cell wave(FightingStyle style, boolean focus, int picture) {
        if (isRaspberry(style, focus)) {
            return Cell.of(WAVE_LEFT, RASPBERRY_WAVES_TOP + picture * WAVE_HEIGHT, WAVE_WIDTH, WAVE_HEIGHT);
        }
        return Cell.of(WAVE_LEFT, ((focus ? FightingStyle.values().length : row(style)) * WAVE_PICTURES + picture) * WAVE_HEIGHT, WAVE_WIDTH, WAVE_HEIGHT);
    }

    /** The same in the violet of cursed energy. */
    static Cell energyWave(int picture) {
        return Cell.of(VIOLET_WAVES_LEFT, COATS_TOP + picture * WAVE_HEIGHT, WAVE_WIDTH, WAVE_HEIGHT);
    }

    /** Black cracks with red in them, where a Black Flash has gone into the ground. */
    static Cell blackCracks(boolean bright) {
        return Cell.of(bright ? 0 : BLACK_CRACKS_APART, BLACK_CRACKS_TOP, BLACK_CRACKS_SIZE, BLACK_CRACKS_SIZE);
    }

    /** The rings of a new step. */
    static Cell stepWave(boolean green, int picture) {
        return Cell.of(STEP_WAVES_LEFT, COATS_TOP + ((green ? WAVE_PICTURES : 0) + picture) * WAVE_HEIGHT, WAVE_WIDTH, WAVE_HEIGHT);
    }

    /** A pane of glass, from whole to broken all over. Between its lines most pixels are empty: one looks through it. */
    static Cell glass(int picture) {
        return Cell.of(picture * GLASS_APART, GLASS_TOP, GLASS_SIZE, GLASS_SIZE);
    }

    /** Cracks in the floor with energy in them. Its picture is {@link #CRACKS_BLOCKS} wide in the world. */
    static Cell cracks(boolean bright) {
        return Cell.of(bright ? 0 : CRACKS_APART, CRACKS_TOP, CRACKS_SIZE, CRACKS_SIZE);
    }

    /**
     * A small tongue of fire that dies.
     *
     * @param violet the fire of cursed energy and not the one of the Focus
     */
    static Cell lick(boolean violet, int picture) {
        return Cell.of(LICKS_LEFT + picture * FIRE_SIZE, FIRE_TOP + (violet ? FIRE_SIZE : 0), FIRE_SIZE, FIRE_SIZE);
    }

    /** A flame that burns on; after the last picture comes the first. */
    static Cell flame(boolean violet, int picture) {
        return Cell.of(picture % FLAME_PICTURES * FIRE_SIZE, FIRE_TOP + (violet ? FIRE_SIZE : 0), FIRE_SIZE, FIRE_SIZE);
    }

    /**
     * What runs over the skin of a burning limb, with holes. It moves up by a pixel with every picture: the tile stands twice in the
     * sheet, one under the other, so that it can.
     */
    static Cell coat(boolean violet, int width, int height, int picture) {
        return Cell.of(violet ? COAT_SIZE : 0, COATS_TOP + picture % COAT_SIZE, width, height);
    }

    /** The blade of light behind a limb that strikes; its left end is the newest. */
    static Cell blade() {
        return Cell.of(BLADES_LEFT, COATS_TOP, BLADE_WIDTH, BLADE_HEIGHT);
    }

    /** The Brawler's own colour lies apart; in his row the red of before is left for {@link BrawlerColour#RED}. */
    private static boolean isRaspberry(FightingStyle style, boolean focus) {
        return style == FightingStyle.STEP_IN && !focus && !BrawlerColour.RED.isOn();
    }

    /** The rows of the sheet, named here so that a new order of the styles moves no picture. */
    private static int row(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> 0;
            case STEP_IN -> 1;
            case BRACED -> 2;
            case FOLDING -> 3;
        };
    }
}
