package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class FloorWaveTest {

    @Test
    void theBlockUnderTheFootCracksFirstAndThenTheOneItStandsNearestTo() {
        List<BlockPos> blocks = FloorWave.nearestBlocks(new Vec3(-3.1, 63.5, 7.4));
        assertEquals(9, blocks.size());
        assertEquals(new BlockPos(-4, 63, 7), blocks.get(0));
        assertEquals(new BlockPos(-3, 63, 7), blocks.get(1), "he stands near its edge");
        assertEquals(new BlockPos(-4, 63, 6), blocks.get(2));
    }
}
