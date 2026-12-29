package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.SorcererFist;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlot;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlotPayload;
import com.sorcery.epicfightsorcery.combat.hotbar.HeldWeapon;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.progress.awakening.Reinforcement;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.network.client.CPChangePlayerMode;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The empty slot ({@link EmptySlot}) on a running server, with a real player whose client is
 * played by the test ({@link TestPlayers#join}): is the hand empty for everybody who asks, does
 * nothing stay in it, and is no item lost or doubled on the way?
 * <p>
 * The mouse wheel, the keys and the drawn cell are on the client, which no check on GitHub starts.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EmptySlotGameTests {
    private EmptySlotGameTests() {}

    /** The slot that is selected all the time in these tests, with a sword in it. */
    private static final int BESIDE = 2;

    /** The game's tick and that of the player have both been, whatever their order. */
    private static final int NEXT_TICK = 2;

    /** A Sorcerer with an iron sword in the selected slot, and nothing else. */
    private static ServerPlayer sorcererWithASword(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryPlayers.get(player).awaken();
        Inventory inventory = player.getInventory();
        inventory.selected = BESIDE;
        inventory.setItem(BESIDE, new ItemStack(Items.IRON_SWORD));
        return player;
    }

    private static void choose(ServerPlayer player) {
        TestPlayers.sendFromClient(player, new EmptySlotPayload(true, false));
    }

    private static void assertEmptyHand(GameTestHelper helper, ServerPlayer player, String after) {
        helper.assertTrue(EmptySlot.isChosen(player), "the empty slot is no longer chosen after " + after);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "after " + after + " the hand holds " + player.getMainHandItem());
        helper.assertTrue(player.getInventory().getItem(BESIDE).is(Items.IRON_SWORD),
            "after " + after + " the slot beside holds " + player.getInventory().getItem(BESIDE));
    }

    private static int count(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item);
    }

    private static int onTheFloor(ServerPlayer player, Item item) {
        return player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2.0)).stream()
            .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /**
     * With a sword in the selected slot: Epic Fight sees the fists of the style, the special of the bare
     * hands is in its slot, the sword's damage is off, another player is shown an empty hand; and once
     * the slot is left, the sword is back.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void inTheEmptySlotTheHandIsEmptyForEverybody(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        ServerPlayer watcher = TestPlayers.join(helper);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);

        // The watcher's game needs a moment until the other player is there.
        helper.runAfterDelay(20, () -> {
            double withTheSword = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            helper.assertTrue(patch.getSkill(SkillSlots.WEAPON_INNATE).getSkill() != SorcerySkills.STYLE_SPECIAL.get(),
                "with a sword the special of the bare hands is in the slot, so this test shows nothing");
            TestPlayers.forgetReceived(watcher);
            choose(player);

            assertEmptyHand(helper, player, "choosing it");
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty(), "the main hand's equipment is not empty");
            helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND) == SorcererFist.capabilityFor(player),
                "Epic Fight does not see the bare hands of the style");
            helper.assertTrue(FocusCharge.carrierOf(player.getMainHandItem()) == CeModel.Carrier.FIST && Reinforcement.appliesTo(player),
                "for the mod the hand is not a bare fist");

            helper.runAfterDelay(NEXT_TICK, () -> {
                helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) < withTheSword, "the sword's damage is still there");
                helper.assertTrue(patch.getSkill(SkillSlots.WEAPON_INNATE).getSkill() == SorcerySkills.STYLE_SPECIAL.get(),
                    "the special of the bare hands is not in its slot");
                boolean shownEmpty = TestPlayers.receivedFromTheGame(watcher, ClientboundSetEquipmentPacket.class).stream()
                    .filter(packet -> packet.getEntity() == player.getId())
                    .flatMap(packet -> packet.getSlots().stream())
                    .anyMatch(slot -> slot.getFirst() == EquipmentSlot.MAINHAND && slot.getSecond().isEmpty());
                helper.assertTrue(shownEmpty, "another player still sees the sword");

                TestPlayers.sendFromClient(player, new EmptySlotPayload(false, false));
                helper.assertTrue(player.getMainHandItem().is(Items.IRON_SWORD), "the sword is not back in the hand");
                helper.succeed();
            });
        });
    }

    /** A pickaxe in the selected slot does not dig for the bare hand, and nothing breaks for want of an item. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void theBareHandDigsAsABareHand(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        BlockState stone = Blocks.STONE.defaultBlockState();
        player.getInventory().setItem(BESIDE, ItemStack.EMPTY);
        float bare = player.getInventory().getDestroySpeed(stone);
        player.getInventory().setItem(BESIDE, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(player.getInventory().getDestroySpeed(stone) > bare, "a pickaxe is not faster than a hand");
        choose(player);
        helper.assertTrue(player.getInventory().getDestroySpeed(stone) == bare, "the pickaxe beside the empty slot digs");
        helper.assertTrue(!player.getInventory().getSelected().isCorrectToolForDrops(stone), "stone drops for a bare hand");
        helper.succeed();
    }

    /** Loot from the floor, the key that swaps the hands and the drop key: the hand stays empty, and everything is still there once. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void lootAndTheKeysLeaveTheHandEmpty(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH, 3));
        choose(player);

        ItemEntity loot = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.ROTTEN_FLESH, 2));
        loot.setNoPickUpDelay();
        player.level().addFreshEntity(loot);
        loot.playerTouch(player);
        assertEmptyHand(helper, player, "picking up loot");
        helper.assertTrue(count(player, Items.ROTTEN_FLESH) == 2, "the loot is not in the inventory");

        key(player, ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND);
        assertEmptyHand(helper, player, "swapping the hands");
        helper.assertTrue(player.getOffhandItem().is(Items.TORCH) && player.getOffhandItem().getCount() == 3, "the off hand lost its torches");

        key(player, ServerboundPlayerActionPacket.Action.DROP_ITEM);
        key(player, ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS);
        assertEmptyHand(helper, player, "the drop key");
        helper.assertTrue(onTheFloor(player, Items.IRON_SWORD) == 0, "the drop key threw the sword that is not in the hand");

        // The same key while something is passing through the hand throws that, and not the sword.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE, 2));
        key(player, ServerboundPlayerActionPacket.Action.DROP_ITEM);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && onTheFloor(player, Items.APPLE) == 1 && count(player, Items.IRON_SWORD) == 1,
            "the drop key took the sword beside the empty slot");
        helper.succeed();
    }

    private static void key(ServerPlayer player, ServerboundPlayerActionPacket.Action action) {
        player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(action, BlockPos.ZERO, Direction.DOWN));
    }

    /** What a command or another mod puts straight into the hand is in the inventory a tick later, once. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void whatIsPutIntoTheHandMovesIntoTheInventory(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        choose(player);
        player.server.getCommands().performPrefixedCommand(player.server.createCommandSourceStack().withSuppressedOutput(),
            "item replace entity " + player.getUUID() + " weapon.mainhand with minecraft:apple 5");
        helper.assertTrue(player.getMainHandItem().is(Items.APPLE), "the command did not reach the hand, so this test shows nothing");
        helper.runAfterDelay(NEXT_TICK, () -> {
            assertEmptyHand(helper, player, "a command");
            helper.assertTrue(count(player, Items.APPLE) == 5, "there are " + count(player, Items.APPLE) + " apples in place of 5");

            // No room: it falls to the floor and is not lost.
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                if (player.getInventory().getItem(slot).isEmpty()) {
                    player.getInventory().setItem(slot, new ItemStack(Items.WOODEN_SWORD));
                }
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 4));
            helper.runAfterDelay(NEXT_TICK, () -> {
                assertEmptyHand(helper, player, "an item with no room for it");
                helper.assertTrue(count(player, Items.DIAMOND) + onTheFloor(player, Items.DIAMOND) == 4, "the diamonds are gone");

                // In creative mode a full inventory swallows an item: here it must not.
                player.setGameMode(GameType.CREATIVE);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHER_STAR));
                helper.runAfterDelay(NEXT_TICK, () -> {
                    helper.assertTrue(onTheFloor(player, Items.NETHER_STAR) == 1, "the nether star is gone");
                    helper.succeed();
                });
            });
        });
    }

    /**
     * Epic Fight lays the off hand's weapon into the main hand for the moment of an off-hand hit and
     * takes it back ({@code LivingEntityPatch.setOffhandDamage}, {@code recoverMainhandDamage}). The
     * same four calls as there: the weapon must not be there twice afterwards.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void aHitWithTheOffHandDoublesNothing(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        player.setItemInHand(InteractionHand.OFF_HAND, axe);
        choose(player);
        ItemStack mainHand = player.getMainHandItem();

        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        player.setItemInHand(InteractionHand.OFF_HAND, mainHand);
        helper.assertTrue(player.getMainHandItem() == axe, "the hit does not find the off hand's weapon in the main hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
        player.setItemInHand(InteractionHand.OFF_HAND, axe);

        helper.runAfterDelay(NEXT_TICK, () -> {
            assertEmptyHand(helper, player, "a hit with the off hand");
            helper.assertTrue(player.getOffhandItem() == axe && count(player, Items.IRON_AXE) == 1,
                "there are " + count(player, Items.IRON_AXE) + " axes");
            helper.succeed();
        });
    }

    /** The pick key takes the block into the hand as always, and the client is told that the empty slot is left. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void thePickKeyLeavesTheEmptySlot(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        // A full hotbar: the picked block has to change places with the sword.
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (slot != BESIDE) {
                player.getInventory().setItem(slot, new ItemStack(Items.WOODEN_SWORD));
            }
        }
        player.getInventory().setItem(20, new ItemStack(Items.COBBLESTONE, 7));
        choose(player);
        TestPlayers.forgetReceived(player);
        player.connection.handlePickItem(new ServerboundPickItemPacket(20));

        helper.assertTrue(!EmptySlot.isChosen(player) && player.getMainHandItem().is(Items.COBBLESTONE),
            "the hand holds " + player.getMainHandItem());
        helper.assertTrue(count(player, Items.IRON_SWORD) == 1 && count(player, Items.COBBLESTONE) == 7, "picking lost an item");
        helper.assertTrue(TestPlayers.received(player, EmptySlotPayload.class).equals(List.of(new EmptySlotPayload(false, false))),
            "the client was told " + TestPlayers.received(player, EmptySlotPayload.class));

        // The creative one runs on the client; the method is the same class's.
        choose(player);
        player.getInventory().setPickedItem(new ItemStack(Items.COBBLESTONE));
        helper.assertTrue(!EmptySlot.isChosen(player) && player.getMainHandItem().is(Items.COBBLESTONE), "the creative pick is not in the hand");
        helper.succeed();
    }

    /** Minecraft's own packet for a slot leaves the empty one, and coming back to the slot beside it does not choose it again. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void anotherSlotLeavesTheEmptyOne(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        player.getInventory().setItem(5, new ItemStack(Items.BREAD));
        choose(player);
        player.connection.handleSetCarriedItem(new ServerboundSetCarriedItemPacket(5));
        helper.assertTrue(player.getMainHandItem().is(Items.BREAD), "slot 6 is not in the hand");
        helper.runAfterDelay(NEXT_TICK, () -> {
            player.connection.handleSetCarriedItem(new ServerboundSetCarriedItemPacket(BESIDE));
            helper.assertTrue(player.getMainHandItem().is(Items.IRON_SWORD), "the slot beside is still taken for the empty one");
            helper.succeed();
        });
    }

    /** A Human has no empty slot, and neither has anybody while the config says no; who has it chosen gets the selected slot back. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void onlyASorcererHasItAndOnlyWhileItIsSwitchedOn(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        choose(player);
        helper.assertTrue(EmptySlot.isChosen(player), "a Sorcerer cannot choose the empty slot");
        TestPlayers.forgetReceived(player);
        SorceryPlayers.get(player).setPath(SorceryPath.HUMAN);

        helper.runAfterDelay(NEXT_TICK, () -> {
            assertLeftAndTold(helper, player, "a Human");
            choose(player);
            assertLeftAndTold(helper, player, "a Human who asks");

            SorceryPlayers.get(player).setPath(SorceryPath.SORCERER);
            boolean before = SorceryConfig.GUARD.hotbarEmptySlot.get();
            try {
                SorceryConfig.GUARD.hotbarEmptySlot.set(false);
                choose(player);
                assertLeftAndTold(helper, player, "a Sorcerer with the switch off");
            } finally {
                SorceryConfig.GUARD.hotbarEmptySlot.set(before);
            }
            helper.succeed();
        });
    }

    private static void assertLeftAndTold(GameTestHelper helper, ServerPlayer player, String who) {
        helper.assertTrue(!EmptySlot.isChosen(player) && player.getMainHandItem().is(Items.IRON_SWORD), who + " has the empty slot");
        helper.assertTrue(TestPlayers.received(player, EmptySlotPayload.class).equals(List.of(new EmptySlotPayload(false, false))),
            "the client of " + who + " was told " + TestPlayers.received(player, EmptySlotPayload.class));
        TestPlayers.forgetReceived(player);
    }

    /**
     * A death drops what has just been put into the hand with everything else, and the new player
     * entity has an ordinary slot in the hand. A change of the dimension keeps the choice: there the
     * client's player is a new one and is told again. The event for it is posted by the test.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void aDeathLosesNoItemAndADimensionKeepsTheChoice(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        choose(player);
        TestPlayers.forgetReceived(player);
        EventHooks.firePlayerChangedDimensionEvent(player, player.level().dimension(), player.level().dimension());
        helper.assertTrue(TestPlayers.received(player, EmptySlotPayload.class).equals(List.of(new EmptySlotPayload(true, false))),
            "after a change of the dimension the client was told " + TestPlayers.received(player, EmptySlotPayload.class));

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 3));
        player.die(player.damageSources().genericKill());
        helper.assertTrue(onTheFloor(player, Items.EMERALD) == 3 && onTheFloor(player, Items.IRON_SWORD) == 1,
            "on the floor lie " + onTheFloor(player, Items.EMERALD) + " emeralds and " + onTheFloor(player, Items.IRON_SWORD) + " swords");
        ServerPlayer reborn = player.server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        helper.assertTrue(!EmptySlot.isChosen(reborn), "the empty slot is still chosen after a death");
        helper.succeed();
    }

    /**
     * Battle mode takes the empty slot, as the client sends it: first the hand, then Epic Fight's packet of
     * the mode. The server then draws a way into the stance for bare hands, though a pickaxe is in the
     * selected slot. That battle mode chose, the server keeps for a client whose player is made anew.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void battleModeFindsTheFistsInTheHand(GameTestHelper helper) {
        ServerPlayer player = sorcererWithASword(helper);
        player.getInventory().setItem(BESIDE, new ItemStack(Items.IRON_PICKAXE));
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        patch.toVanillaMode(false);
        SorceryPlayers.get(player).setFocus(0.0F);

        helper.runAfterDelay(NEXT_TICK, () -> {
            TestPlayers.sendFromClient(player, new EmptySlotPayload(true, true));
            TestPlayers.sendFromClient(player, new CPChangePlayerMode(PlayerPatch.PlayerMode.EPICFIGHT));
            helper.assertTrue(patch.isEpicFightMode() && EmptySlot.isChosenForBattle(player), "he is not in battle mode with his fists");
            helper.assertTrue(FocusCharge.isInStanceWindup(player), "he takes no stance, so this test shows nothing");
            // Without a style there is no clip, and the stance lasts just as long as the config says: here one tick.
            helper.assertTrue(player.getData(SorceryAttachments.STANCE_WINDUP).lasts(1) > 1, "the server saw the pickaxe and drew no way into the stance");

            TestPlayers.forgetReceived(player);
            EventHooks.firePlayerChangedDimensionEvent(player, player.level().dimension(), player.level().dimension());
            helper.assertTrue(TestPlayers.received(player, EmptySlotPayload.class).equals(List.of(new EmptySlotPayload(true, true))),
                "after a change of the dimension the client was told " + TestPlayers.received(player, EmptySlotPayload.class));

            TestPlayers.sendFromClient(player, new CPChangePlayerMode(PlayerPatch.PlayerMode.VANILLA));
            TestPlayers.sendFromClient(player, new EmptySlotPayload(false, false));
            helper.assertTrue(player.getMainHandItem().is(Items.IRON_PICKAXE) && !EmptySlot.isChosenForBattle(player),
                "after battle mode the hand holds " + player.getMainHandItem());
            helper.succeed();
        });
    }

    /** From Rhythm on battle mode leaves these in the hand. The mace and the shield are known only by the moves Epic Fight gives them. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void anAxeIsAWeaponAndAPickaxeIsNot(GameTestHelper helper) {
        for (Item weapon : List.of(Items.IRON_SWORD, Items.IRON_AXE, Items.NETHERITE_AXE, Items.MACE, Items.TRIDENT, Items.BOW, Items.CROSSBOW, Items.SHIELD)) {
            helper.assertTrue(HeldWeapon.isWeapon(new ItemStack(weapon)), weapon + " is no weapon");
        }
        for (Item other : List.of(Items.AIR, Items.IRON_PICKAXE, Items.IRON_SHOVEL, Items.IRON_HOE, Items.BREAD, Items.STONE, Items.STICK)) {
            helper.assertTrue(!HeldWeapon.isWeapon(new ItemStack(other)), other + " is a weapon");
        }
        helper.succeed();
    }
}
