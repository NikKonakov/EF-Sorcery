package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.skills.StrideState.Under;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The Surface Stride: he sprints over water with the skill key on, and his energy makes it a floor on which he runs and strikes as on land. Lava holds
 * him for one hop.
 * <p>
 * Both sides of the game work out where a player stands, so both ask the same question here: his own client for its {@code LocalPlayer}, the server for
 * its {@code ServerPlayer}. {@code mixin/LiquidBlockMixin} makes the answer solid. Only the server takes the price.
 */
public final class SurfaceStride {
    private SurfaceStride() {}

    /**
     * A little over the surface of a still fluid, which is 8/9 of a block high: with his feet above it the game finds him neither in water nor in lava,
     * so he can sprint, jump and use his combos, and does not burn. The shape the game has for walking on fluids is half a block high and leaves him wading.
     */
    private static final double HIGH = 14.4;
    private static final VoxelShape FLOOR = Block.box(0.0, 0.0, 0.0, 16.0, HIGH, 16.0);
    /** Below his feet the block he stands on is looked for. */
    private static final double JUST_BELOW = 0.05;
    /** From higher up he dives in: else the water would hurt like a stone floor. */
    private static final float DIVES_FROM = 3.0F;
    private static final float A_TICK = 1.0F / 20.0F;

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
    }

    /** Server. Public for the GameTests. */
    public static void tick(ServerPlayer player) {
        tick(player, SkillKey.isOn(player));
        if (isCarried(player)) {
            // Past the fight log: a line for each tick would bury everything else in it.
            CursedEnergy.take(player, EnergySkill.SURFACE_STRIDE.priceFor(player) * A_TICK);
        }
    }

    /** Both sides, once a tick, for the player this side moves. */
    public static void tick(Player player, boolean skillKeyOn) {
        if (!skillKeyOn || !EnergySkill.SURFACE_STRIDE.has(player)) {
            player.removeData(SorceryAttachments.STRIDES);
            return;
        }
        player.getData(SorceryAttachments.STRIDES).tick(may(player), player.isSprinting(), under(player),
            EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.surfaceStrideLavaSeconds.get()));
    }

    private static boolean may(Player player) {
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        return patch != null && SpecialPress.styleInHand(patch).isPresent() && !player.isShiftKeyDown() && !player.isPassenger() && !player.getAbilities().flying
            && player.fallDistance <= DIVES_FROM && EnergySkill.SURFACE_STRIDE.seemsPayable(player, A_TICK);
    }

    private static Under under(Player player) {
        if (!player.onGround()) {
            return Under.AIR;
        }
        FluidState fluid = fluidUnder(player);
        return fluid.isEmpty() ? Under.GROUND : fluid.is(FluidTags.LAVA) ? Under.LAVA : Under.WATER;
    }

    /** The still fluid whose surface is under his soles, or an empty one. */
    private static FluidState fluidUnder(Player player) {
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() - JUST_BELOW, player.getZ());
        // Near the edge of a fluid he may stand on the shore beside it, which is higher or lower than the fluid.
        boolean isOnItsHeight = Math.abs(player.getY() - feet.getY() - HIGH / 16.0) < JUST_BELOW;
        FluidState fluid = player.level().getFluidState(feet);
        return isOnItsHeight && fluid.isSource() ? fluid : Fluids.EMPTY.defaultFluidState();
    }

    /** On every client, for every player, and on the server: does he stand on a fluid now? His lit shoes say it. */
    public static boolean isCarried(Player player) {
        return player.onGround() && !fluidUnder(player).isEmpty();
    }

    /** Both sides, for {@code mixin/LiquidBlockMixin}. Is this fluid a floor for whoever comes down on it? */
    public static boolean isFloorFor(CollisionContext context, BlockGetter level, BlockPos pos, FluidState fluid) {
        if (!(context instanceof EntityCollisionContext body) || !(body.getEntity() instanceof Player player) || !player.hasData(SorceryAttachments.STRIDES)) {
            return false;
        }
        StrideState stride = player.getData(SorceryAttachments.STRIDES);
        return fluid.isSource() && (fluid.is(FluidTags.LAVA) ? stride.holdsOnLava() : stride.holdsOnWater())
            && level.getFluidState(pos.above()).isEmpty() && context.isAbove(FLOOR, pos, true);
    }

    public static VoxelShape floor() {
        return FLOOR;
    }

    /** For the test panel ({@link EnergyPanel}). */
    static String panelWords(ServerPlayer player) {
        return isCarried(player) ? "carries him" : player.hasData(SorceryAttachments.STRIDES) && player.getData(SorceryAttachments.STRIDES).holdsOnWater() ? "ready" : "sprint with the skill key";
    }
}
