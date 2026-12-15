package com.foliageonleaves.gametest;

import com.foliageonleaves.config.FoliageConfig;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.placement.TreePlacements;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.NetherFungusBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * End-to-end Fabric GameTests covering vanilla plants/flowers, modded plants/flowers,
 * vanilla leaves, modded leaves, double-tall plants, bonemeal, cleanup on break,
 * structural guards, and datapack blacklist/exclusion tags.
 */
public final class LeafPlacementGameTests {

	@GameTest
	public void vanillaPlantsAndFlowersSurviveOnVanillaLeaves(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos plantPos = leafPos.above();

		final List<Block> vanillaLeaves = List.of(
				Blocks.OAK_LEAVES,
				Blocks.SPRUCE_LEAVES,
				Blocks.CHERRY_LEAVES,
				Blocks.MANGROVE_LEAVES,
				Blocks.RED_POPLAR_LEAVES
		);

		final List<Block> vanillaPlants = List.of(
				Blocks.SHORT_GRASS,
				Blocks.FERN,
				Blocks.TALL_GRASS,
				Blocks.LARGE_FERN,
				Blocks.DANDELION,
				Blocks.GOLDEN_DANDELION,
				Blocks.POPPY,
				Blocks.BLUE_ORCHID,
				Blocks.WITHER_ROSE,
				Blocks.SUNFLOWER,
				Blocks.ROSE_BUSH,
				Blocks.PINK_PETALS,
				Blocks.WILDFLOWERS,
				Blocks.SHORT_DRY_GRASS,
				Blocks.TALL_DRY_GRASS,
				Blocks.DEAD_BUSH,
				Blocks.BUSH,
				Blocks.FIREFLY_BUSH,
				Blocks.SWEET_BERRY_BUSH,
				Blocks.CACTUS_FLOWER,
				Blocks.LEAF_LITTER,
				Blocks.AZALEA,
				Blocks.FLOWERING_AZALEA,
				Blocks.OAK_SAPLING,
				Blocks.POPLAR_SAPLING,
				Blocks.CRIMSON_ROOTS,
				Blocks.WARPED_ROOTS,
				Blocks.NETHER_SPROUTS,
				Blocks.CRIMSON_FUNGUS,
				Blocks.WARPED_FUNGUS,
				Blocks.RED_MUSHROOM,
				Blocks.BROWN_MUSHROOM
		);

		for (final Block leafBlock : vanillaLeaves) {
			final BlockState persistentLeaf = leafBlock.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
			level.setBlockAndUpdate(leafPos, persistentLeaf);
			level.setBlockAndUpdate(plantPos, Blocks.AIR.defaultBlockState());
			level.setBlockAndUpdate(plantPos.above(), Blocks.AIR.defaultBlockState());

			for (final Block plant : vanillaPlants) {
				final BlockState plantState = plant.defaultBlockState();
				helper.assertTrue(
						plantState.canSurvive(level, plantPos),
						"Expected " + plant + " to survive on top of " + leafBlock
				);
			}
		}
		helper.succeed();
	}

	@GameTest
	public void realBlockItemPlacementAndLeafBreakCleanup(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos relLeaf = new BlockPos(2, 2, 2);
		final BlockPos leafPos = helper.absolutePos(relLeaf);
		final BlockPos plantPos = leafPos.above();
		final BlockPos upperPos = plantPos.above();

		final Player player = helper.makeMockPlayer(GameType.CREATIVE);

		// 1. Place Short Grass via real BlockItem#useOn
		level.setBlockAndUpdate(leafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(plantPos, Blocks.AIR.defaultBlockState());
		final InteractionResult shortGrassResult = placeItemOnTop(player, level, leafPos, new ItemStack(Items.SHORT_GRASS));
		helper.assertTrue(shortGrassResult.consumesAction(), "Expected Short Grass item placement on Oak Leaves to succeed");
		helper.assertTrue(level.getBlockState(plantPos).is(Blocks.SHORT_GRASS), "Expected SHORT_GRASS block above Oak Leaves");

		// Break leaf -> Short Grass must cleanly disappear
		level.setBlockAndUpdate(leafPos, Blocks.AIR.defaultBlockState());
		helper.assertTrue(level.getBlockState(plantPos).isAir(), "Expected SHORT_GRASS to break when leaf below is removed");

		// 2. Place Tall Grass (DoubleHighBlockItem) on Cherry Leaves
		level.setBlockAndUpdate(leafPos, Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(plantPos, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(upperPos, Blocks.AIR.defaultBlockState());
		final InteractionResult tallGrassResult = placeItemOnTop(player, level, leafPos, new ItemStack(Items.TALL_GRASS));
		helper.assertTrue(tallGrassResult.consumesAction(), "Expected Tall Grass item placement on Cherry Leaves to succeed");
		helper.assertTrue(
				level.getBlockState(plantPos).is(Blocks.TALL_GRASS)
						&& level.getBlockState(plantPos).getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER,
				"Expected TALL_GRASS LOWER half above Cherry Leaves"
		);
		helper.assertTrue(
				level.getBlockState(upperPos).is(Blocks.TALL_GRASS)
						&& level.getBlockState(upperPos).getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER,
				"Expected TALL_GRASS UPPER half two blocks above Cherry Leaves"
		);

		// Break leaf -> BOTH halves of Tall Grass must cleanly disappear
		level.setBlockAndUpdate(leafPos, Blocks.AIR.defaultBlockState());
		helper.assertTrue(level.getBlockState(plantPos).isAir(), "Expected TALL_GRASS LOWER half to break when leaf is removed");
		helper.assertTrue(level.getBlockState(upperPos).isAir(), "Expected TALL_GRASS UPPER half to break when leaf is removed");

		helper.succeed();
	}

	@GameTest
	public void bonemealShortGrassAndFernOnLeavesGrowsIntoDoublePlant(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos plantPos = leafPos.above();
		final BlockPos upperPos = plantPos.above();

		level.setBlockAndUpdate(leafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(plantPos, Blocks.FERN.defaultBlockState());
		level.setBlockAndUpdate(upperPos, Blocks.AIR.defaultBlockState());

		final BlockState fernState = level.getBlockState(plantPos);
		final BonemealableBlock bonemealable = (BonemealableBlock) fernState.getBlock();
		helper.assertTrue(
				bonemealable.isValidBonemealTarget(level, plantPos, fernState, BonemealSource.INTERACTION),
				"Expected Fern on Oak Leaves to be a valid bonemeal target"
		);
		bonemealable.performBonemeal(level, level.getRandom(), plantPos, fernState, BonemealSource.INTERACTION);

		helper.assertTrue(
				level.getBlockState(plantPos).is(Blocks.LARGE_FERN)
						&& level.getBlockState(plantPos).getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER,
				"Expected bonemealed Fern on leaves to become LARGE_FERN LOWER"
		);
		helper.assertTrue(
				level.getBlockState(upperPos).is(Blocks.LARGE_FERN)
						&& level.getBlockState(upperPos).getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER,
				"Expected bonemealed Fern on leaves to become LARGE_FERN UPPER"
		);
		helper.succeed();
	}

	@GameTest
	public void upperHalfAndHangingPropaguleGuardsWork(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos abovePos = leafPos.above();

		level.setBlockAndUpdate(leafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(abovePos, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(abovePos.above(), Blocks.AIR.defaultBlockState());

		final BlockState upperTallGrass = Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
		helper.assertFalse(
				upperTallGrass.canSurvive(level, abovePos),
				"Upper half of TALL_GRASS must NOT survive directly on leaves without a lower half"
		);

		final BlockState hangingPropagule = Blocks.MANGROVE_PROPAGULE.defaultBlockState().setValue(MangrovePropaguleBlock.HANGING, true);
		helper.assertFalse(
				hangingPropagule.canSurvive(level, abovePos),
				"Hanging Mangrove Propagule must NOT survive sitting on top of leaves with air above"
		);

		final BlockState groundedPropagule = Blocks.MANGROVE_PROPAGULE.defaultBlockState().setValue(MangrovePropaguleBlock.HANGING, false);
		helper.assertTrue(
				groundedPropagule.canSurvive(level, abovePos),
				"Grounded Mangrove Propagule should survive on top of leaves"
		);

		helper.succeed();
	}

	@GameTest
	public void excludedBlocksAndNonLeafSurfacesPreserveVanillaBehavior(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos floorPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos plantPos = floorPos.above();

		// Excluded blocks must NOT survive on leaves
		level.setBlockAndUpdate(floorPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(plantPos, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(plantPos.above(), Blocks.AIR.defaultBlockState());

		final List<Block> excludedBlocks = List.of(
				Blocks.WHEAT,
				Blocks.CARROTS,
				Blocks.PUMPKIN_STEM,
				Blocks.NETHER_WART,
				Blocks.SEAGRASS,
				Blocks.LILY_PAD,
				Blocks.SPORE_BLOSSOM,
				Blocks.CHORUS_FLOWER
		);
		for (final Block excluded : excludedBlocks) {
			helper.assertFalse(
					excluded.defaultBlockState().canSurvive(level, plantPos),
					"Excluded block " + excluded + " must NOT survive on leaves"
			);
		}

		// Vanilla plants must STILL fail on non-leaf, non-dirt surfaces
		for (final Block solid : List.of(Blocks.STONE, Blocks.OAK_PLANKS, Blocks.GLASS)) {
			level.setBlockAndUpdate(floorPos, solid.defaultBlockState());
			helper.assertFalse(
					Blocks.SHORT_GRASS.defaultBlockState().canSurvive(level, plantPos),
					"SHORT_GRASS must NOT survive on " + solid
			);
			helper.assertFalse(
					Blocks.POPPY.defaultBlockState().canSurvive(level, plantPos),
					"POPPY must NOT survive on " + solid
			);
			helper.assertFalse(
					Blocks.TALL_GRASS.defaultBlockState().canSurvive(level, plantPos),
					"TALL_GRASS must NOT survive on " + solid
			);
		}

		helper.succeed();
	}

	@GameTest
	public void moddedPlantsWorkOnVanillaAndModdedLeaves(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos floorPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos plantPos = floorPos.above();

		final List<Block> leafSurfaces = List.of(
				Blocks.OAK_LEAVES,
				FoliageOnLeavesGameTestMod.UNTAGGED_MODDED_LEAVES,
				FoliageOnLeavesGameTestMod.TAG_ONLY_MODDED_LEAVES
		);

		final List<Block> plants = List.of(
				Blocks.SHORT_GRASS,
				Blocks.POPPY,
				Blocks.TALL_GRASS,
				FoliageOnLeavesGameTestMod.STUBBORN_MODDED_GRASS,
				FoliageOnLeavesGameTestMod.MODDED_TALL_FLOWER,
				FoliageOnLeavesGameTestMod.NON_VEGETATION_MODDED_FLOWER
		);

		for (final Block leaf : leafSurfaces) {
			BlockState leafState = leaf.defaultBlockState();
			if (leafState.hasProperty(LeavesBlock.PERSISTENT)) {
				leafState = leafState.setValue(LeavesBlock.PERSISTENT, true);
			}
			level.setBlockAndUpdate(floorPos, leafState);
			level.setBlockAndUpdate(plantPos, Blocks.AIR.defaultBlockState());

			for (final Block plant : plants) {
				helper.assertTrue(
						plant.defaultBlockState().canSurvive(level, plantPos),
						"Expected " + plant + " to survive on leaf surface " + leaf
				);
			}
		}

		// Verify modded plants still fail on Stone
		level.setBlockAndUpdate(floorPos, Blocks.STONE.defaultBlockState());
		helper.assertFalse(
				FoliageOnLeavesGameTestMod.STUBBORN_MODDED_GRASS.defaultBlockState().canSurvive(level, plantPos),
				"STUBBORN_MODDED_GRASS must NOT survive on Stone"
		);
		helper.assertFalse(
				FoliageOnLeavesGameTestMod.MODDED_TALL_FLOWER.defaultBlockState().canSurvive(level, plantPos),
				"MODDED_TALL_FLOWER must NOT survive on Stone"
		);
		helper.assertFalse(
				FoliageOnLeavesGameTestMod.NON_VEGETATION_MODDED_FLOWER.defaultBlockState().canSurvive(level, plantPos),
				"NON_VEGETATION_MODDED_FLOWER must NOT survive on Stone"
		);

		helper.succeed();
	}

	@GameTest
	public void moddedDoublePlantCleansUpWhenModdedLeafBreaks(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos lowerPos = leafPos.above();
		final BlockPos upperPos = lowerPos.above();

		level.setBlockAndUpdate(
				leafPos,
				FoliageOnLeavesGameTestMod.UNTAGGED_MODDED_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)
		);
		DoublePlantBlock.placeAt(level, FoliageOnLeavesGameTestMod.MODDED_TALL_FLOWER.defaultBlockState(), lowerPos, 3);

		helper.assertTrue(
				level.getBlockState(lowerPos).is(FoliageOnLeavesGameTestMod.MODDED_TALL_FLOWER)
						&& level.getBlockState(lowerPos).getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER,
				"Expected MODDED_TALL_FLOWER LOWER half on untagged modded leaves"
		);
		helper.assertTrue(
				level.getBlockState(upperPos).is(FoliageOnLeavesGameTestMod.MODDED_TALL_FLOWER)
						&& level.getBlockState(upperPos).getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER,
				"Expected MODDED_TALL_FLOWER UPPER half on untagged modded leaves"
		);

		// Break modded leaf -> both halves must break cleanly
		level.setBlockAndUpdate(leafPos, Blocks.AIR.defaultBlockState());
		helper.assertTrue(level.getBlockState(lowerPos).isAir(), "Expected MODDED_TALL_FLOWER LOWER half to break when modded leaf breaks");
		helper.assertTrue(level.getBlockState(upperPos).isAir(), "Expected MODDED_TALL_FLOWER UPPER half to break when modded leaf breaks");

		helper.succeed();
	}

	@GameTest
	public void customBlacklistAndExcludedLeafTagsWork(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos floorPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos plantPos = floorPos.above();

		// Blacklisted plant must NOT survive on Oak Leaves
		level.setBlockAndUpdate(floorPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(plantPos, Blocks.AIR.defaultBlockState());
		helper.assertFalse(
				FoliageOnLeavesGameTestMod.BLACKLISTED_MODDED_PLANT.defaultBlockState().canSurvive(level, plantPos),
				"Plant in #foliageonleaves:cannot_place_on_leaves must NOT survive on leaves"
		);

		// Excluded leaf surface must NOT support Short Grass
		level.setBlockAndUpdate(
				floorPos,
				FoliageOnLeavesGameTestMod.EXCLUDED_MODDED_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)
		);
		helper.assertFalse(
				Blocks.SHORT_GRASS.defaultBlockState().canSurvive(level, plantPos),
				"Leaf in #foliageonleaves:excluded_leaf_surfaces must NOT support plants"
		);

		helper.succeed();
	}

	@GameTest
	public void saplingsCanBePlacedOnLeavesButNeverGrow(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos saplingPos = leafPos.above();

		level.setBlockAndUpdate(leafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(saplingPos, Blocks.OAK_SAPLING.defaultBlockState().setValue(SaplingBlock.STAGE, 1));

		final BlockState saplingState = level.getBlockState(saplingPos);
		helper.assertTrue(saplingState.canSurvive(level, saplingPos), "Oak Sapling should survive on Oak Leaves");

		final SaplingBlock oakSapling = (SaplingBlock) Blocks.OAK_SAPLING;
		helper.assertFalse(
				oakSapling.isValidBonemealTarget(level, saplingPos, saplingState, BonemealSource.INTERACTION),
				"Oak Sapling on leaves must NOT be a valid bonemeal target"
		);

		// Repeated random ticks, advanceTree, BoneMealItem, and direct TreeGrower calls must NOT grow it
		for (int i = 0; i < 20; i++) {
			level.getBlockState(saplingPos).randomTick(level, saplingPos, level.getRandom());
		}
		oakSapling.advanceTree(level, saplingPos, level.getBlockState(saplingPos), level.getRandom());
		final ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 5);
		helper.assertFalse(
				BoneMealItem.growCrop(boneMeal, level, saplingPos),
				"BoneMealItem.growCrop must return false for Oak Sapling on leaves"
		);
		helper.assertTrue(boneMeal.getCount() == 5, "Bone meal must NOT be consumed on leaf sapling");
		helper.assertFalse(
				TreeGrower.OAK.growTree(level, level.getChunkSource().getGenerator(), saplingPos, level.getBlockState(saplingPos), level.getRandom()),
				"TreeGrower.growTree must return false on leaves"
		);
		helper.assertTrue(
				level.getBlockState(saplingPos).is(Blocks.OAK_SAPLING),
				"Oak Sapling on leaves must remain an Oak Sapling and never turn into a tree"
		);

		// Azalea on leaves must also stay decorative and refuse bonemeal
		level.setBlockAndUpdate(saplingPos, Blocks.FLOWERING_AZALEA.defaultBlockState());
		final AzaleaBlock azalea = (AzaleaBlock) Blocks.FLOWERING_AZALEA;
		helper.assertFalse(
				azalea.isValidBonemealTarget(level, saplingPos, level.getBlockState(saplingPos), BonemealSource.INTERACTION),
				"Flowering Azalea on leaves must NOT be a valid bonemeal target"
		);
		helper.assertFalse(
				BoneMealItem.growCrop(boneMeal, level, saplingPos),
				"BoneMealItem.growCrop must return false for Flowering Azalea on leaves"
		);
		helper.assertTrue(level.getBlockState(saplingPos).is(Blocks.FLOWERING_AZALEA), "Flowering Azalea must remain unchanged");

		// Grounded Mangrove Propagule on leaves must NOT accept bonemeal
		level.setBlockAndUpdate(saplingPos, Blocks.MANGROVE_PROPAGULE.defaultBlockState().setValue(MangrovePropaguleBlock.HANGING, false));
		final MangrovePropaguleBlock propagule = (MangrovePropaguleBlock) Blocks.MANGROVE_PROPAGULE;
		helper.assertFalse(
				propagule.isValidBonemealTarget(level, saplingPos, level.getBlockState(saplingPos), BonemealSource.INTERACTION),
				"Grounded Mangrove Propagule on leaves must NOT be a valid bonemeal target"
		);

		// Custom modded sapling (not extending SaplingBlock, only #minecraft:saplings) on modded leaves must NOT grow
		level.setBlockAndUpdate(
				leafPos,
				FoliageOnLeavesGameTestMod.UNTAGGED_MODDED_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)
		);
		level.setBlockAndUpdate(saplingPos, FoliageOnLeavesGameTestMod.CUSTOM_MODDED_SAPLING.defaultBlockState());
		helper.assertTrue(
				level.getBlockState(saplingPos).canSurvive(level, saplingPos),
				"Custom modded sapling should survive on modded leaves"
		);
		level.getBlockState(saplingPos).randomTick(level, saplingPos, level.getRandom());
		helper.assertFalse(
				BoneMealItem.growCrop(boneMeal, level, saplingPos),
				"BoneMealItem.growCrop must return false for custom modded sapling on modded leaves"
		);
		helper.assertTrue(
				level.getBlockState(saplingPos).is(FoliageOnLeavesGameTestMod.CUSTOM_MODDED_SAPLING),
				"Custom modded sapling on modded leaves must NOT grow into a log"
		);
		helper.assertTrue(boneMeal.getCount() == 5, "Bone meal must still be unconsumed");

		helper.succeed();
	}

	@GameTest
	public void saplingsOnDirtAndHangingPropagulesStillGrowNormally(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos dirtPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos saplingPos = dirtPos.above();

		// Oak Sapling on Grass Block must STILL advance stage & accept bonemeal normally
		level.setBlockAndUpdate(dirtPos, Blocks.GRASS_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(saplingPos, Blocks.OAK_SAPLING.defaultBlockState().setValue(SaplingBlock.STAGE, 0));
		final SaplingBlock oakSapling = (SaplingBlock) Blocks.OAK_SAPLING;
		helper.assertTrue(
				oakSapling.isValidBonemealTarget(level, saplingPos, level.getBlockState(saplingPos), BonemealSource.INTERACTION),
				"Oak Sapling on Grass Block must remain a valid bonemeal target"
		);
		oakSapling.advanceTree(level, saplingPos, level.getBlockState(saplingPos), level.getRandom());
		helper.assertTrue(
				level.getBlockState(saplingPos).getValue(SaplingBlock.STAGE) == 1,
				"Oak Sapling on Grass Block must still advance from stage 0 to 1"
		);

		// Custom modded sapling on Grass Block must STILL grow via bonemeal
		level.setBlockAndUpdate(saplingPos, FoliageOnLeavesGameTestMod.CUSTOM_MODDED_SAPLING.defaultBlockState());
		final ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 3);
		helper.assertTrue(
				BoneMealItem.growCrop(boneMeal, level, saplingPos),
				"Custom modded sapling on Grass Block must still accept bonemeal"
		);
		helper.assertTrue(
				level.getBlockState(saplingPos).is(Blocks.OAK_LOG),
				"Custom modded sapling on Grass Block must grow normally"
		);

		// Hanging Mangrove Propagule underneath Mangrove Leaves must STILL grow via bonemeal
		final BlockPos ceilingLeafPos = helper.absolutePos(new BlockPos(4, 4, 2));
		final BlockPos hangingPos = ceilingLeafPos.below();
		level.setBlockAndUpdate(ceilingLeafPos, Blocks.MANGROVE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(
				hangingPos,
				Blocks.MANGROVE_PROPAGULE.defaultBlockState()
						.setValue(MangrovePropaguleBlock.HANGING, true)
						.setValue(MangrovePropaguleBlock.AGE, 0)
		);
		final MangrovePropaguleBlock propagule = (MangrovePropaguleBlock) Blocks.MANGROVE_PROPAGULE;
		helper.assertTrue(
				propagule.isValidBonemealTarget(level, hangingPos, level.getBlockState(hangingPos), BonemealSource.INTERACTION),
				"Hanging Mangrove Propagule under leaves must remain a valid bonemeal target"
		);
		helper.assertTrue(
				BoneMealItem.growCrop(boneMeal, level, hangingPos),
				"Hanging Mangrove Propagule must accept bonemeal"
		);
		helper.assertTrue(
				level.getBlockState(hangingPos).getValue(MangrovePropaguleBlock.AGE) == 1,
				"Hanging Mangrove Propagule AGE must advance from 0 to 1"
		);

		helper.succeed();
	}

	@GameTest
	public void mushroomsAndNetherFungiCannotGrowOrSpreadOnLeaves(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos plantPos = leafPos.above();

		level.setBlockAndUpdate(leafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(plantPos, Blocks.RED_MUSHROOM.defaultBlockState());

		final MushroomBlock redMushroom = (MushroomBlock) Blocks.RED_MUSHROOM;
		helper.assertTrue(level.getBlockState(plantPos).canSurvive(level, plantPos), "Red Mushroom should survive on Oak Leaves");
		helper.assertFalse(
				redMushroom.isValidBonemealTarget(level, plantPos, level.getBlockState(plantPos), BonemealSource.INTERACTION),
				"Red Mushroom on leaves must NOT be a valid bonemeal target"
		);
		helper.assertFalse(
				redMushroom.growMushroom(level, plantPos, level.getBlockState(plantPos), level.getRandom()),
				"Red Mushroom growMushroom must return false on leaves"
		);

		final ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 5);
		helper.assertFalse(
				BoneMealItem.growCrop(boneMeal, level, plantPos),
				"BoneMealItem.growCrop must return false for Red Mushroom on leaves"
		);
		helper.assertTrue(boneMeal.getCount() == 5, "Bone meal must NOT be consumed on leaf mushroom");

		// Repeated random ticks must NOT spread mushrooms across neighboring leaves
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx != 0 || dz != 0) {
					level.setBlockAndUpdate(leafPos.offset(dx, 0, dz), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
					level.setBlockAndUpdate(plantPos.offset(dx, 0, dz), Blocks.AIR.defaultBlockState());
				}
			}
		}
		for (int i = 0; i < 100; i++) {
			level.getBlockState(plantPos).randomTick(level, plantPos, level.getRandom());
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx != 0 || dz != 0) {
					helper.assertTrue(
							level.getBlockState(plantPos.offset(dx, 0, dz)).isAir(),
							"Mushroom on leaves must NOT spread to adjacent leaves via randomTick"
					);
				}
			}
		}

		// Nether Fungus on leaves must survive but never grow
		level.setBlockAndUpdate(plantPos, Blocks.CRIMSON_FUNGUS.defaultBlockState());
		final NetherFungusBlock crimsonFungus = (NetherFungusBlock) Blocks.CRIMSON_FUNGUS;
		helper.assertTrue(level.getBlockState(plantPos).canSurvive(level, plantPos), "Crimson Fungus should survive on leaves");
		helper.assertFalse(
				crimsonFungus.isValidBonemealTarget(level, plantPos, level.getBlockState(plantPos), BonemealSource.INTERACTION),
				"Crimson Fungus on leaves must NOT be a valid bonemeal target"
		);
		crimsonFungus.performBonemeal(level, level.getRandom(), plantPos, level.getBlockState(plantPos), BonemealSource.INTERACTION);
		helper.assertTrue(
				level.getBlockState(plantPos).is(Blocks.CRIMSON_FUNGUS),
				"Crimson Fungus on leaves must remain unchanged after direct performBonemeal"
		);

		// Regression check: Red Mushroom on Podzol & Crimson Fungus on Crimson Nylium still work normally
		level.setBlockAndUpdate(leafPos, Blocks.PODZOL.defaultBlockState());
		level.setBlockAndUpdate(plantPos, Blocks.RED_MUSHROOM.defaultBlockState());
		helper.assertTrue(
				redMushroom.isValidBonemealTarget(level, plantPos, level.getBlockState(plantPos), BonemealSource.INTERACTION),
				"Red Mushroom on Podzol must still be a valid bonemeal target"
		);
		level.setBlockAndUpdate(leafPos, Blocks.CRIMSON_NYLIUM.defaultBlockState());
		level.setBlockAndUpdate(plantPos, Blocks.CRIMSON_FUNGUS.defaultBlockState());
		helper.assertTrue(
				crimsonFungus.isValidBonemealTarget(level, plantPos, level.getBlockState(plantPos), BonemealSource.INTERACTION),
				"Crimson Fungus on Crimson Nylium must still be a valid bonemeal target"
		);

		helper.succeed();
	}

	@GameTest
	public void placingPlantOrUnderDecorationMakesLeafPersistent(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final Player player = helper.makeMockPlayer(GameType.CREATIVE);

		// 1. Placing Short Grass on top of non-persistent Oak Leaves sets PERSISTENT=true
		final BlockPos topLeafPos = helper.absolutePos(new BlockPos(2, 2, 2));
		level.setBlockAndUpdate(topLeafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false));
		level.setBlockAndUpdate(topLeafPos.above(), Blocks.AIR.defaultBlockState());
		helper.assertFalse(level.getBlockState(topLeafPos).getValue(LeavesBlock.PERSISTENT), "Precondition: Oak Leaf starts non-persistent");

		final InteractionResult topPlace = placeItemOnFace(player, level, topLeafPos, Direction.UP, new ItemStack(Items.SHORT_GRASS));
		helper.assertTrue(topPlace.consumesAction(), "Expected Short Grass placement on non-persistent Oak Leaves to succeed");
		helper.assertTrue(level.getBlockState(topLeafPos.above()).is(Blocks.SHORT_GRASS), "Expected SHORT_GRASS above Oak Leaf");
		helper.assertTrue(
				level.getBlockState(topLeafPos).getValue(LeavesBlock.PERSISTENT),
				"Supporting Oak Leaf must become PERSISTENT=true after placing a plant on top"
		);

		// 2. Hanging Spore Blossom underneath non-persistent Cherry Leaves sets PERSISTENT=true
		final BlockPos underLeafPos = helper.absolutePos(new BlockPos(4, 4, 2));
		level.setBlockAndUpdate(underLeafPos, Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false));
		level.setBlockAndUpdate(underLeafPos.below(), Blocks.AIR.defaultBlockState());
		helper.assertFalse(level.getBlockState(underLeafPos).getValue(LeavesBlock.PERSISTENT), "Precondition: Cherry Leaf starts non-persistent");

		final InteractionResult underPlace = placeItemOnFace(player, level, underLeafPos, Direction.DOWN, new ItemStack(Items.SPORE_BLOSSOM));
		helper.assertTrue(underPlace.consumesAction(), "Expected Spore Blossom hanging underneath Cherry Leaves to succeed");
		helper.assertTrue(level.getBlockState(underLeafPos.below()).is(Blocks.SPORE_BLOSSOM), "Expected SPORE_BLOSSOM underneath Cherry Leaf");
		helper.assertTrue(
				level.getBlockState(underLeafPos).getValue(LeavesBlock.PERSISTENT),
				"Supporting Cherry Leaf above must become PERSISTENT=true after hanging decoration underneath"
		);

		helper.succeed();
	}

	@GameTest
	public void underLeafDecorationsWorkAndCleanUpOnLeafBreak(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final Player player = helper.makeMockPlayer(GameType.CREATIVE);
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 4, 2));
		final BlockPos underPos = leafPos.below();

		final List<Block> leafSurfaces = List.of(
				Blocks.OAK_LEAVES,
				Blocks.CHERRY_LEAVES,
				Blocks.RED_POPLAR_LEAVES,
				FoliageOnLeavesGameTestMod.UNTAGGED_MODDED_LEAVES,
				FoliageOnLeavesGameTestMod.TAG_ONLY_MODDED_LEAVES
		);

		final List<BlockState> hangingDecorations = List.of(
				Blocks.SPORE_BLOSSOM.defaultBlockState(),
				Blocks.HANGING_ROOTS.defaultBlockState(),
				Blocks.PALE_HANGING_MOSS.defaultBlockState(),
				Blocks.CAVE_VINES.defaultBlockState(),
				Blocks.WEEPING_VINES.defaultBlockState(),
				Blocks.MANGROVE_PROPAGULE.defaultBlockState().setValue(MangrovePropaguleBlock.HANGING, true)
		);

		for (final Block leaf : leafSurfaces) {
			BlockState leafState = leaf.defaultBlockState();
			if (leafState.hasProperty(LeavesBlock.PERSISTENT)) {
				leafState = leafState.setValue(LeavesBlock.PERSISTENT, true);
			}
			level.setBlockAndUpdate(leafPos, leafState);
			level.setBlockAndUpdate(underPos, Blocks.AIR.defaultBlockState());

			for (final BlockState hanging : hangingDecorations) {
				helper.assertTrue(
						hanging.canSurvive(level, underPos),
						"Expected " + hanging + " to hang underneath " + leaf
				);
			}
		}

		// Real placement + neighbor update survival + cleanup on leaf break for Spore Blossom, Hanging Roots, Pale Hanging Moss, Glow Berries
		for (final ItemStack item : List.of(
				new ItemStack(Items.SPORE_BLOSSOM),
				new ItemStack(Items.HANGING_ROOTS),
				new ItemStack(Items.PALE_HANGING_MOSS),
				new ItemStack(Items.GLOW_BERRIES),
				new ItemStack(Items.WEEPING_VINES)
		)) {
			level.setBlockAndUpdate(leafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			level.setBlockAndUpdate(underPos, Blocks.AIR.defaultBlockState());
			final InteractionResult placed = placeItemOnFace(player, level, leafPos, Direction.DOWN, item.copy());
			helper.assertTrue(placed.consumesAction(), "Expected " + item + " to place underneath Oak Leaves");
			helper.assertFalse(level.getBlockState(underPos).isAir(), "Expected block below Oak Leaves for " + item);

			// Trigger neighbor shape update from above — must stay attached
			final BlockState updated = level.getBlockState(underPos).updateShape(
					level, level, underPos, Direction.UP, leafPos, level.getBlockState(leafPos), level.getRandom()
			);
			helper.assertFalse(updated.isAir(), "Expected " + item + " to stay attached during updateShape under Oak Leaves");

			// Remove leaf above -> hanging decoration must fail survival / break
			level.setBlockAndUpdate(leafPos, Blocks.AIR.defaultBlockState());
			if (!level.getBlockState(underPos).isAir()) {
				// Pale Hanging Moss / GrowingPlantBlock schedule a 1-tick destroy; tick directly to verify cleanup
				level.getBlockState(underPos).tick(level, underPos, level.getRandom());
			}
			helper.assertTrue(level.getBlockState(underPos).isAir(), "Expected " + item + " to break cleanly when leaf above is removed");
		}

		helper.succeed();
	}

	@GameTest
	public void configTogglesAndCustomListsWorkDynamically(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos floorPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos plantPos = floorPos.above();
		final FoliageConfig original = FoliageConfig.get().copy();

		try {
			final FoliageConfig custom = new FoliageConfig();
			custom.allowSaplingsOnLeaves = false;
			custom.allowMushroomsAndFungiOnLeaves = false;
			custom.allowUnderLeafDecoration = false;
			custom.allowCropsOnLeaves = true;
			custom.customLeafBlocks = List.of("minecraft:moss_block");
			custom.customBlockedPlants = List.of("minecraft:poppy");
			FoliageConfig.save(custom);

			// Reload from disk to verify JSON serialization round-trip
			final FoliageConfig reloaded = FoliageConfig.load();
			helper.assertFalse(reloaded.allowSaplingsOnLeaves, "Reloaded config should have allowSaplingsOnLeaves=false");
			helper.assertTrue(reloaded.allowCropsOnLeaves, "Reloaded config should have allowCropsOnLeaves=true");

			level.setBlockAndUpdate(floorPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			level.setBlockAndUpdate(plantPos, Blocks.AIR.defaultBlockState());

			helper.assertFalse(Blocks.OAK_SAPLING.defaultBlockState().canSurvive(level, plantPos), "Saplings must be blocked when allowSaplingsOnLeaves=false");
			helper.assertFalse(Blocks.RED_MUSHROOM.defaultBlockState().canSurvive(level, plantPos), "Mushrooms must be blocked when allowMushroomsAndFungiOnLeaves=false");
			helper.assertFalse(Blocks.POPPY.defaultBlockState().canSurvive(level, plantPos), "Poppy must be blocked when in customBlockedPlants");
			helper.assertTrue(Blocks.WHEAT.defaultBlockState().canSurvive(level, plantPos), "Wheat must be allowed when allowCropsOnLeaves=true");
			helper.assertFalse(Blocks.SPORE_BLOSSOM.defaultBlockState().canSurvive(level, floorPos.below()), "Under-leaf Spore Blossom must be disabled when allowUnderLeafDecoration=false");

			// Custom leaf surface via config ("minecraft:moss_block" + Wheat)
			level.setBlockAndUpdate(floorPos, Blocks.MOSS_BLOCK.defaultBlockState());
			helper.assertTrue(Blocks.WHEAT.defaultBlockState().canSurvive(level, plantPos), "Custom leaf surface from config should support allowed plants");
		} finally {
			FoliageConfig.save(original);
		}

		helper.succeed();
	}

	@GameTest
	public void serverAdminCommandReloadStatusAndSetWork(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final var server = level.getServer();
		final var source = server.createCommandSourceStack();
		final BlockPos floorPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos plantPos = floorPos.above();
		final FoliageConfig original = FoliageConfig.get().copy();

		try {
			level.setBlockAndUpdate(floorPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			level.setBlockAndUpdate(plantPos, Blocks.AIR.defaultBlockState());

			server.getCommands().performPrefixedCommand(source, "foliageonleaves status");
			server.getCommands().performPrefixedCommand(source, "foliageonleaves set allowCropsOnLeaves true");
			helper.assertTrue(FoliageConfig.get().allowCropsOnLeaves, "Command should set allowCropsOnLeaves=true");
			helper.assertTrue(
					Blocks.WHEAT.defaultBlockState().canSurvive(level, plantPos),
					"Wheat should survive on Oak Leaves after /foliageonleaves set allowCropsOnLeaves true"
			);

			server.getCommands().performPrefixedCommand(source, "foliageonleaves set allowCropsOnLeaves false");
			server.getCommands().performPrefixedCommand(source, "foliageonleaves reload");
			helper.assertFalse(FoliageConfig.get().allowCropsOnLeaves, "Reloaded config should keep allowCropsOnLeaves=false");
			helper.assertFalse(
					Blocks.WHEAT.defaultBlockState().canSurvive(level, plantPos),
					"Wheat should be rejected again after setting allowCropsOnLeaves=false"
			);
		} finally {
			FoliageConfig.save(original);
		}

		helper.succeed();
	}

	@GameTest
	public void dedicatedServerPlacementSendsServerSwingForVanillaClients(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final Player player = helper.makeMockPlayer(GameType.CREATIVE);
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 3, 2));
		final FoliageConfig original = FoliageConfig.get().copy();

		try {
			// With vanillaClientFeedback=true on dedicated server, placing on/under leaves returns SUCCESS_SERVER
			final FoliageConfig enabledFeedback = original.copy();
			enabledFeedback.vanillaClientFeedback = true;
			FoliageConfig.save(enabledFeedback);

			level.setBlockAndUpdate(leafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			level.setBlockAndUpdate(leafPos.above(), Blocks.AIR.defaultBlockState());
			final InteractionResult topResult = placeItemOnFace(player, level, leafPos, Direction.UP, new ItemStack(Items.SHORT_GRASS));
			helper.assertTrue(
					topResult instanceof InteractionResult.Success success
							&& success.swingSource() == InteractionResult.SwingSource.SERVER_ONLY,
					"Expected SERVER_ONLY swing result on dedicated server for vanilla client leaf placement"
			);

			level.setBlockAndUpdate(leafPos.below(), Blocks.AIR.defaultBlockState());
			final InteractionResult underResult = placeItemOnFace(player, level, leafPos, Direction.DOWN, new ItemStack(Items.SPORE_BLOSSOM));
			helper.assertTrue(
					underResult instanceof InteractionResult.Success success
							&& success.swingSource() == InteractionResult.SwingSource.SERVER_ONLY,
					"Expected SERVER_ONLY swing result on dedicated server for vanilla client under-leaf placement"
			);

			// With vanillaClientFeedback=false, standard predicted result is preserved
			final FoliageConfig disabledFeedback = original.copy();
			disabledFeedback.vanillaClientFeedback = false;
			FoliageConfig.save(disabledFeedback);

			level.setBlockAndUpdate(leafPos.above(), Blocks.AIR.defaultBlockState());
			final InteractionResult quietResult = placeItemOnFace(player, level, leafPos, Direction.UP, new ItemStack(Items.POPPY));
			helper.assertTrue(
					quietResult instanceof InteractionResult.Success success
							&& success.swingSource() == InteractionResult.SwingSource.PREDICTED,
					"Expected PREDICTED swing result when vanillaClientFeedback=false"
			);
		} finally {
			FoliageConfig.save(original);
		}

		helper.succeed();
	}

	@GameTest
	public void worldgenPredicatesAndTreePlacedFeaturesRejectLeaves(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos aboveLeaf = leafPos.above();
		final BlockPos underLeaf = leafPos.below();
		final BlockPos grassPos = helper.absolutePos(new BlockPos(4, 2, 2));
		final BlockPos aboveGrass = grassPos.above();

		level.setBlockAndUpdate(leafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(aboveLeaf, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(underLeaf, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(grassPos, Blocks.GRASS_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(aboveGrass, Blocks.AIR.defaultBlockState());

		// Worldgen survival predicates must treat leaves identically to vanilla (false)
		helper.assertFalse(
				BlockPredicate.wouldSurvive(Blocks.OAK_SAPLING).test(level, aboveLeaf),
				"WouldSurvivePredicate must reject oak sapling on top of oak leaves"
		);
		helper.assertFalse(
				BlockPredicate.wouldSurvive(Blocks.SPRUCE_SAPLING).test(level, aboveLeaf),
				"WouldSurvivePredicate must reject spruce sapling on top of oak leaves"
		);
		helper.assertFalse(
				BlockPredicate.wouldSurvive(Blocks.POPPY).test(level, aboveLeaf),
				"WouldSurvivePredicate must reject poppy on top of oak leaves"
		);
		helper.assertFalse(
				BlockPredicate.wouldSurvive(Blocks.SHORT_GRASS).test(level, aboveLeaf),
				"WouldSurvivePredicate must reject short grass on top of oak leaves"
		);
		helper.assertFalse(
				BlockPredicate.wouldSurvive(Blocks.SPORE_BLOSSOM).test(level, underLeaf),
				"WouldSurvivePredicate must reject spore blossom underneath oak leaves"
		);
		// While still accepting vanilla ground blocks
		helper.assertTrue(
				BlockPredicate.wouldSurvive(Blocks.OAK_SAPLING).test(level, aboveGrass),
				"WouldSurvivePredicate must still accept oak sapling on grass block"
		);

		// Vanilla OAK_CHECKED tree PlacedFeature must refuse to generate a tree on top of leaves
		final PlacedFeature oakChecked = level.registryAccess()
				.lookupOrThrow(Registries.PLACED_FEATURE)
				.getOrThrow(TreePlacements.OAK_CHECKED)
				.value();
		final boolean placedTree = oakChecked.place(
				level,
				level.getChunkSource().getGenerator(),
				level.getRandom(),
				aboveLeaf
		);
		helper.assertFalse(placedTree, "OAK_CHECKED PlacedFeature must not generate a tree on top of oak leaves");
		helper.assertTrue(
				level.getBlockState(aboveLeaf).isAir(),
				"Space above oak leaves must remain air after OAK_CHECKED attempt"
		);
		helper.assertTrue(
				level.getBlockState(leafPos).is(Blocks.OAK_LEAVES),
				"Supporting oak leaf block must remain untouched after rejected tree placement"
		);

		// Normal gameplay survival on leaves must still be active after worldgen checks finish
		helper.assertTrue(
				Blocks.OAK_SAPLING.defaultBlockState().canSurvive(level, aboveLeaf),
				"Normal gameplay oak sapling survival on oak leaves must still work after worldgen checks"
		);
		helper.assertTrue(
				Blocks.SPORE_BLOSSOM.defaultBlockState().canSurvive(level, underLeaf),
				"Normal gameplay spore blossom survival under oak leaves must still work after worldgen checks"
		);

		helper.succeed();
	}

	@GameTest
	public void simpleBlockFeatureDoesNotPlacePlantsOnLeaves(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos leafPos = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos aboveLeaf = leafPos.above();
		final BlockPos grassPos = helper.absolutePos(new BlockPos(4, 2, 2));
		final BlockPos aboveGrass = grassPos.above();

		level.setBlockAndUpdate(leafPos, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		level.setBlockAndUpdate(aboveLeaf, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(grassPos, Blocks.GRASS_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(aboveGrass, Blocks.AIR.defaultBlockState());

		final SimpleBlockFeature poppyFeature = new SimpleBlockFeature(BlockStateProvider.of(Blocks.POPPY));
		final SimpleBlockFeature grassFeature = new SimpleBlockFeature(BlockStateProvider.of(Blocks.SHORT_GRASS));

		helper.assertFalse(
				poppyFeature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), aboveLeaf),
				"SimpleBlockFeature must not place poppy on top of oak leaves"
		);
		helper.assertFalse(
				grassFeature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), aboveLeaf),
				"SimpleBlockFeature must not place short grass on top of oak leaves"
		);
		helper.assertTrue(
				level.getBlockState(aboveLeaf).isAir(),
				"Oak leaf top must remain air after SimpleBlockFeature attempts"
		);

		// Same feature still places normally on vanilla grass block
		helper.assertTrue(
				poppyFeature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), aboveGrass),
				"SimpleBlockFeature must still place poppy on vanilla grass block"
		);
		helper.assertTrue(
				level.getBlockState(aboveGrass).is(Blocks.POPPY),
				"Expected poppy to be placed on grass block by SimpleBlockFeature"
		);

		// Player BlockItem placement on leaves still works immediately afterward
		final Player player = helper.makeMockPlayer(GameType.CREATIVE);
		final InteractionResult result = placeItemOnTop(player, level, leafPos, new ItemStack(Items.POPPY));
		helper.assertTrue(result.consumesAction(), "Player should still be able to place poppy on oak leaves");
		helper.assertTrue(level.getBlockState(aboveLeaf).is(Blocks.POPPY), "Expected player-placed poppy on oak leaves");

		helper.succeed();
	}

	@GameTest
	public void naturalMushroomSpreadDoesNotColonizeAdjacentLeaves(final GameTestHelper helper) {
		final ServerLevel level = helper.getLevel();
		final BlockPos centerSoil = helper.absolutePos(new BlockPos(2, 2, 2));
		final BlockPos mushroomPos = centerSoil.above();

		// Surround a podzol block with oak leaves and place an opaque ceiling to keep darkness valid for mushrooms
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				final BlockPos floorPos = centerSoil.offset(dx, 0, dz);
				final BlockState floorState = (dx == 0 && dz == 0)
						? Blocks.PODZOL.defaultBlockState()
						: Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
				level.setBlockAndUpdate(floorPos, floorState);
				level.setBlockAndUpdate(floorPos.above(), Blocks.AIR.defaultBlockState());
				level.setBlockAndUpdate(floorPos.above(3), Blocks.STONE.defaultBlockState());
			}
		}

		final BlockState mushroomState = Blocks.RED_MUSHROOM.defaultBlockState();
		level.setBlockAndUpdate(mushroomPos, mushroomState);

		// Trigger many random ticks on the ground mushroom
		for (int i = 0; i < 400; i++) {
			mushroomState.randomTick(level, mushroomPos, level.getRandom());
		}

		// None of the surrounding oak leaves should have had a mushroom spread onto them
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				final BlockPos checkPos = mushroomPos.offset(dx, 0, dz);
				helper.assertTrue(
						level.getBlockState(checkPos).isAir(),
						"Ground mushroom must not naturally spread onto adjacent oak leaves at " + checkPos
				);
			}
		}

		// Normal player mushroom survival on leaves remains enabled
		helper.assertTrue(
				mushroomState.canSurvive(level, mushroomPos.east()),
				"Player-placed red mushroom should still survive on adjacent oak leaf"
		);

		helper.succeed();
	}

	private static InteractionResult placeItemOnTop(
			final Player player,
			final ServerLevel level,
			final BlockPos supportPos,
			final ItemStack stack
	) {
		return placeItemOnFace(player, level, supportPos, Direction.UP, stack);
	}

	private static InteractionResult placeItemOnFace(
			final Player player,
			final ServerLevel level,
			final BlockPos supportPos,
			final Direction face,
			final ItemStack stack
	) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		final double hitY = face == Direction.DOWN ? supportPos.getY() : supportPos.getY() + 1.0;
		final Vec3 hitLocation = new Vec3(supportPos.getX() + 0.5, hitY, supportPos.getZ() + 0.5);
		final BlockHitResult hit = new BlockHitResult(hitLocation, face, supportPos, false);
		final UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
		return stack.useOn(context);
	}
}
