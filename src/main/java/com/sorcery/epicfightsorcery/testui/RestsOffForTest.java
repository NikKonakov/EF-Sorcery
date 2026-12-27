package com.sorcery.epicfightsorcery.testui;

import com.sorcery.epicfightsorcery.defense.DefenseState;
import com.sorcery.epicfightsorcery.defense.PerfectDodgePayload;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialCooldowns;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The switch "No cooldowns" of the test menu holds for the dash and the dodges too (the author, playing: the setting "does
 * not reach the dashes. This has to be repaired"). With it on, a dash or dodge that is used up is back as soon as the move
 * itself is over, in every style.
 * <p>
 * The rests of dash and dodge are kept on both sides ({@code defense/DefenseState}), so his client has to be told: with the
 * packet a perfect dodge gives a dodge back with, which does nothing but end those rests. The Trickster's pair stays a pair:
 * while the second move of it may still follow, nothing is given back, or his next move would be a first one again.
 * <p>
 * Stamina is not this switch's: a dodge costs what it costs, unless the row "Endless" has "Stamina" on.
 */
public final class RestsOffForTest {
    private RestsOffForTest() {}

    /** Called by {@link TestUi#init}. */
    static void init() {
        NeoForge.EVENT_BUS.addListener(RestsOffForTest::afterPlayerTick);
    }

    private static void afterPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            givesBack(player);
        }
    }

    /**
     * Server: for a tester with "No cooldowns" on, ends the rests of his dash and his dodges that have begun. Public for the
     * server tests.
     *
     * @return whether anything came back
     */
    public static boolean givesBack(ServerPlayer player) {
        // Asked with hasData first, so that nothing is made for a player who never dodged.
        if (!SpecialCooldowns.isOffForTest(player) || !player.hasData(SorceryAttachments.DEFENSE_STATE)) {
            return false;
        }
        DefenseState state = player.getData(SorceryAttachments.DEFENSE_STATE);
        long now = player.level().getGameTime();
        // A rest counts from the end of its move: before that he is still in the dash or dodge.
        boolean dodges = state.missing(now) > 0 && state.nextDodge(now).from() <= now && !state.maySecond(now);
        boolean dash = !state.mayDash(now) && state.dashRest().from() <= now;
        if (!dodges && !dash) {
            return false;
        }
        state.comesBack(dodges, dash);
        PacketDistributor.sendToPlayer(player, new PerfectDodgePayload(dodges, dash));
        return true;
    }
}
