package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.combat.special.Vanishing;
import com.sorcery.epicfightsorcery.combat.special.ZoneShadow;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Somebody has vanished: his shape stays where he was for a blink, pale violet and see-through, then it breaks into blocks that
 * drift the way he went and are gone after less than half a second. It is the same for every way to vanish that costs cursed energy, because it asks the one
 * place that knows who is not to be seen ({@link VanishView#isUnseen}); only the images on the way of {@link ZoneShadow} last longer.
 * <p>
 * Violet is the colour of cursed energy: who vanishes without it leaves no image ({@link Vanishing#isWithoutEnergy}). Only the client knows how he stood, so it keeps that from
 * picture to picture.
 */
public final class Afterimage implements DrawnEffect {

    private static final double FARTHEST = 48.0;
    /** Seconds: how long an image stands, and how long it takes to fall apart. */
    private record Lasts(double stands, double fallsApart) {}

    private static final Lasts A_BLINK = new Lasts(0.07, 0.30);
    /** Those on the way of {@link ZoneShadow}: they have to be there still when he strikes, so that one sees where he came from. */
    private static final Lasts ON_THE_WAY = new Lasts(0.60, 0.40);
    /** That of an Afterimage feint falls when its decoy is gone. This is only the end for one whose decoy this client never loses. */
    private static final Lasts FOR_ENEMIES = new Lasts(30.0, 0.40);
    /** A block sets out later by up to so many seconds: by chance, and the later the further it is on the way he went. */
    private static final double LATE = 0.05;
    private static final double LATE_ON_THE_WAY = 0.07;
    private static final double SEEN_THROUGH = 0.66;
    /** The player's own camera glides through his image: nearer than this it is not drawn, and it is whole so many blocks further on. */
    private static final double TOO_CLOSE = 1.2;
    private static final double FADES_IN = 1.2;
    /** Blocks a second: how fast a block is torn away, and how fast all of them drift. */
    private static final double SCATTERS = 2.6;
    private static final double DRIFTS = 2.6;
    private static final double TUMBLES = 2.6;
    /** The edge of a block, about, in blocks. */
    private static final double BLOCK = 0.24;
    private static final double GAP = 0.96;
    /** Whoever moves less than this in a tick has no way he went. */
    private static final double STOOD_STILL = 0.05;

    /** @param way he was moving, one block long, or nothing */
    private record Stood(AbstractClientPlayer player, BodyShape shape, Vec3 way, Lasts lasts) {}

    /** How everybody stood in the last picture in which he was to be seen, by network id. */
    private static final Map<Integer, Stood> SEEN = new HashMap<>();

    /**
     * @param size   along its own x, y and z
     * @param late   seconds after the image begins to fall apart
     * @param bright skin is brighter than clothes
     */
    private record Block(Vec3 place, Vector3f size, Quaternionf turned, double late, Vec3 scatters, double tumbles, int bright) {}

    /** Images in the picture that was drawn last. */
    private static int drawn;

    private final Vec3 middle;
    private final Vec3 way;
    private final Lasts lasts;
    /** What keeps it standing, or nothing. */
    @Nullable
    private final Entity decoy;
    /** Seconds of its life: when it begins to fall apart. */
    private float falls;
    private final List<Block> blocks = new ArrayList<>();

    private Afterimage(Stood stood, @Nullable Entity decoy) {
        BodyShape shape = stood.shape();
        middle = shape.place(1, 0.0);
        way = stood.way();
        lasts = decoy == null ? stood.lasts() : FOR_ENEMIES;
        falls = (float) lasts.stands();
        this.decoy = decoy;
        RandomSource random = RandomSource.create();
        for (int which = 0; which < BodyShape.PARTS.size(); which++) {
            BodyShape.Part part = BodyShape.PARTS.get(which);
            float scale = shape.scale(which);
            int rows = Math.max(1, (int) Math.round((part.to() - part.from()) / BLOCK));
            int columns = Math.max(1, (int) Math.round(2.0 * part.across() / BLOCK));
            double high = (part.to() - part.from()) / rows;
            double wide = 2.0 * part.across() / columns;
            boolean skin = part.joint().startsWith("Hand") || part.joint().equals("Head");
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    Vec3 place = shape.place(which, (column + 0.5) * wide - part.across(), part.from() + (row + 0.5) * high);
                    // From behind to before, or from the feet up when he stood.
                    double on = way.equals(Vec3.ZERO) ? (place.y - shape.feet().y) / 1.9 : 0.5 + place.subtract(middle).dot(way);
                    blocks.add(new Block(place, new Vector3f((float) wide, (float) high, (float) (2.0 * part.depth())).mul(scale), shape.turned(which),
                        LATE * random.nextDouble() + LATE_ON_THE_WAY * Math.clamp(on, 0.0, 1.0),
                        new Vec3(random.nextDouble() - 0.5, 0.2 + 0.8 * random.nextDouble(), random.nextDouble() - 0.5).scale(SCATTERS),
                        (random.nextDouble() * 2.0 - 1.0) * TUMBLES, skin && row == 0 ? 1 : 0));
                }
            }
        }
    }

    /** In every picture, before the effects are drawn: so the image stands there in the very picture in which he is gone. */
    static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            return;
        }
        drawn = 0;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || !EffectSwitches.AFTERIMAGE.isOn()) {
            SEEN.clear();
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        SEEN.values().removeIf(stood -> !DrawnEffects.isThere(stood.player()));
        for (AbstractClientPlayer player : level.players()) {
            // Only a Sorcerer can vanish, so nobody else is remembered.
            LivingEntityPatch<?> patch = SorceryPlayers.view(player).isSorcerer() && player.isAlive() && !player.isInvisible() && !player.isSpectator() && player.distanceToSqr(minecraft.player) < FARTHEST * FARTHEST
                ? EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class) : null;
            if (patch == null || !BodyShape.isKnown(patch)) {
                SEEN.remove(player.getId());
            } else if (!VanishView.isUnseen(patch)) {
                Vec3 moves = player.position().subtract(player.xo, player.yo, player.zo).multiply(1.0, 0.0, 1.0);
                SEEN.put(player.getId(), new Stood(player, BodyShape.of(patch, partialTick), moves.length() < STOOD_STILL ? Vec3.ZERO : moves.normalize(),
                    ZoneShadow.isOnHisWay(patch) ? ON_THE_WAY : A_BLINK));
            } else {
                // Taken out, so that he leaves one image and not one in every picture in which he is gone.
                Stood stood = SEEN.remove(player.getId());
                if (stood != null && !Vanishing.isWithoutEnergy(patch)) {
                    DrawnEffects.start(new Afterimage(stood, null), partialTick);
                }
            }
        }
    }

    /** This player leaves an image where he is, although he is to be seen himself. */
    static void leave(int playerId) {
        // Nobody is remembered while the effect is switched off, so then there is no image either.
        Stood stood = SEEN.get(playerId);
        if (stood != null) {
            DrawnEffects.start(new Afterimage(stood, null), 0.0F);
        }
    }

    /** The same, but it stands until this decoy is gone. */
    static void leaveFor(int playerId, @Nullable Entity decoy) {
        Stood stood = SEEN.get(playerId);
        if (stood != null && decoy != null) {
            DrawnEffects.start(new Afterimage(stood, decoy), 0.0F);
        }
    }

    /** Is an image to be seen in the picture that was drawn last? For the check of the game. */
    public static boolean isSeen() {
        return drawn > 0;
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (decoy != null && decoy.isRemoved()) {
            falls = Math.min(falls, seconds);
        }
        if (seconds >= falls + LATE + LATE_ON_THE_WAY + lasts.fallsApart()) {
            return false;
        }
        double seen = SEEN_THROUGH * Math.clamp((brush.distanceTo(middle) - TOO_CLOSE) / FADES_IN, 0.0, 1.0);
        if (seen <= 0.0) {
            return true;
        }
        drawn++;
        for (Block block : blocks) {
            double gone = Math.max(0.0, (seconds - falls - block.late()) / lasts.fallsApart());
            if (gone >= 1.0) {
                continue;
            }
            double flies = (1.0 - (1.0 - gone) * (1.0 - gone)) * lasts.fallsApart();
            float size = (float) (gone > 0.0 ? GAP * (1.0 - Math.pow(gone, 1.6)) : 1.0);
            brush.seenThrough(block.place().add(block.scatters().add(way.scale(DRIFTS)).scale(flies)), new Vector3f(block.size()).mul(size),
                new Quaternionf(block.turned()).rotateY((float) (block.tumbles() * gone)), EffectColors.CURSED_ENERGY, block.bright(), Mth.clamp(seen * (1.0 - 0.5 * gone), 0.0, 1.0));
        }
        return true;
    }
}
