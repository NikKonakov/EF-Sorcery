package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;

/** The one group of the test panel for all skills of cursed energy: a row for each skill the player has, in the order of {@link EnergySkill}. */
public final class EnergyPanel {
    private EnergyPanel() {}

    /** Call once from the mod's set-up. */
    public static void register() {
        TestPanelSources.register(EnergyPanel::rows);
    }

    private static void rows(ServerPlayer player, TestPanel.Builder panel) {
        boolean begun = false;
        for (EnergySkill skill : EnergySkill.values()) {
            if (!skill.has(player)) {
                continue;
            }
            if (!begun) {
                panel.section("Energy skills");
                panel.row("Skill key", SkillKey.words(player));
                begun = true;
            }
            panel.row(skill.shownName(), wordsOf(skill).apply(player));
        }
    }

    private static Function<ServerPlayer, String> wordsOf(EnergySkill skill) {
        return switch (skill) {
            case OUTBURST -> Outburst::panelWords;
            case THORNS -> Thorns::panelWords;
            case BREAK_FREE -> BreakFree::panelWords;
            case CURSED_SPRINT -> CursedRun::panelWords;
            case CURSED_DASH_FORWARD -> QuickLegs::dashWords;
            case CURSED_SIDE_DODGES -> QuickLegs::dodgeWords;
            case REDIRECT -> Redirect::panelWords;
            case RICOCHET -> Ricochet::panelWords;
            case PIERCE -> Pierce::panelWords;
            case RUBBLE -> Rubble::panelWords;
            case RUBBLE_CHUNK -> player -> "the Rubble is a chunk";
            case REBOUND -> Rebound::panelWords;
            case BORROWED_TIME -> BorrowedTime::panelWords;
            case CURSED_JUMP -> CursedJump::panelWords;
            case AIR_PUSHES -> player -> "up to " + AirPushes.most(player) + " after a jump";
            case JUMP_AT_ENEMY -> player -> "ready with a charged jump";
            case STORED_PULSE -> StoredPulse::panelWords;
            case SHOCK_SLOW -> player -> "in the Thorns' guard";
            case CRUSHING_TOUCH, PHANTOM_REACH -> player -> "in the Pierce's blow";
            case IMPLOSION, INSTANT_PULSE -> player -> "in place of the Outburst";
            case BLAST_ESCAPE, PHANTOM_SLIP -> player -> "as he breaks free";
            case PHANTOM_WALL, WALL_CRUSH -> player -> "part of Rebound";
            case ANY_BLOOD_PAYS, DEBTORS_FURY -> player -> "part of Borrowed time";
            case ARROW_CATCH -> KeptShot::panelWords;
            case WARDING_RING -> WardingRing::panelWords;
            case ENERGY_SURGE -> player -> "a quick tap of the energy key";
            case SURGE_BACK -> player -> "in place of the Energy surge";
            case CURSED_PRESENCE -> player -> "standing, the energy key held";
            case CURSED_SHROUD -> CursedShroud::panelWords;
            case CURSED_SENSE -> player -> "two taps of the skill key";
            case SURFACE_STRIDE -> SurfaceStride::panelWords;
            case WALL_VAULT -> WallVault::panelWords;
            case SKY_HANG -> SkyHang::panelWords;
            case HEAVY_GROUND -> HeavyGround::panelWords;
            case LIVING_BOMB -> player -> "a second impact in flight";
            case AFTERIMAGE_FEINT -> player -> "a dodge back";
            case AIR_MASTER -> player -> "part of the air pushes";
            case RISK_VOW, NO_GUARD_VOW -> RiskVow::panelWords;
            case SCATTER -> player -> "part of Ricochet";
        };
    }
}
