package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * How a mob looks right now, as bodies that can be cut: its own model in its own picture. The mob is drawn once, not onto the screen but in here, so
 * this knows every mob, also those of other mods, and what a mob wears over its skin, as the shell of a slime.
 *
 * @param type  how the game draws this layer, its picture included
 * @param color what the game lays over the picture, such as the colors of a fish
 * @param boxes places are blocks from the middle of its feet, along the axes of the world
 */
record MobSkin(RenderType type, int color, List<Solid> boxes) {

    private static final int CORNERS_OF_A_SIDE = 4;
    private static final double NO_SIDE = 1.0E-7;

    /**
     * Every layer, in the order in which the game draws them. None when it is not to be seen, or is drawn in a way that is not known here. Whom Epic Fight
     * animates it draws in a way of its own, and maybe at once to the screen.
     *
     * @param light of the place it is in, as the game packs it
     */
    static List<MobSkin> of(LivingEntity mob, float partialTick, int light) {
        if (EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class) != null) {
            return List.of();
        }
        Map<RenderType, Recorder> layers = new LinkedHashMap<>();
        float turned = mob.getViewYRot(partialTick);
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(mob).render(mob, turned, partialTick, new PoseStack(), type -> layers.computeIfAbsent(type, any -> new Recorder()), light);
        List<MobSkin> skins = new ArrayList<>();
        layers.forEach((type, recorder) -> {
            // Its name over its head and the like are flat pictures of another kind.
            if (type.format() == DefaultVertexFormat.NEW_ENTITY && type.mode() == VertexFormat.Mode.QUADS && !recorder.sides.isEmpty()) {
                skins.add(new MobSkin(type, recorder.color, Solid.of(recorder.sides)));
            }
        });
        return skins;
    }

    /** Takes the corners the game would send to the screen, four for each side. */
    private static final class Recorder implements VertexConsumer {

        private final List<Solid.Side> sides = new ArrayList<>();
        private final List<Solid.Corner> corners = new ArrayList<>();
        private Vec3 at = Vec3.ZERO;
        private float u;
        private float v;
        private int color = 0xFFFFFFFF;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            at = new Vec3(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            color = FastColor.ARGB32.color(alpha, red, green, blue);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        /** The last thing the game tells about a corner. */
        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            corners.add(new Solid.Corner(at, u, v));
            if (corners.size() == CORNERS_OF_A_SIDE) {
                // A box of the model without depth has sides without a size: they have no way they look, and nothing is seen of them.
                Vec3 across = corners.get(2).at().subtract(corners.get(0).at()).cross(corners.get(3).at().subtract(corners.get(1).at()));
                if (across.length() > NO_SIDE) {
                    sides.add(new Solid.Side(Solid.Kind.SKIN, new Vec3(x, y, z).normalize(), List.copyOf(corners)));
                }
                corners.clear();
            }
            return this;
        }
    }
}
