/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package vazkii.botania.test.block;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.common.block.block_entity.BotaniaBlockEntities;
import vazkii.botania.common.block.block_entity.RunicAltarBlockEntity;
import vazkii.botania.common.item.BotaniaItems;
import vazkii.botania.test.BotaniaGameTest;
import vazkii.botania.test.TestingUtil;

/**
 * Crafts a Rune of Water the way a player does: drop the ingredients on the altar, let it fill with mana,
 * drop livingrock on it and use the Wand of the Forest.
 */
public class RunicAltarRecipeTest {

	private static final String TEMPLATE = "botania:block/runic_altar_recipe";

	private static final BlockPos ALTAR = new BlockPos(1, 2, 1);
	// Rune of Water: mana dust, a manasteel ingot, bone meal, sugar cane and a fishing rod, for 5200 mana
	private static final int RUNE_OF_WATER_MANA = 5200;

	private void spawnItem(GameTestHelper helper, Item item) {
		BlockPos pos = ALTAR.above();
		helper.spawnItem(item, pos.getX() + 0.5F, pos.getY() + 0.5F, pos.getZ() + 0.5F);
	}

	@BotaniaGameTest(template = TEMPLATE, timeoutTicks = 200)
	public void testCraftRune(GameTestHelper helper) {
		RunicAltarBlockEntity altar = TestingUtil.assertBlockEntity(helper, ALTAR, BotaniaBlockEntities.RUNIC_ALTAR);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BotaniaItems.WAND_OF_THE_FOREST));
		player.setPos(Vec3.atCenterOf(helper.absolutePos(ALTAR.above())));

		helper.startSequence().thenExecute(() -> {
			spawnItem(helper, BotaniaItems.MANA_POWDER);
			spawnItem(helper, BotaniaItems.MANASTEEL_INGOT);
			spawnItem(helper, Items.BONE_MEAL);
			spawnItem(helper, Items.SUGAR_CANE);
			spawnItem(helper, Items.FISHING_ROD);
		}).thenExecuteAfter(20, () -> {
			// the altar has taken the five items and found the recipe
			helper.assertItemEntityNotPresent(Items.FISHING_ROD, ALTAR.above(), 1.5);
			TestingUtil.assertEqualsAt(helper, ALTAR, altar.getTargetMana(), RUNE_OF_WATER_MANA,
					() -> "The runic altar did not find the Rune of Water recipe (wants " + altar.getTargetMana() + " mana)");

			// a spreader would fill it; fill it directly
			altar.receiveMana(RUNE_OF_WATER_MANA);
			TestingUtil.assertAt(helper, ALTAR, altar.isFull(), () -> "The runic altar did not fill with mana");

			spawnItem(helper, BotaniaBlocks.LIVINGROCK.asItem());
		}).thenExecuteAfter(10, () -> {
			// the livingrock stays on the altar as the reagent
			helper.assertItemEntityPresent(BotaniaBlocks.LIVINGROCK.asItem(), ALTAR.above(), 1.5);
			TestingUtil.useItemOn(helper, player, InteractionHand.MAIN_HAND, ALTAR);
		}).thenExecuteAfter(10, () -> {
			helper.assertItemEntityPresent(BotaniaItems.RUNE_OF_WATER, ALTAR.above(), 1.5);
			// every ingredient is consumed, the fishing rod included; the livingrock reagent too
			helper.assertItemEntityNotPresent(Items.FISHING_ROD, ALTAR.above(), 1.5);
			helper.assertItemEntityNotPresent(BotaniaBlocks.LIVINGROCK.asItem(), ALTAR.above(), 1.5);
			TestingUtil.assertAt(helper, ALTAR, altar.isEmpty(), () -> "The runic altar still holds the ingredients");
			TestingUtil.assertEqualsAt(helper, ALTAR, altar.getTargetMana(), 0,
					() -> "The runic altar still wants mana after crafting");
			helper.killAllEntities();
		}).thenSucceed();
	}

}
