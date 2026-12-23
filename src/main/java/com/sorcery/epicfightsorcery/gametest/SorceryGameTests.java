package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.DashRules;
import com.sorcery.epicfightsorcery.cemoves.SorcererDodgeSkill;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.hint.LastWords;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

/**
 * Tests that run inside a real dedicated server, with no player and no window.
 * <p>
 * {@code ./gradlew runGameTestServer} starts a server with this mod and Epic Fight, builds a small
 * structure for each test in an empty world, runs the method inside it, and stops. CI runs that
 * command on every pull request (the "server-start" check). A unit test cannot see what these
 * tests see: whether the mod loads at all on a server, with its registries and data files.
 * <p>
 * NeoForge finds this class by the {@link GameTestHolder} annotation, and only in a development
 * run. In a player's game the class is never loaded.
 * <p>
 * To add a test: write another {@code public static void} method that takes a
 * {@link GameTestHelper} and give it {@code @GameTest(template = "empty")}. It must call
 * {@code helper.succeed()} when it is satisfied; a test that never does fails after 5 seconds.
 * docs/ci.md, section 6, has an example.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "sorcerygametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class SorceryGameTests {

    private SorceryGameTests() {
    }

    /**
     * The smoke test. If this method runs at all, the dedicated server has started with the mod:
     * every registry was filled, every data file was read and no client-only class was loaded.
     * The two checks inside guard against the test passing in a server that lost a mod.
     * <p>
     * "empty" is data/epicfight_sorcery/structure/empty.nbt, a 3x3x3 cube of air.
     */
    @GameTest(template = "empty")
    public static void serverStartsWithTheMod(GameTestHelper helper) {
        helper.assertTrue(ModList.get().isLoaded(EpicFightSorcery.MOD_ID), "Epic Fight: Sorcery is not loaded");
        helper.assertTrue(ModList.get().isLoaded("epicfight"), "Epic Fight is not loaded");
        helper.succeed();
    }

    /**
     * The Cursed mobs are in the tags the game reads, in a running server.
     * <p>
     * Since Minecraft 1.20.5 "undead" and "arthropod" come from entity type tags, not from the
     * Java class, so a Cursed Zombie is undead only because data/minecraft/tags/entity_type/
     * zombies.json lists it. A unit test can read that file; only a running server shows that the
     * game accepted it. If a tag file is broken or an id has a typo, this test fails, and in game
     * the mob would drown, ignore Smite or drop no relic.
     */
    @GameTest(template = "empty")
    public static void cursedMobsAreInTheirTags(GameTestHelper helper) {
        assertInTag(helper, SorceryEntities.CURSED_ZOMBIE.get(), EntityTypeTags.UNDEAD);
        assertInTag(helper, SorceryEntities.CURSED_HUSK.get(), EntityTypeTags.UNDEAD);
        assertInTag(helper, SorceryEntities.CURSED_SKELETON.get(), EntityTypeTags.UNDEAD);
        assertInTag(helper, SorceryEntities.CURSED_SPIDER.get(), EntityTypeTags.ARTHROPOD);

        // The relic drop and the spawn rules find the mobs through the mod's own tag.
        assertInTag(helper, SorceryEntities.CURSED_ZOMBIE.get(), SorceryTags.CURSED_MOBS);
        assertInTag(helper, SorceryEntities.CURSED_HUSK.get(), SorceryTags.CURSED_MOBS);
        assertInTag(helper, SorceryEntities.CURSED_SKELETON.get(), SorceryTags.CURSED_MOBS);
        assertInTag(helper, SorceryEntities.CURSED_SPIDER.get(), SorceryTags.CURSED_MOBS);
        helper.succeed();
    }

    /**
     * The config of CE Guard (step 6.1) is loaded and readable in a running server.
     * <p>
     * A server config has no values until a world runs, so a unit test can only read defaults.
     * Here the game has loaded {@code epicfight_sorcery-server.toml}; if the new key were
     * rejected, every block of a Sorcerer would crash on reading it.
     */
    @GameTest(template = "empty")
    public static void ceGuardConfigIsLoaded(GameTestHelper helper) {
        double staminaPerFullFocus = SorceryConfig.GUARD_STAMINA_PER_FULL_FOCUS.get();
        helper.assertTrue(staminaPerFullFocus >= 0.0, "guard.staminaPerFullFocus is negative: " + staminaPerFullFocus);
        double hpFraction = SorceryConfig.GUARD_FEAT_HP_FRACTION.get();
        helper.assertTrue(hpFraction >= 0.0 && hpFraction <= 1.0, "guard.feat.hpFraction is outside 0 to 1: " + hpFraction);
        helper.succeed();
    }

    /**
     * Epic Fight's guard accepts bare hands and plain items (the stand-in in
     * {@code cemoves/BareHandGuard}).
     * <p>
     * The stand-in changes each guard skill while Epic Fight builds it, and that works only if
     * the mod's listener was registered before the skills were built. Nothing fails loudly when
     * it is late: a Sorcerer simply cannot raise the guard without a weapon. This test reads the
     * finished skill in a running server. "Fist" is the weapon category of an empty hand and of
     * every item Epic Fight has no weapon data for. All guard skills go through the same
     * listener, so the plain guard speaks for the others.
     */
    @GameTest(template = "empty")
    public static void guardAcceptsBareHands(GameTestHelper helper) {
        Set<WeaponCategory> categories = EpicFightSkills.GUARD.get().getAvailableWeaponCategories();
        helper.assertTrue(categories.contains(CapabilityItem.WeaponCategories.FIST),
            "Epic Fight's guard skill does not list the fist category: the bare-hand stand-in was not applied");
        helper.assertTrue(categories.contains(CapabilityItem.WeaponCategories.PICKAXE),
            "Epic Fight's guard skill does not list the pickaxe category: tools did not get the stand-in");
        // Left alone on purpose: Epic Fight gives daggers no guard, and a bow draws with the same button.
        helper.assertFalse(categories.contains(CapabilityItem.WeaponCategories.DAGGER),
            "The stand-in must not give daggers a guard");
        helper.assertFalse(categories.contains(CapabilityItem.WeaponCategories.RANGED),
            "The stand-in must not give bows a guard");
        // Epic Fight's own entry is still there.
        helper.assertTrue(categories.contains(CapabilityItem.WeaponCategories.SWORD),
            "Epic Fight's guard skill lost the sword category");
        helper.succeed();
    }

    /**
     * A Sorcerer is given Epic Fight's Step skill, the dash, when the dodge slot is empty; a
     * Human is not; a slot that already holds a dodge skill is left alone
     * ({@code cemoves/SorcererDodgeSkill}).
     * <p>
     * The player is a stand-in with no client: NeoForge's "fake player". Epic Fight gives it the
     * same skill slots as a real one, and packets sent to it go nowhere.
     */
    @GameTest(template = "empty")
    public static void aSorcererIsGivenTheDash(GameTestHelper helper) {
        ServerPlayer player = standInPlayer(helper, "sorcery_test_dash");
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        SkillContainer dodge = patch.getPlayerSkills().getSkillContainerFor(SkillSlots.DODGE);
        helper.assertTrue(dodge != null, "the stand-in player has no dodge slot");
        // NeoForge keeps a fake player between tests and worlds may hand out starting skills: begin with an empty slot.
        dodge.setSkill(null);
        helper.assertTrue(dodge.getSkill() == null, "the dodge slot could not be emptied");

        helper.assertFalse(SorcererDodgeSkill.giveIfMissing(player), "a Human was given the dash");
        helper.assertTrue(dodge.getSkill() == null, "a Human's dodge slot was filled");

        SorceryPlayers.get(player).awaken();
        helper.assertTrue(SorcererDodgeSkill.giveIfMissing(player), "a Sorcerer with an empty dodge slot was not given the dash");
        helper.assertTrue(dodge.getSkill() == EpicFightSkills.STEP.get(), "the dodge slot does not hold Epic Fight's Step skill");
        helper.assertFalse(SorcererDodgeSkill.giveIfMissing(player), "the dash was given a second time");

        // A Sorcerer who learned Roll keeps Roll.
        ServerPlayer roller = standInPlayer(helper, "sorcery_test_dash_roll");
        ServerPlayerPatch rollerPatch = EpicFightCapabilities.getServerPlayerPatch(roller);
        helper.assertTrue(rollerPatch != null, "Epic Fight made no player object for the second stand-in player");
        SkillContainer rollerDodge = rollerPatch.getPlayerSkills().getSkillContainerFor(SkillSlots.DODGE);
        helper.assertTrue(rollerDodge != null, "the second stand-in player has no dodge slot");
        // Emptied first: putting in the skill a slot already holds answers "nothing changed".
        rollerDodge.setSkill(null);
        helper.assertTrue(rollerDodge.setSkill(EpicFightSkills.ROLL.get()), "Roll could not be put into the dodge slot");
        SorceryPlayers.get(roller).awaken();
        helper.assertFalse(SorcererDodgeSkill.giveIfMissing(roller), "a dodge slot that holds Roll was changed");
        helper.assertTrue(rollerDodge.getSkill() == EpicFightSkills.ROLL.get(), "Roll was replaced by Step");
        helper.succeed();
    }

    /**
     * The recoil of a blocked hit holds a bare-handed Sorcerer in place only for its first
     * {@code DashRules.GUARD_RECOIL_LOCK_SECONDS}, not for the whole half second: a mob in touch
     * lands a blocked hit every half second, and with a whole-clip lock the player could never
     * walk or turn between two of them. Epic Fight is asked what the registered clip allows at
     * two moments. It also has to allow a skill during the lock, or a dash could not start there.
     */
    @GameTest(template = "empty")
    public static void theGuardRecoilLetsGoBeforeTheNextBlockedHit(GameTestHelper helper) {
        ServerPlayer player = standInPlayer(helper, "sorcery_test_recoil");
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        StaticAnimation recoil = SorceryAnimations.TEMP_CROSS_GUARD_HIT.get();
        float early = DashRules.GUARD_RECOIL_LOCK_SECONDS / 2.0F;
        float late = DashRules.GUARD_RECOIL_LOCK_SECONDS + 0.05F;

        helper.assertTrue(recoil.getState(EntityState.MOVEMENT_LOCKED, patch, early), "the recoil does not hold the player at its start");
        helper.assertTrue(recoil.getState(EntityState.TURNING_LOCKED, patch, early), "the recoil does not stop turning at its start");
        helper.assertTrue(recoil.getState(EntityState.SKILL_EXECUTABLE, patch, early), "no skill may start during the recoil, so a dash could not");
        helper.assertFalse(recoil.getState(EntityState.MOVEMENT_LOCKED, patch, late), "the recoil still locks walking after its lock time");
        helper.assertFalse(recoil.getState(EntityState.TURNING_LOCKED, patch, late), "the recoil still locks turning after its lock time");
        helper.assertTrue(recoil.getState(EntityState.SKILL_EXECUTABLE, patch, late), "no skill may start after the lock time, so a dash could not");
        helper.succeed();
    }

    /**
     * A Cursed mob killed by a player reaches the rule of its last words ({@code hint/LastWords});
     * a plain mob does not, and neither does a Cursed one while hints are off in the config.
     * <p>
     * The line itself is not seen here: a stand-in player has no screen and gets no player ticks.
     */
    @GameTest(template = "empty")
    public static void onlyACursedMobHasLastWords(GameTestHelper helper) {
        ServerPlayer player = standInPlayer(helper, "last_words");
        // The game keeps one stand-in per name, so a second run in the same world would find the first one's switch.
        player.removeData(SorceryAttachments.LAST_WORDS);
        helper.assertTrue(LastWords.toggleAlways(player), "the tester's switch did not go on");

        kill(helper, EntityType.HUSK, player);
        helper.assertFalse(LastWords.aboutToSpeak(player), "a plain husk spoke");

        // Set for this one kill only. Tests share the server's one thread, so no other test sees it.
        boolean before = SorceryConfig.HINTS_ENABLED.get();
        SorceryConfig.HINTS_ENABLED.set(false);
        try {
            kill(helper, SorceryEntities.CURSED_HUSK.get(), player);
        } finally {
            SorceryConfig.HINTS_ENABLED.set(true);
        }
        helper.assertFalse(LastWords.aboutToSpeak(player), "a Cursed husk spoke although hints are off");

        try {
            kill(helper, SorceryEntities.CURSED_HUSK.get(), player);
        } finally {
            SorceryConfig.HINTS_ENABLED.set(before);
        }
        helper.assertTrue(LastWords.aboutToSpeak(player), "a Cursed husk killed by a player did not speak");
        helper.succeed();
    }

    private static void kill(GameTestHelper helper, EntityType<? extends Husk> type, ServerPlayer player) {
        Husk husk = helper.spawn(type, new BlockPos(1, 1, 1));
        husk.hurt(helper.getLevel().damageSources().playerAttack(player), 10_000.0F);
        helper.assertFalse(husk.isAlive(), "the " + EntityType.getKey(type) + " survived");
    }

    /** A stand-in player with fresh Sorcery data, as in {@link FightRulesGameTests}. */
    private static ServerPlayer standInPlayer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        return player;
    }

    private static void assertInTag(GameTestHelper helper, EntityType<?> type, TagKey<EntityType<?>> tag) {
        helper.assertTrue(type.is(tag), EntityType.getKey(type) + " is not in the tag #" + tag.location());
    }
}
