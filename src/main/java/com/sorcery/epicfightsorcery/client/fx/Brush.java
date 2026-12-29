package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcery.epicfightsorcery.client.fx.EffectSheet.Cell;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import java.util.function.ToIntFunction;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Puts the simple pieces of the effects into the world for one picture: a flat picture that looks at the camera, a small
 * block, a shock wave. Everything glows, so it is as bright by night as by day, but for blocks that are given a light.
 * <p>
 * Places are world coordinates and sizes are blocks. The game draws the world around the camera, so the camera's place is taken off here.
 */
final class Brush {

    private static final int WHITE = 0xFFFFFF;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    /** Below this a direction points at the camera or away from it, and says nothing about the picture's own turn. */
    private static final double NO_DIRECTION = 0.05;
    /** Straight pieces of the circle of a shock wave. */
    private static final int WAVE_PIECES = 24;

    /** The six sides of a block: where each looks, and its corners in halves of its size. */
    private enum Side {
        UP(new Vector3f(0, 1, 0), new Vector3f(-1, 1, -1), new Vector3f(-1, 1, 1), new Vector3f(1, 1, 1), new Vector3f(1, 1, -1)),
        DOWN(new Vector3f(0, -1, 0), new Vector3f(-1, -1, -1), new Vector3f(1, -1, -1), new Vector3f(1, -1, 1), new Vector3f(-1, -1, 1)),
        NORTH(new Vector3f(0, 0, -1), new Vector3f(-1, -1, -1), new Vector3f(-1, 1, -1), new Vector3f(1, 1, -1), new Vector3f(1, -1, -1)),
        SOUTH(new Vector3f(0, 0, 1), new Vector3f(-1, -1, 1), new Vector3f(1, -1, 1), new Vector3f(1, 1, 1), new Vector3f(-1, 1, 1)),
        WEST(new Vector3f(-1, 0, 0), new Vector3f(-1, -1, -1), new Vector3f(-1, -1, 1), new Vector3f(-1, 1, 1), new Vector3f(-1, 1, -1)),
        EAST(new Vector3f(1, 0, 0), new Vector3f(1, -1, -1), new Vector3f(1, 1, -1), new Vector3f(1, 1, 1), new Vector3f(1, -1, 1));

        private final Vector3f looks;
        private final Vector3f[] corners;

        Side(Vector3f looks, Vector3f... corners) {
            this.looks = looks;
            this.corners = corners;
        }
    }

    /** One of the game's own blocks, smaller. */
    private record Small(BlockState state, Level level, Vec3 middle, double size, Quaternionf turned, int light) {}

    /** A block of an effect through which the world is seen. @param opaque from 0, not to be seen, to 1 */
    private record SeenThrough(Vec3 middle, Vector3f size, Quaternionf turned, EffectColors colors, int brighter, double opaque) {}

    /** One flat side of a mob in the mob's own picture. @param light of the place it is in, as the game packs it */
    private record Skin(List<Solid.Corner> corners, Vec3 looks, int color, int light) {}

    private VertexConsumer corners;
    private int alpha = 0xFF;
    /** They have another picture than everything else here, so they are drawn together at the end. */
    private final List<Small> gameBlocks = new ArrayList<>();
    private final List<SeenThrough> seenThrough = new ArrayList<>();
    private final Map<RenderType, List<Skin>> skins = new LinkedHashMap<>();
    private final Vec3 eye;
    private final Vec3 ahead;
    private final Vec3 up;
    private final Vec3 right;

    Brush(VertexConsumer corners, Camera camera) {
        this.corners = corners;
        this.eye = camera.getPosition();
        this.ahead = new Vec3(camera.getLookVector());
        this.up = new Vec3(camera.getUpVector());
        this.right = new Vec3(camera.getLeftVector()).reverse();
    }

    /** Blocks from the camera's plane to this place, below 0 behind it. */
    double distanceTo(Vec3 place) {
        return place.subtract(eye).dot(ahead);
    }

    /** How far a thing that stands upright has to be turned round y, in radians, so that its x runs to the right of the picture. */
    double turnToTheView() {
        return Math.atan2(-right.z, right.x);
    }

    /** The same place, so much nearer to the camera: a flat picture would else stick half in the body it belongs to. */
    Vec3 nearer(Vec3 place, double blocks) {
        return place.subtract(ahead.scale(blocks));
    }

    /** Where the picture is looked at from. */
    Vec3 eye() {
        return eye;
    }

    /** Into the picture, one block long. */
    Vec3 ahead() {
        return ahead;
    }

    /** To the right of the picture, one block long. */
    Vec3 right() {
        return right;
    }

    /** What is seen of a direction: its part across the view, shorter the more it points at the camera or away from it. */
    Vec3 seenOf(Vec3 direction) {
        return direction.subtract(ahead.scale(direction.dot(ahead)));
    }

    /**
     * A picture that looks at the camera.
     *
     * @param along the way its right edge points, as far as that can be seen; null = to the right of the screen
     * @param turn  turned by this much more, in radians, against the clock
     */
    void picture(Cell cell, Vec3 middle, double width, double height, @Nullable Vec3 along, double turn) {
        Vec3 x = onTheScreen(along, right);
        Vec3 y = x.cross(ahead);
        Vec3 toTheRight = x.scale(Math.cos(turn)).add(y.scale(Math.sin(turn))).scale(width / 2.0);
        Vec3 upwards = y.scale(Math.cos(turn)).subtract(x.scale(Math.sin(turn))).scale(height / 2.0);
        flat(cell, middle, toTheRight, upwards);
    }

    /** A square picture that looks at the camera and whose top points this way, such as a tongue of fire. */
    void standing(Cell cell, Vec3 middle, double size, Vec3 top) {
        Vec3 upwards = onTheScreen(top, up).scale(size / 2.0);
        flat(cell, middle, ahead.cross(upwards), upwards);
    }

    /**
     * A flame that stands on a place and looks at the camera.
     *
     * @param foot the middle of its lower edge
     * @param top  where it burns to
     */
    void flame(Cell cell, Vec3 foot, double width, double height, Vec3 top) {
        Vec3 upwards = onTheScreen(top, up).scale(height / 2.0);
        // The lowest pixels of a flame are its thin foot, so it stands a little deeper.
        flat(cell, foot.add(upwards.scale(0.86)), ahead.cross(upwards.normalize()).scale(width / 2.0), upwards);
    }

    private void flat(Cell cell, Vec3 middle, Vec3 toTheRight, Vec3 upwards) {
        corner(middle.subtract(toTheRight).add(upwards), cell.left(), cell.top(), WHITE);
        corner(middle.subtract(toTheRight).subtract(upwards), cell.left(), cell.bottom(), WHITE);
        corner(middle.add(toTheRight).subtract(upwards), cell.right(), cell.bottom(), WHITE);
        corner(middle.add(toTheRight).add(upwards), cell.right(), cell.top(), WHITE);
    }

    /**
     * Does a thing in front stand between the eyes and the one behind it?
     *
     * @param within so many blocks beside the line from the eyes to it
     */
    boolean isBefore(Vec3 thing, Vec3 behind, double within) {
        Vec3 line = behind.subtract(eye);
        Vec3 to = thing.subtract(eye);
        double along = to.dot(line.normalize());
        return along > 0.0 && along < line.length() && to.subtract(line.normalize().scale(along)).length() < within;
    }

    /**
     * How far aside a place has to move so that somebody nearer to the eyes no longer stands before it. It goes to the side on which it
     * already looks out, and to the one of the crosshair when it is right behind him.
     *
     * @param room so many blocks beside his middle it is free
     */
    Vec3 besides(Vec3 somebody, Vec3 place, double room) {
        double depth = Math.max(0.1, place.subtract(eye).dot(ahead));
        Vec3 atHisDepth = eye.add(place.subtract(eye).scale(somebody.subtract(eye).dot(ahead) / depth));
        double looksOut = atHisDepth.subtract(somebody).dot(right);
        double side = Math.abs(looksOut) > 0.12 ? Math.signum(looksOut) : somebody.subtract(eye).dot(right) > 0.0 ? -1.0 : 1.0;
        return right.scale(side * Math.max(0.0, room - side * looksOut));
    }

    /** What is seen of a direction, one block long. */
    private Vec3 onTheScreen(@Nullable Vec3 direction, Vec3 otherwise) {
        Vec3 seen = direction == null ? Vec3.ZERO : seenOf(direction);
        return seen.length() < NO_DIRECTION ? otherwise : seen.normalize();
    }

    /** A small block of one colour. As with the game's blocks the top is the brightest side, and the sides differ. */
    void block(Vec3 middle, double size, Quaternionf turned, EffectColors colors) {
        block(middle, size, size, turned, colors::at, LightTexture.FULL_BRIGHT);
    }

    /**
     * A small block with colours and light of its own, such as a piece of the ground.
     *
     * @param height along its own y, before it is turned
     * @param colors the colour for each brightness, from 0 (dark) to 4
     * @param light  the light of the place it is in, as the game packs it
     */
    void block(Vec3 middle, double size, double height, Quaternionf turned, IntUnaryOperator colors, int light) {
        box(middle, new Vector3f((float) size, (float) height, (float) size), turned,
            looks -> colors.applyAsInt(brightnessOf(looks)), light, false);
    }

    /** A block that is not as deep as it is wide. @param size along its own x, y and z @param brighter so many steps brighter than a block of this colour; below 0 darker */
    void block(Vec3 middle, Vector3f size, Quaternionf turned, EffectColors colors, int brighter) {
        box(middle, size, turned, looks -> colors.at(brightnessOf(looks) + brighter), LightTexture.FULL_BRIGHT, false);
    }

    private int brightnessOf(Vector3f looks) {
        return looks.y > 0.5F ? 4 : new Vec3(looks).dot(right) < 0.0 ? 3 : 2;
    }

    /** A block through which the world is seen. @param size along its own x, y and z @param opaque from 0, not to be seen, to 1 */
    void seenThrough(Vec3 middle, Vector3f size, Quaternionf turned, EffectColors colors, int brighter, double opaque) {
        seenThrough.add(new SeenThrough(middle, size, turned, colors, brighter, opaque));
    }

    /** A block of the game with its own picture, such as a piece of the stone that breaks. @param light of the place it is in, as the game packs it */
    void gameBlock(BlockState state, Level level, Vec3 middle, double size, Quaternionf turned, int light) {
        gameBlocks.add(new Small(state, level, middle, size, turned, light));
    }

    /**
     * A flat side of a mob, in his own picture.
     *
     * @param type  how the game draws him
     * @param looks away from him, one block long
     * @param color over his picture, as alpha, red, green and blue; white leaves it as it is
     * @param light of the place he is in, as the game packs it
     */
    void skin(RenderType type, List<Solid.Corner> corners, Vec3 looks, int color, int light) {
        skins.computeIfAbsent(type, any -> new ArrayList<>()).add(new Skin(corners, looks, color, light));
    }

    /** A flat piece of light with any number of corners. */
    void flat(List<Vec3> corners, int color) {
        inFours(corners).forEach(corner -> plain(corner, color));
    }

    /** The same as a piece of the ground, which is dark by night. @param light of the place it is in, as the game packs it */
    void flat(List<Vec3> corners, int color, int light) {
        inFours(corners).forEach(corner -> corner(corner, EffectSheet.WHITE.left(), EffectSheet.WHITE.top(), color, light));
    }

    /** The game wants four corners for each side: one with more is drawn as several, and one with three has its last one twice. */
    private static <T> List<T> inFours(List<T> corners) {
        List<T> fours = new ArrayList<>();
        for (int i = 1; i + 1 < corners.size(); i += 2) {
            fours.addAll(List.of(corners.getFirst(), corners.get(i), corners.get(i + 1), corners.get(Math.min(i + 2, corners.size() - 1))));
        }
        return fours;
    }

    /** Draws the blocks of the game and the skins of mobs, and after them what is seen through. Call it once, after everything else of this picture was handed to the game. */
    void finish(MultiBufferSource.BufferSource buffers) {
        if (!gameBlocks.isEmpty()) {
            gameBlocks(buffers);
        }
        skins.forEach((type, sides) -> {
            VertexConsumer skin = buffers.getBuffer(type);
            sides.forEach(side -> draw(side, skin));
            buffers.endBatch(type);
        });
        if (!seenThrough.isEmpty()) {
            corners = buffers.getBuffer(EffectSheet.SEEN_THROUGH);
            for (SeenThrough block : seenThrough) {
                alpha = (int) Math.round(255.0 * block.opaque());
                box(block.middle(), block.size(), block.turned(), looks -> block.colors().at(brightnessOf(looks) + block.brighter()), LightTexture.FULL_BRIGHT, false);
            }
            buffers.endBatch(EffectSheet.SEEN_THROUGH);
        }
    }

    private void draw(Skin side, VertexConsumer skin) {
        for (Solid.Corner corner : inFours(side.corners())) {
            skin.addVertex((float) (corner.at().x - eye.x), (float) (corner.at().y - eye.y), (float) (corner.at().z - eye.z))
                .setColor(side.color()).setUv(corner.u(), corner.v()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(side.light())
                .setNormal((float) side.looks().x, (float) side.looks().y, (float) side.looks().z);
        }
    }

    private void gameBlocks(MultiBufferSource.BufferSource buffers) {
        PoseStack pose = new PoseStack();
        for (Small block : gameBlocks) {
            pose.pushPose();
            pose.translate(block.middle().x - eye.x, block.middle().y - eye.y, block.middle().z - eye.z);
            pose.mulPose(block.turned());
            pose.scale((float) block.size(), (float) block.size(), (float) block.size());
            pose.translate(-0.5F, -0.5F, -0.5F);
            GameBlock.draw(block.state(), block.level(), BlockPos.containing(block.middle()), pose, buffers, block.light());
            pose.popPose();
        }
        buffers.endBatch();
    }

    /** A thin plate that lies in a body. Only its underside is darker: a plate that turns must not blink. @param size along its own x, y and z */
    void plate(Vec3 middle, Vector3f size, Quaternionf turned, EffectColors colors) {
        box(middle, size, turned, looks -> colors.at(looks.y < -0.3F ? 3 : 4), LightTexture.FULL_BRIGHT, false);
    }

    /** A glowing line round a part of a body: the far sides of a box a little larger than the part, which the part itself covers up to its rim. */
    void rim(Vec3 middle, Vector3f size, Quaternionf turned, int color) {
        box(middle, size, turned, looks -> color, LightTexture.FULL_BRIGHT, true);
    }

    /**
     * A bar with four sides. It may be narrower at one end or run out into a point.
     *
     * @param brighter so many steps brighter than a block of this colour; below 0 darker
     */
    void bar(Vec3 from, Vec3 to, double wideFrom, double wideTo, EffectColors colors, int brighter) {
        bar(from, to, wideFrom, wideTo, brightness -> colors.at(brightness + brighter), LightTexture.FULL_BRIGHT);
    }

    /** The same with colours and light of its own, as for {@link #block(Vec3, double, double, Quaternionf, IntUnaryOperator, int)}. */
    void bar(Vec3 from, Vec3 to, double wideFrom, double wideTo, IntUnaryOperator colors, int light) {
        Vec3 way = to.subtract(from).normalize();
        if (way.lengthSqr() == 0.0) {
            return;
        }
        Vec3 aside = way.cross(Math.abs(way.y) < 0.9 ? UP : new Vec3(1.0, 0.0, 0.0)).normalize();
        Vec3 above = aside.cross(way);
        Vec3[] edges = {aside.add(above), above.subtract(aside), aside.add(above).reverse(), aside.subtract(above)};
        for (int i = 0; i < edges.length; i++) {
            Vec3 edge = edges[i];
            Vec3 next = edges[(i + 1) % edges.length];
            Vec3 a = from.add(edge.scale(wideFrom / 2.0));
            Vec3 b = from.add(next.scale(wideFrom / 2.0));
            Vec3 c = to.add(next.scale(wideTo / 2.0));
            Vec3 d = to.add(edge.scale(wideTo / 2.0));
            Vec3 looks = edge.add(next).normalize();
            if (eye.subtract(a.add(c).scale(0.5)).dot(looks) > 0.0) {
                int color = colors.applyAsInt(looks.y > 0.35 ? 3 : looks.dot(right) < 0.2 ? 2 : 1);
                corner(a, EffectSheet.WHITE.left(), EffectSheet.WHITE.top(), color, light);
                corner(b, EffectSheet.WHITE.left(), EffectSheet.WHITE.top(), color, light);
                corner(c, EffectSheet.WHITE.left(), EffectSheet.WHITE.top(), color, light);
                corner(d, EffectSheet.WHITE.left(), EffectSheet.WHITE.top(), color, light);
            }
        }
        // Only one of the two ends can be seen.
        boolean near = eye.subtract(from).dot(way) < 0.0;
        double wide = near ? wideFrom : wideTo;
        if (wide > 0.0 && (near || eye.subtract(to).dot(way) > 0.0)) {
            for (Vec3 edge : edges) {
                corner((near ? from : to).add(edge.scale(wide / 2.0)), EffectSheet.WHITE.left(), EffectSheet.WHITE.top(), colors.applyAsInt(2), light);
            }
        }
    }

    /** A thorn as Minecraft would build it: three pieces, each thinner and brighter. */
    void thorn(Vec3 from, Vec3 tip, double wide, EffectColors colors, int brighter) {
        bar(from, from.lerp(tip, 0.42), wide, wide * 0.86, colors, brighter);
        bar(from.lerp(tip, 0.40), from.lerp(tip, 0.76), wide * 0.66, wide * 0.57, colors, brighter + 1);
        bar(from.lerp(tip, 0.74), tip, wide * 0.36, wide * 0.31, colors, brighter + 2);
    }

    /**
     * A ring of cursed energy round a way, that grows and loses its blocks.
     *
     * @param age    how far it is, 0 to 1; nothing is drawn beyond
     * @param from   its radius at the start
     * @param to     its radius at the end
     */
    void energyRing(Vec3 middle, Vec3 way, double age, double from, double to, double depth) {
        ring(false, middle, way, age, from, to, depth);
    }

    /** The same, or in the blue of the Focus. It may also run inwards. */
    void ring(boolean focus, Vec3 middle, Vec3 way, double age, double from, double to, double depth) {
        if (age >= 0.0 && age < 1.0) {
            double grown = 1.0 - Math.pow(1.0 - age, 2.4);
            int picture = (int) (age * EffectSheet.WAVE_PICTURES);
            wave(focus ? EffectSheet.wave(FightingStyle.DEFAULT, true, picture) : EffectSheet.energyWave(picture), middle, way, from + (to - from) * grown, depth * (1.0 - 0.55 * age), 0.6);
        }
    }

    /** @param farSides the sides that look away are drawn, not those that are seen */
    private void box(Vec3 middle, Vector3f size, Quaternionf turned, ToIntFunction<Vector3f> colors, int light, boolean farSides) {
        Vector3f looks = new Vector3f();
        Vector3f corner = new Vector3f();
        for (Side side : Side.values()) {
            turned.transform(side.looks, looks);
            double half = switch (side) {
                case UP, DOWN -> size.y;
                case NORTH, SOUTH -> size.z;
                case WEST, EAST -> size.x;
            } / 2.0;
            Vec3 face = middle.add(looks.x * half, looks.y * half, looks.z * half);
            if (eye.subtract(face).dot(new Vec3(looks)) <= 0.0 != farSides) {
                continue;
            }
            int color = colors.applyAsInt(looks);
            for (Vector3f at : side.corners) {
                turned.transform(corner.set(at.x * size.x / 2.0F, at.y * size.y / 2.0F, at.z * size.z / 2.0F));
                corner(middle.add(corner.x, corner.y, corner.z), EffectSheet.WHITE.left(), EffectSheet.WHITE.top(), color, light);
            }
        }
    }

    /**
     * A shock wave with depth: an open ring of blocks around the way of a blow, wider at its front.
     *
     * @param cell   its skin; the upper edge lies at the front
     * @param front  the middle of its front
     * @param way    where it runs, one block long
     * @param radius of the front
     * @param depth  from the front to the back
     * @param flare  by how many blocks for each block of depth it is narrower at the back
     */
    void wave(Cell cell, Vec3 front, Vec3 way, double radius, double depth, double flare) {
        Vec3 aside = way.cross(Math.abs(way.y) < 0.9 ? UP : new Vec3(1.0, 0.0, 0.0)).normalize();
        Vec3 upwards = aside.cross(way);
        Vec3 back = front.subtract(way.scale(depth));
        double behind = Math.max(0.0, radius - depth * flare);
        Vec3 before = aside;
        for (int piece = 1; piece <= WAVE_PIECES; piece++) {
            double angle = 2.0 * Math.PI * piece / WAVE_PIECES;
            Vec3 now = aside.scale(Math.cos(angle)).add(upwards.scale(Math.sin(angle)));
            float left = cell.left() + (cell.right() - cell.left()) * (piece - 1) / WAVE_PIECES;
            float right = cell.left() + (cell.right() - cell.left()) * piece / WAVE_PIECES;
            corner(front.add(before.scale(radius)), left, cell.top(), WHITE);
            corner(front.add(now.scale(radius)), right, cell.top(), WHITE);
            corner(back.add(now.scale(behind)), right, cell.bottom(), WHITE);
            corner(back.add(before.scale(behind)), left, cell.bottom(), WHITE);
            before = now;
        }
    }

    /**
     * A band through these places that looks at the camera, such as the light behind a fist.
     *
     * @param places  from its newest end to its oldest, at least two
     * @param shares  how far along the cell each of them lies, 0 to 1
     * @param width   at its newest end; the oldest is a third narrower
     */
    void band(Cell cell, List<Vec3> places, double[] shares, double width) {
        Vec3 lastAcross = up;
        for (int i = 0; i + 1 < places.size(); i++) {
            Vec3 across = across(places, i, lastAcross);
            Vec3 nextAcross = across(places, i + 1, across);
            lastAcross = across;
            float from = cell.left() + (cell.right() - cell.left()) * (float) shares[i];
            float to = cell.left() + (cell.right() - cell.left()) * (float) shares[i + 1];
            Vec3 half = across.scale(width / 2.0 * (1.0 - 0.35 * shares[i]));
            Vec3 nextHalf = nextAcross.scale(width / 2.0 * (1.0 - 0.35 * shares[i + 1]));
            corner(places.get(i).subtract(half), from, cell.top(), WHITE);
            corner(places.get(i).add(half), from, cell.bottom(), WHITE);
            corner(places.get(i + 1).add(nextHalf), to, cell.bottom(), WHITE);
            corner(places.get(i + 1).subtract(nextHalf), to, cell.top(), WHITE);
        }
    }

    private Vec3 across(List<Vec3> places, int which, Vec3 otherwise) {
        Vec3 along = places.get(Math.max(0, which - 1)).subtract(places.get(Math.min(places.size() - 1, which + 1)));
        Vec3 across = along.cross(places.get(which).subtract(eye));
        return across.length() < 1.0E-6 ? otherwise : across.normalize();
    }

    /**
     * A strip of one colour through these places that looks at the camera.
     *
     * @param widths of it at each place, in blocks; 0 = it runs out into a point
     * @param nearer so many blocks before another strip through the same places
     */
    void strip(List<Vec3> places, double[] widths, int color, double nearer) {
        Vec3 before = ahead.scale(-nearer);
        Vec3 across = across(places, 0, up);
        for (int i = 0; i + 1 < places.size(); i++) {
            Vec3 nextAcross = across(places, i + 1, across);
            Vec3 half = across.scale(widths[i] / 2.0);
            Vec3 nextHalf = nextAcross.scale(widths[i + 1] / 2.0);
            Vec3 from = places.get(i).add(before);
            Vec3 to = places.get(i + 1).add(before);
            plain(from.subtract(half), color);
            plain(from.add(half), color);
            plain(to.add(nextHalf), color);
            plain(to.subtract(nextHalf), color);
            across = nextAcross;
        }
    }

    private void plain(Vec3 place, int color) {
        corner(place, EffectSheet.WHITE.left(), EffectSheet.WHITE.top(), color);
    }

    /** A flat line of one colour that lies on the floor. */
    void lineOnTheFloor(Vec3 from, Vec3 to, double wideFrom, double wideTo, int color) {
        Vec3 aside = to.subtract(from).cross(UP).normalize();
        plain(from.subtract(aside.scale(wideFrom / 2.0)), color);
        plain(to.subtract(aside.scale(wideTo / 2.0)), color);
        plain(to.add(aside.scale(wideTo / 2.0)), color);
        plain(from.add(aside.scale(wideFrom / 2.0)), color);
    }

    /** Upwards in the picture, one block long. */
    Vec3 up() {
        return up;
    }

    /** A square picture that lies on the floor, its edges along the world's own. */
    void onTheFloor(Cell cell, Vec3 middle, double size) {
        double half = size / 2.0;
        side(cell, middle.add(-half, 0.0, -half), middle.add(-half, 0.0, half), middle.add(half, 0.0, half), middle.add(half, 0.0, -half));
    }

    /** Four corners in the world, in order round the picture, beginning at its upper left. */
    void side(Cell cell, Vec3 upperLeft, Vec3 lowerLeft, Vec3 lowerRight, Vec3 upperRight) {
        corner(upperLeft, cell.left(), cell.top(), WHITE);
        corner(lowerLeft, cell.left(), cell.bottom(), WHITE);
        corner(lowerRight, cell.right(), cell.bottom(), WHITE);
        corner(upperRight, cell.right(), cell.top(), WHITE);
    }

    private void corner(Vec3 place, float u, float v, int color) {
        corner(place, u, v, color, LightTexture.FULL_BRIGHT);
    }

    private void corner(Vec3 place, float u, float v, int color, int light) {
        corners.addVertex((float) (place.x - eye.x), (float) (place.y - eye.y), (float) (place.z - eye.z))
            .setUv(u, v).setColor(alpha << 24 | color & 0xFFFFFF).setLight(light);
    }
}
