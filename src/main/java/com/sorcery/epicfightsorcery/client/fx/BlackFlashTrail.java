package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * The way of a Black Flash that ends a fight. Black clots stay where it went, fall slowly and are gone after two seconds, and under the
 * way the floor splits in black and red. The camera is mostly behind the fighter and looks along the way: so the clots are not on one
 * line, where each would hide the next, but all round it.
 * <p>
 * It is the way of the enemy who flies. A body that nothing moves lets the energy through: then it is the way of the energy behind him.
 */
final class BlackFlashTrail implements DrawnEffect {

    private static final double GROWS_FOR = 1.2;
    private static final double STAYS = 2.2;
    private static final double APART = 0.28;
    private static final double TELEPORTED = 6.0;
    /** Seconds after which a clot is seen: behind him and not on him, or he flies as a lump. */
    private static final double BEHIND_HIM = 0.07;
    private static final double GLOWS_FROM = 0.10;
    private static final double BOLT_LASTS = 0.65;
    private static final int MOST = 44;
    private static final double ROUND_THE_WAY = 0.50;
    /** So many blocks below him the floor still belongs to his way. */
    private static final double FLOOR_WITHIN = 4.0;
    /** The energy alone is there so soon, and flies in a low arc. */
    private static final double THROUGH_IN = 0.45;
    private static final double ARC = 0.5;

    /** What leaves the trail. */
    private interface Runner {
        /** @return where its middle is; null when it is over */
        @Nullable Vec3 at(double seconds, float partialTick);
    }

    private record Clot(Vec3 from, double born, double size, float turn) {}

    private final Level level;
    private final Runner runner;
    private final Vec3 way;
    private final Vec3 aside;
    /** At most so many clots. */
    private final int most;
    private final RandomSource random = RandomSource.create();
    private final List<Clot> clots = new ArrayList<>();
    private final FloorSplit floor = new FloorSplit();
    private Vec3 last;
    @Nullable private Vec3 lastSplit;

    private BlackFlashTrail(Level level, Vec3 from, Vec3 way, int most, Runner runner) {
        this.most = most;
        this.level = level;
        this.runner = runner;
        this.way = way;
        this.aside = way.cross(new Vec3(0.0, 1.0, 0.0));
        this.last = from;
    }

    /**
     * At nobody when the client does not know the two.
     *
     * @param another he was not struck by the Black Flash itself, but thrown by the same blow: his trail is thinner
     */
    static void of(@Nullable Entity fighter, @Nullable LivingEntity body, boolean another) {
        if (fighter == null || body == null || !EffectSwitches.FLASH.isOn() || another && !EffectSwitches.FLASH_TRAILS.isOn()) {
            return;
        }
        Vec3 out = body.position().subtract(fighter.position()).multiply(1.0, 0.0, 1.0);
        Vec3 way = out.length() < 0.1 ? Vec3.directionFromRotation(0.0F, fighter.getYRot()) : out.normalize();
        DrawnEffects.start(new BlackFlashTrail(body.level(), middle(body, 1.0F), way, another ? FlashLook.TRAIL_OF_OTHERS : MOST,
            (seconds, partialTick) -> seconds < GROWS_FOR && !body.isRemoved() && body.level() == Minecraft.getInstance().level ? middle(body, partialTick) : null), 0.0F);
    }

    /**
     * The energy goes through a body that stays where it is, and on behind it up to the next wall.
     *
     * @param way   one block long and level
     * @param reach blocks: so far a body would have flown
     */
    static void through(@Nullable LivingEntity body, Vec3 way, double reach) {
        if (body == null || !EffectSwitches.FLASH.isOn()) {
            return;
        }
        Vec3 from = middle(body, 1.0F);
        double free = body.level().clip(new ClipContext(from, from.add(way.scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getLocation().distanceTo(from);
        DrawnEffects.start(new BlackFlashTrail(body.level(), from, way, MOST, (seconds, partialTick) -> {
            double left = Math.max(0.0, 1.0 - seconds / THROUGH_IN);
            return seconds < GROWS_FOR ? from.add(way.scale(free * (1.0 - left * left))).add(0.0, ARC * Math.sin(Math.PI * (1.0 - left * left)), 0.0) : null;
        }), 0.0F);
    }

    private static Vec3 middle(LivingEntity body, float partialTick) {
        return HitStopClient.shownAt(body, partialTick).add(0.0, body.getBbHeight() * 0.55, 0.0);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        Vec3 now = runner.at(seconds, partialTick);
        if (now != null) {
            goesOnTo(now, seconds);
        }
        floor.draw(brush, seconds);
        double dies = 1.0 - (seconds - GLOWS_FROM) / BOLT_LASTS;
        if (clots.size() > 2 && dies > 0.0) {
            // One bolt from its end back to where it began: that is what is seen of the way from behind the one who struck.
            Lightning.blazing(brush, Lightning.path(clots.getLast().from(), clots.getFirst().from(), 0.16, Lightning.now(seconds, 7)), 0.075 * Math.min(1.0, dies));
        }
        for (Clot clot : clots) {
            double age = (seconds - clot.born() - BEHIND_HIM) / STAYS;
            if (age > 0.0 && age < 1.0) {
                double size = clot.size() * Math.min(1.0, 0.4 + age * 20.0) * (1.0 - age * age);
                Lightning.clot(brush, clot.from().add(0.0, -0.5 * age * age, 0.0), size, new Quaternionf().rotationXYZ(clot.turn(), clot.turn() * 2.0F, (float) age));
            }
        }
        return seconds < GROWS_FOR + STAYS;
    }

    private void goesOnTo(Vec3 now, double seconds) {
        double gone = now.distanceTo(last);
        for (double at = APART; at <= gone && gone < TELEPORTED && clots.size() < most; at += APART) {
            Vec3 place = last.lerp(now, at / gone);
            double angle = clots.size() * 2.4;
            Vec3 round = aside.scale(Math.cos(angle)).add(0.0, Math.sin(angle), 0.0);
            clots.add(new Clot(place.add(round.scale(ROUND_THE_WAY * (0.45 + 0.55 * random.nextDouble()))), seconds, 0.07 + 0.10 * random.nextDouble(), random.nextFloat() * 6.0F));
            splits(place, seconds);
        }
        if (gone >= TELEPORTED) {
            lastSplit = null;
        }
        if (gone >= APART) {
            last = now;
        }
    }

    /** The floor under this place of the way splits on. Over a drop it does not. */
    private void splits(Vec3 place, double seconds) {
        double height = BlocksOnTheFloor.floorAt(level, place, 0.0, FLOOR_WITHIN);
        if (Double.isNaN(height)) {
            lastSplit = null;
            return;
        }
        Vec3 here = new Vec3(place.x, height + FloorSplit.OVER_THE_FLOOR, place.z).add(aside.scale(0.44 * (random.nextDouble() - 0.5)));
        if (lastSplit != null && Math.abs(lastSplit.y - here.y) < 0.3) {
            floor.splits(lastSplit, here, seconds, 0.13 + 0.10 * random.nextDouble(), 1.0);
            if (random.nextInt(3) > 0) {
                Vec3 to = here.add(aside.scale((random.nextBoolean() ? 1.0 : -1.0) * (0.18 + 0.32 * random.nextDouble()))).add(way.scale(0.12 + 0.25 * random.nextDouble()));
                floor.splits(here, to, seconds, 0.10, 0.45);
            }
        }
        lastSplit = here;
    }
}
