package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Borrowed time, in two signs. A ring of blocks round his feet is the clock: one after the other goes out, as his bar runs empty. A
 * blade over the one who struck him is a blow that is owed: his own blow drives one down, a blow he takes throws up another.
 */
final class DebtSigns implements DrawnEffect {

    private static final int BLOCKS = 16;
    private static final double RING = 0.78;
    private static final double RING_COMES = 0.12;
    /** The debt is paid: the whole ring lights up once and runs into his feet. */
    private static final double PAID_LASTS = 0.34;

    private static final double BLADE_COMES = 0.10;
    private static final double BLADE_FLIES = 0.16;
    private static final double BLADE_FALLS = 0.12;
    private static final double BLADES_APART = 0.26;
    /** More blades than this stand in a second row over the first. */
    private static final int IN_A_ROW = 6;
    private static final double ROWS_APART = 0.46;
    private static final double RIM = 0.030;

    /** The debts that are seen now, by the network id of the player. */
    private static final Map<Integer, DebtSigns> SEEN = new HashMap<>();

    /** One blow that is owed. */
    private static final class Blade {
        private final float born;
        /** Where it came from: the player when a blow on him made it, else nowhere. */
        @Nullable private final Vec3 from;
        private float taken = Float.MAX_VALUE;
        /** Where it is in its row, in blades from the middle. It glides when the row closes up. */
        private double place = Double.NaN;

        private Blade(float born, @Nullable Vec3 from) {
            this.born = born;
            this.from = from;
        }
    }

    private final LivingEntity player;
    private final LivingEntityPatch<?> patch;
    private final List<Blade> blades = new ArrayList<>();
    @Nullable private Entity creditor;
    private float now;
    private float last;
    /** What is left of his bar, 0 to 1, when that was, and how many seconds it lasts from there. */
    private double left;
    private float leftAt;
    private double lasts;
    private float paidAt = Float.MAX_VALUE;

    private DebtSigns(LivingEntityPatch<?> patch) {
        this.player = patch.getOriginal();
        this.patch = patch;
    }

    /**
     * How the debt stands now.
     *
     * @param owed  blows; 0 = it is paid
     * @param bar   what is left of his bar, 0 to 1
     * @param ticks until it is empty
     */
    static void of(@Nullable Entity debtor, @Nullable Entity creditor, int owed, float bar, int ticks) {
        if (debtor == null) {
            return;
        }
        DebtSigns signs = SEEN.get(debtor.getId());
        if (signs != null && signs.player != debtor) {
            signs = null;
        }
        if (owed <= 0) {
            if (signs != null) {
                signs.isPaid();
            }
            return;
        }
        if (signs == null) {
            LivingEntityPatch<?> patch = EffectSwitches.BORROWED_TIME.isOn() ? EpicFightCapabilities.getEntityPatch(debtor, LivingEntityPatch.class) : null;
            if (patch == null) {
                return;
            }
            signs = new DebtSigns(patch);
            if (!DrawnEffects.start(signs, 0.0F)) {
                return;
            }
            SEEN.put(debtor.getId(), signs);
        }
        signs.stands(creditor, owed, bar, ticks);
    }

    /** Does this one live on borrowed time, as far as this client was told? */
    static boolean owes(Entity debtor) {
        return SEEN.containsKey(debtor.getId());
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    private void stands(@Nullable Entity whom, int owed, float bar, int ticks) {
        // He may be out of sight, or in another world: then the clock runs alone.
        creditor = whom == player ? null : whom;
        left = bar;
        leftAt = now;
        lasts = Math.max(1, ticks) / 20.0;
        boolean first = blades.isEmpty();
        long there = blades.stream().filter(blade -> blade.taken == Float.MAX_VALUE).count();
        for (long i = there; i < owed; i++) {
            blades.add(first ? new Blade(now + 0.06F * i, null) : new Blade(now, player.position().add(0.0, player.getBbHeight() * 0.7, 0.0)));
        }
        blades.stream().filter(blade -> blade.taken == Float.MAX_VALUE).limit(Math.max(0, there - owed)).forEach(blade -> blade.taken = now);
    }

    private void isPaid() {
        if (paidAt == Float.MAX_VALUE) {
            paidAt = now;
            blades.stream().filter(blade -> blade.taken == Float.MAX_VALUE).forEach(blade -> blade.taken = now);
        }
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        now = seconds;
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        double paid = paidAt == Float.MAX_VALUE ? 0.0 : (seconds - paidAt) / PAID_LASTS;
        if (!DrawnEffects.isThere(player) || paid >= 1.0 || !EffectSwitches.BORROWED_TIME.isOn()) {
            SEEN.remove(player.getId(), this);
            return false;
        }
        // An invisible player is not given away, but he sees his own clock.
        if (!VanishView.isUnseen(patch) && (!player.isInvisible() || player == Minecraft.getInstance().player)) {
            clock(brush, seconds, paid, partialTick);
            if (!LimbPlace.isHisOwnView(player) && BodyShape.isKnown(patch)) {
                BodyShape.of(patch, partialTick).rim(brush, player, RIM * Math.min(1.0, seconds / 0.1) * (1.0 - paid), EffectColors.CURSED_ENERGY.at(3));
            }
        }
        blades.removeIf(blade -> seconds - blade.taken >= BLADE_FALLS);
        if (creditor != null && !creditor.isRemoved()) {
            blades(brush, creditor.getPosition(partialTick).add(0.0, creditor.getBbHeight() + 0.30, 0.0), seconds, passed);
        }
        return true;
    }

    private void clock(Brush brush, float seconds, double paid, float partialTick) {
        double goesIn = Mth.clamp((paid - 0.3) / 0.7, 0.0, 1.0);
        double comes = Math.min(1.0, seconds / RING_COMES);
        // From here to there: the server says how much is left only now and then.
        double lit = left * Mth.clamp(1.0 - (seconds - leftAt) / lasts, 0.0, 1.0) * BLOCKS;
        double radius = RING * (1.0 + 0.9 * (1.0 - comes)) * (1.0 - 0.8 * goesIn);
        double wide = 0.13 * comes * (1.0 - 0.7 * goesIn);
        double half = 0.085 * (1.0 - 0.7 * goesIn);
        Vec3 feet = player.getPosition(partialTick);
        for (int i = 0; i < BLOCKS; i++) {
            // The first to go out lies right before him, then round with the clock.
            double angle = Math.toRadians(player.getViewYRot(partialTick) + 90.0) + 2.0 * Math.PI * (i + 0.5) / BLOCKS;
            Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
            Vec3 along = new Vec3(-out.z, 0.0, out.x).scale(half);
            double burns = lit - (BLOCKS - 1 - i);
            boolean on = paid > 0.0 || burns > 0.0;
            // The next one to go out blinks.
            boolean bright = paid > 0.0 && paid < 0.4 || burns > 0.0 && burns < 1.0 && (int) (seconds * 10.0F) % 2 == 1;
            Vec3 middle = feet.add(out.scale(radius)).add(0.0, on ? 0.085 : 0.035, 0.0);
            double thick = wide * (on ? 1.0 : 0.55);
            brush.bar(middle.subtract(along), middle.add(along), thick, thick, EffectColors.CURSED_ENERGY, bright ? 2 : on ? 1 : -2);
        }
    }

    private void blades(Brush brush, Vec3 over, float seconds, double passed) {
        List<Blade> hanging = blades.stream().filter(blade -> blade.taken == Float.MAX_VALUE).toList();
        for (int i = 0; i < hanging.size(); i++) {
            Blade blade = hanging.get(i);
            int row = i / IN_A_ROW;
            int inTheRow = Math.min(IN_A_ROW, hanging.size() - row * IN_A_ROW);
            double wanted = i % IN_A_ROW - (inTheRow - 1) / 2.0;
            blade.place = Double.isNaN(blade.place) ? wanted : blade.place + (wanted - blade.place) * Math.min(1.0, passed / 0.08);
            double since = seconds - blade.born;
            if (since < 0.0) {
                continue;
            }
            Vec3 tip = over.add(brush.right().scale(BLADES_APART * blade.place)).add(0.0, ROWS_APART * row + 0.03 * Math.sin(seconds * 5.0 + i), 0.0);
            if (blade.from != null && since < BLADE_FLIES) {
                double way = since / BLADE_FLIES;
                Vec3 place = blade.from.lerp(tip, way).add(0.0, 0.35 * 4.0 * way * (1.0 - way), 0.0);
                Vec3 flies = tip.subtract(blade.from).normalize();
                brush.bar(place.subtract(flies.scale(0.22 * Math.min(1.0, way * 4.0))), place.add(flies.scale(0.10)), 0.05, 0.13, EffectColors.CURSED_ENERGY, 2);
                continue;
            }
            double comes = blade.from != null ? 1.0 : Math.min(1.0, since / BLADE_COMES);
            tip = tip.add(0.0, 0.55 * (1.0 - comes), 0.0);
            brush.thorn(tip.add(0.0, 0.40 * comes, 0.0), tip, 0.15 * comes, EffectColors.CURSED_ENERGY, comes < 1.0 ? 1 : 0);
        }
        for (Blade blade : blades) {
            if (blade.taken != Float.MAX_VALUE) {
                double falls = (seconds - blade.taken) / BLADE_FALLS;
                Vec3 tip = over.add(brush.right().scale(BLADES_APART * (Double.isNaN(blade.place) ? 0.0 : blade.place) * (1.0 - falls))).add(0.0, -0.75 * falls, 0.0);
                brush.thorn(tip.add(0.0, 0.40, 0.0), tip, 0.15, EffectColors.CURSED_ENERGY, 2);
            }
        }
    }
}
