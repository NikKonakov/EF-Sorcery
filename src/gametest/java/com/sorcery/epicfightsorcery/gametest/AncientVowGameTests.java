package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.AirPushes;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.vow.AshAndBlood;
import com.sorcery.epicfightsorcery.energy.vow.Weightlessness;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows.Answer;
import com.sorcery.epicfightsorcery.progress.vow.VowDeeds;
import com.sorcery.epicfightsorcery.progress.vow.Vows;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** The Ancient Vows in the game: where their scrolls come from, the one slot, and what each vow gives and takes. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AncientVowGameTests {
    private AncientVowGameTests() {}

    private static final float NEAR = 0.001F;
    /** So many chests that a scroll with any chance worth the name lies in one of them. */
    private static final int CHESTS = 400;

    /** Somebody who stands with a full bar, a full heart and the skill key down, and has found no vow. */
    static ServerPlayerPatch sorcerer(GameTestHelper helper) {
        ServerPlayerPatch patch = CursedJumpGameTests.jumper(helper, FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        player.setPos(SpecialMoveGameTests.FIELD);
        player.setHealth(player.getMaxHealth());
        forgets(player);
        return patch;
    }

    static ServerPlayerPatch keeper(GameTestHelper helper, AncientVow vow) {
        ServerPlayerPatch patch = sorcerer(helper);
        AncientVows.turnForTest(patch.getOriginal(), vow);
        return patch;
    }

    private static void forgets(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        data.setSkillTree(data.getSkillTree().withVows(Vows.NONE));
        player.removeData(SorceryAttachments.BURNS_UNTIL);
        player.removeData(SorceryAttachments.OVERTIME);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        player.removeAllEffects();
        player.getInventory().clearContent();
    }

    static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        forgets(player);
        player.setHealth(player.getMaxHealth());
        player.setExperienceLevels(0);
        SorceryPlayers.get(player).setFocus(0.0F);
        CursedJumpGameTests.leave(patch);
    }

    static void fights(ServerPlayer player) {
        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(UUID.randomUUID());
    }

    static void expect(List<String> wrong, String what, Object due, Object is) {
        if (!due.equals(is)) {
            wrong.add(what + ": " + is + " in place of " + due);
        }
    }

    static void near(List<String> wrong, String what, double due, double is) {
        if (Math.abs(due - is) > NEAR) {
            wrong.add(what + ": " + is + " in place of " + due);
        }
    }

    static void done(GameTestHelper helper, List<String> wrong) {
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static boolean reads(ServerPlayer player, AncientVow vow) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SorceryItems.VOW_SCROLLS.get(vow).get()));
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        return player.getMainHandItem().isEmpty();
    }

    /** The first scroll goes into the slot, the second waits in the book. A Human reads nothing, and nobody loses a scroll he cannot use. */
    @GameTest(template = "empty")
    public static void aScrollTeachesItsVowOnce(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        data.setPath(SorceryPath.HUMAN);
        expect(wrong, "a Human used it up", false, reads(player, AncientVow.STILL_CORE));
        data.setPath(SorceryPath.SORCERER);
        expect(wrong, "the first was used up", true, reads(player, AncientVow.STILL_CORE));
        expect(wrong, "the first is kept", true, AncientVows.keeps(player, AncientVow.STILL_CORE));
        expect(wrong, "the same again was used up", false, reads(player, AncientVow.STILL_CORE));
        expect(wrong, "the second was used up", true, reads(player, AncientVow.WEIGHTLESSNESS));
        expect(wrong, "the slot", Optional.of(AncientVow.STILL_CORE), AncientVows.of(player).kept());
        leave(patch);
        done(helper, wrong);
    }

    /** Another vow costs levels, none costs nothing, and neither goes in a fight or for one he has not found. */
    @GameTest(template = "empty")
    public static void anotherVowIsPaidWithLevelsOutsideAFight(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        TestPlayers.ordinaryPlay(player);
        int price = SorceryConfig.VOWS.switchLevels.get();
        AncientVows.finds(player, AncientVow.STILL_CORE);
        AncientVows.finds(player, AncientVow.ASH_AND_BLOOD);
        Optional<AncientVow> ash = Optional.of(AncientVow.ASH_AND_BLOOD);
        player.setExperienceLevels(price - 1);
        expect(wrong, "one level short", Answer.TOO_FEW_LEVELS, AncientVows.choose(player, ash));
        player.setExperienceLevels(price + 2);
        expect(wrong, "not found", Answer.NOT_FOUND, AncientVows.choose(player, Optional.of(AncientVow.WEIGHTLESSNESS)));
        fights(player);
        expect(wrong, "in a fight", Answer.IN_A_FIGHT, AncientVows.choose(player, ash));
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        expect(wrong, "the change", Answer.OK, AncientVows.choose(player, ash));
        expect(wrong, "levels left", 2, player.experienceLevel);
        expect(wrong, "the slot", ash, AncientVows.of(player).kept());
        expect(wrong, "the same again", Answer.NOTHING_NEW, AncientVows.choose(player, ash));
        expect(wrong, "none", Answer.OK, AncientVows.choose(player, Optional.empty()));
        expect(wrong, "levels after giving it up", 2, player.experienceLevel);
        leave(patch);
        done(helper, wrong);
    }

    /** The guardian of each structure drops the scroll of its vow, once for whoever has it or knows it. */
    @GameTest(template = "empty")
    public static void theGuardianOfTheStructureGivesTheScroll(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        for (AncientVow vow : AncientVow.values()) {
            Mob guardian = (Mob) VowDeeds.guardianOf(vow).create(player.serverLevel());
            guardian.moveTo(SpecialMoveGameTests.FIELD.add(0.0, 0.0, 2.0));
            player.level().addFreshEntity(guardian);
            guardian.setTarget(player);
            expect(wrong, "the scroll of " + vow, Optional.of(vow), VowDeeds.gives(player, guardian));
            List<ItemEntity> lie = player.level().getEntitiesOfClass(ItemEntity.class, guardian.getBoundingBox().inflate(2.0),
                item -> item.getItem().is(SorceryItems.VOW_SCROLLS.get(vow).get()));
            expect(wrong, "scrolls on the ground for " + vow, 1, lie.size());
            lie.forEach(ItemEntity::discard);
            AncientVows.finds(player, vow);
            expect(wrong, "again for " + vow, Optional.empty(), VowDeeds.gives(player, guardian));
            guardian.discard();
        }
        Mob zombie = DefenseGameTests.toughZombie(helper, 2.0);
        expect(wrong, "a zombie", Optional.empty(), VowDeeds.gives(player, zombie));
        zombie.discard();
        leave(patch);
        done(helper, wrong);
    }

    /** Every vow has a chest its scroll can lie in: the loot of the structures is asked as the game asks it. */
    @GameTest(template = "empty")
    public static void everyScrollLiesInTheChestsOfItsStructure(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (AncientVow vow : AncientVow.values()) {
            ResourceKey<LootTable> table = switch (vow) {
                case STILL_CORE -> BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS;
                case ASH_AND_BLOOD -> BuiltInLootTables.BASTION_TREASURE;
                case WEIGHTLESSNESS -> BuiltInLootTables.END_CITY_TREASURE;
                case BLIND_SIGHT -> BuiltInLootTables.ANCIENT_CITY;
                case OVERTIME -> BuiltInLootTables.WOODLAND_MANSION;
                // The monument has no chest.
                case CRUSHING_TIDE -> BuiltInLootTables.UNDERWATER_RUIN_BIG;
            };
            LootTable loot = helper.getLevel().getServer().reloadableRegistries().getLootTable(table);
            int found = 0;
            for (int chest = 0; chest < CHESTS; chest++) {
                LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .create(table == BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS ? LootContextParamSets.VAULT : LootContextParamSets.CHEST);
                found += (int) loot.getRandomItems(params, chest).stream().filter(stack -> stack.is(SorceryItems.VOW_SCROLLS.get(vow).get())).count();
            }
            if (found == 0 || found == CHESTS) {
                wrong.add(BuiltInRegistries.ITEM.getKey(SorceryItems.VOW_SCROLLS.get(vow).get()) + " lies in " + found + " of " + CHESTS + " chests");
            }
        }
        done(helper, wrong);
    }

    /** Still Core: the reserve is deeper, hits fill less, and the Focus waits as long as no fight is on. */
    @GameTest(template = "empty")
    public static void theStillCoreHoldsMuchAndFillsLittle(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        Mob zombie = DefenseGameTests.toughZombie(helper, 2.0);
        zombie.setTarget(player);
        CeTuning tuning = SorceryConfig.ceTuning();
        float[] dealt = new float[2];
        float[] taken = new float[2];
        float[] focus = new float[3];
        int tenMinutes = 12000;
        for (int vow = 0; vow < 2; vow++) {
            if (vow == 1) {
                AncientVows.turnForTest(player, AncientVow.STILL_CORE);
            }
            data.setCursedEnergy(0.0F);
            CursedEnergy.hitDealt(player, zombie, 4.0F, zombie.getHealth());
            dealt[vow] = data.getCursedEnergy();
            data.setCursedEnergy(0.0F);
            player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(zombie.getUUID());
            CursedEnergy.hitTaken(player, zombie, 4.0F);
            taken[vow] = data.getCursedEnergy();
            near(wrong, "the reserve", CeModel.shareOf((vow == 1 ? SorceryConfig.VOWS.stillCoreReserve : SorceryConfig.ENERGY.reserveShare).get().floatValue(), tuning), CursedEnergy.reserveOf(player));
            zombie.setTarget(null);
            player.getData(SorceryAttachments.COMBAT_STATE).clear();
            data.setFocus(0.5F);
            FocusCharge.heldFromNow(player);
            FocusCharge.leakAfterHold(player, tenMinutes, player.level().getGameTime() + tenMinutes);
            focus[vow] = data.getFocus();
            zombie.setTarget(player);
        }
        fights(player);
        data.setFocus(0.5F);
        FocusCharge.heldFromNow(player);
        FocusCharge.leakAfterHold(player, tenMinutes, player.level().getGameTime() + tenMinutes);
        focus[2] = data.getFocus();
        double times = SorceryConfig.VOWS.stillCoreGain.get();
        near(wrong, "for a hit he deals", dealt[0] * times, dealt[1]);
        near(wrong, "for a hit he takes", taken[0] * times, taken[1]);
        expect(wrong, "a hit gives something (" + dealt[0] + ", " + taken[0] + ")", true, dealt[0] > 0.0F && taken[0] > 0.0F);
        expect(wrong, "Focus without the vow, with it, and with it in a fight", List.of(0.0F, 0.5F, 0.0F), List.of(focus[0], focus[1], focus[2]));
        zombie.discard();
        leave(patch);
        done(helper, wrong);
    }

    /** Ash and Blood: the bar pays first and the blood the rest, for a moment skills hurt more, and the last half heart is not for sale. */
    @GameTest(template = "empty")
    public static void bloodPaysForWhatTheBarDoesNotHold(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        EnergySkill skill = EnergySkill.OUTBURST;
        EnergySkillGameTests.tries(player, skill);
        float price = skill.price();
        float half = price / 2.0F;
        data.setCursedEnergy(half);
        expect(wrong, "payable without the vow", false, skill.canPay(player));
        AncientVows.turnForTest(player, AncientVow.ASH_AND_BLOOD);
        float before = player.getHealth();
        expect(wrong, "payable with it", true, skill.canPay(player) && skill.pay(player));
        near(wrong, "the bar", 0.0, data.getCursedEnergy());
        near(wrong, "health paid", half / (SorceryConfig.VOWS.ashEnergyPerHeart.get() / 2.0), before - player.getHealth());
        expect(wrong, "fire", true, player.hasEffect(MobEffects.FIRE_RESISTANCE));

        Mob zombie = DefenseGameTests.toughZombie(helper, 2.0);
        near(wrong, "a skill after it", 10.0 * SorceryConfig.VOWS.ashPower.get(), hurts(player, zombie, 10.0F));
        player.removeData(SorceryAttachments.BURNS_UNTIL);
        near(wrong, "a skill later", 10.0, hurts(player, zombie, 10.0F));
        zombie.discard();

        data.setCursedEnergy(0.0F);
        player.setHealth(1.5F);
        expect(wrong, "with half a heart and a bit", false, skill.canPay(player) || skill.pay(player));
        near(wrong, "health after the refusal", 1.5, player.getHealth());

        expect(wrong, "food out of a fight", true, AshAndBlood.isHealedByFood(player));
        fights(player);
        expect(wrong, "food in a fight", false, AshAndBlood.isHealedByFood(player));
        float hungry = healsByFood(player);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        float healed = healsByFood(player);
        near(wrong, "healed by food in a fight", 0.0, hungry);
        expect(wrong, "healed by food after it", true, healed > 0.0F);
        if (skill.isOnFor(player)) {
            skill.turn(player);
        }
        leave(patch);
        done(helper, wrong);
    }

    /** What the damage of an outburst is worth after NeoForge's first event. */
    static double hurts(ServerPlayer player, Mob target, float amount) {
        ResourceKey<DamageType> type = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "outburst"));
        DamageSource source = new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), player, player);
        DamageContainer damage = new DamageContainer(source, amount);
        CommonHooks.onEntityIncomingDamage(target, damage);
        return damage.getNewDamage();
    }

    /** Lets a full stomach work for some seconds. */
    private static float healsByFood(ServerPlayer player) {
        player.setHealth(5.0F);
        player.getFoodData().setFoodLevel(20);
        player.getFoodData().setSaturation(10.0F);
        for (int tick = 0; tick < 100; tick++) {
            player.getFoodData().tick(player);
        }
        return player.getHealth() - 5.0F;
    }

    /** Weightlessness: harder blows from the air and no fall; on the ground a push goes farther and a block costs more. */
    @GameTest(template = "empty")
    public static void whoeverWeighsNothingIsStrongInTheAirAlone(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        double[][] blow = new double[2][2];
        double[] pushed = new double[2];
        double[] fall = new double[2];
        double[] block = new double[2];
        for (int vow = 0; vow < 2; vow++) {
            if (vow == 1) {
                AncientVows.turnForTest(player, AncientVow.WEIGHTLESSNESS);
            }
            for (int air = 0; air < 2; air++) {
                Mob zombie = DefenseGameTests.toughZombie(helper, 1.5);
                player.setOnGround(air == 0);
                float before = zombie.getHealth();
                zombie.hurt(patch.getDamageSource(Animations.FIST_AUTO1, InteractionHand.MAIN_HAND), 8.0F);
                blow[vow][air] = before - zombie.getHealth();
                zombie.discard();
            }
            player.setOnGround(true);
            player.setDeltaMovement(Vec3.ZERO);
            patch.knockBackEntity(player.position().add(0.0, 0.0, 1.0), 0.5F);
            pushed[vow] = player.getDeltaMovement().horizontalDistance();
            player.setDeltaMovement(Vec3.ZERO);
            float[] asked = CommonHooks.onLivingFall(player, 12.0F, 1.0F);
            fall[vow] = asked == null ? 0.0 : asked[1];
        }
        near(wrong, "a blow on the ground", blow[0][0], blow[1][0]);
        expect(wrong, "a blow in the air is worth " + SorceryConfig.VOWS.weightlessAirDamage.get() + " times as much (" + blow[0][1] + ", " + blow[1][1] + ")", true,
            Math.abs(blow[1][1] - blow[0][1] * SorceryConfig.VOWS.weightlessAirDamage.get()) < 0.05 * blow[0][1]);
        expect(wrong, "a push (" + pushed[0] + ", " + pushed[1] + ")", true, pushed[0] > 0.0 && Math.abs(pushed[1] - pushed[0] * SorceryConfig.VOWS.weightlessPushedFarther.get()) < 0.01);
        expect(wrong, "a fall without the vow", 1.0, fall[0]);
        near(wrong, "a fall with it", 0.0, fall[1]);

        AncientVows.turnForTest(player, AncientVow.WEIGHTLESSNESS);
        for (int vow = 0; vow < 2; vow++) {
            if (vow == 1) {
                AncientVows.turnForTest(player, AncientVow.WEIGHTLESSNESS);
            }
            Mob zombie = DefenseGameTests.toughZombie(helper, 1.5);
            DefenseGameTests.staminaPaysForBlocks(player);
            DefenseGameTests.raiseGuardForAPlainBlock(helper, patch);
            // Epic Fight asks more for each block that follows another.
            patch.getSkill(SkillSlots.GUARD).getDataManager().setData(EpicFightSkillDataKeys.PENALTY, 0.0F);
            patch.setStamina(patch.getMaxStamina());
            DefenseGameTests.blow(patch, zombie);
            block[vow] = patch.getMaxStamina() - patch.getStamina();
            zombie.discard();
        }
        expect(wrong, "a block (" + block[0] + ", " + block[1] + ")", true, block[0] > 0.0 && Math.abs(block[1] - block[0] * SorceryConfig.VOWS.weightlessGuardCost.get()) < 0.01);
        leave(patch);
        done(helper, wrong);
    }

    /** The two pushes of the vow come first and cost nothing; those of the skill follow for their price. */
    @GameTest(template = "empty")
    public static void theFirstPushesOffTheAirAreFree(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = keeper(helper, AncientVow.WEIGHTLESSNESS);
        ServerPlayer player = patch.getOriginal();
        float full = CursedJumpGameTests.energy(player);
        int free = Weightlessness.freePushes(player);
        int usual = AirPushes.most(player) - free;
        int made = 0;
        player.jumpFromGround();
        player.setOnGround(false);
        CursedJumpGameTests.ticks(patch, 3);
        while (made < free + usual + 2 && AirPushes.push(player, new Vec3(0.0, 0.0, 1.0))) {
            CursedJumpGameTests.ticks(patch, 7);
            made++;
            near(wrong, "paid after push " + made, Math.max(0, made - free) * EnergySkill.AIR_PUSHES.priceFor(player), full - CursedJumpGameTests.energy(player));
        }
        expect(wrong, "pushes", free + usual, made);
        expect(wrong, "the skill gives some too", true, usual > 0);

        // With an empty bar the free ones are left.
        player.setOnGround(true);
        CursedJumpGameTests.ticks(patch, 3);
        SorceryPlayers.get(player).setCursedEnergy(0.0F);
        player.jumpFromGround();
        player.setOnGround(false);
        CursedJumpGameTests.ticks(patch, 3);
        made = 0;
        while (made < free + usual + 2 && AirPushes.push(player, new Vec3(0.0, 0.0, 1.0))) {
            CursedJumpGameTests.ticks(patch, 7);
            made++;
        }
        expect(wrong, "pushes with an empty bar", free, made);
        leave(patch);
        done(helper, wrong);
    }
}
