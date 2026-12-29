package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** A Black Flash of the second set is heard in place of the hit of its blow, and of nothing else. */
class BlowGivesWayTest {

    private static final Vec3 HERE = new Vec3(5.0, 64.0, 5.0);
    private static final Vec3 BESIDE = new Vec3(9.0, 64.0, 5.0);

    private final BlowGivesWay<String> blows = new BlowGivesWay<>();

    @Test
    void theHitGivesWayWhicheverOfTheTwoComesFirst() {
        assertFalse(blows.isLeftOut("weight", 1000, HERE));
        assertEquals(List.of("weight"), blows.flashLands(1000, HERE));
        assertTrue(blows.isLeftOut("hit", 1001, HERE));
        assertEquals(List.of(), blows.flashLands(1002, HERE), "it was stopped before");
    }

    @Test
    void theBlowsBeforeAndAfterItStay() {
        assertFalse(blows.isLeftOut("the blow before", 1000, HERE));
        assertEquals(List.of(), blows.flashLands(1000 + BlowGivesWay.WITHIN_MILLIS + 1, HERE));
        assertFalse(blows.isLeftOut("the blow after", 1000 + 2 * (BlowGivesWay.WITHIN_MILLIS + 1), HERE));
    }

    @Test
    void anotherFightersBlowStays() {
        assertFalse(blows.isLeftOut("his", 1000, BESIDE));
        assertEquals(List.of(), blows.flashLands(1000, HERE));
        assertFalse(blows.isLeftOut("his", 1000, BESIDE));
    }

    @Test
    void withoutABlackFlashEveryBlowIsHeard() {
        for (int blow = 0; blow < 5; blow++) {
            assertFalse(blows.isLeftOut("hit", blow, HERE));
        }
    }

    @Test
    void onlyHitsGiveWayAndNotThatOfFinalBlow() throws IOException {
        List<String> giveWay = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/epicfight_sorcery/sounds.json"))).getAsJsonObject().keySet()
            .stream().filter(name -> BlowGivesWay.isABlow(ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", name))).toList();
        assertTrue(giveWay.containsAll(List.of("hit.quick_special", "hit.massive_special", "hit.massive_kick", "hit.quick_sole", "hit.massive_smash", "impact.weight", "impact.depth")), giveWay.toString());
        assertTrue(giveWay.stream().noneMatch(List.of("hit.final", "set2.hit", "flash.hit", "impact.thrown", "second_impact.whole")::contains), giveWay.toString());
        assertFalse(BlowGivesWay.isABlow(ResourceLocation.fromNamespaceAndPath("epicfight", "hit.blunt")));
    }
}
