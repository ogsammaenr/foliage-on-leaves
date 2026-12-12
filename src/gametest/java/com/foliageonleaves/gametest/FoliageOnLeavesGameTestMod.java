package com.foliageonleaves.gametest;

import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Registers simulated third-party modded leaves and modded plants strictly inside the
 * gametest source set so automated GameTests verify modded-block compatibility end-to-end.
 */
public final class FoliageOnLeavesGameTestMod implements ModInitializer {
	public static final String TEST_MOD_ID = "foliageonleaves-gametest";

	/** Modded LeavesBlock subclass that was NOT added to #minecraft:leaves. */
	public static Block UNTAGGED_MODDED_LEAVES;

	/** Modded custom leaf block that does NOT extend LeavesBlock, only tagged in #minecraft:leaves. */
	public static Block TAG_ONLY_MODDED_LEAVES;

	/** Modded LeavesBlock explicitly excluded via #foliageonleaves:excluded_leaf_surfaces. */
	public static Block EXCLUDED_MODDED_LEAVES;

	/** Modded VegetationBlock that overrides mayPlaceOn to ONLY accept GRASS_BLOCK without calling super. */
	public static Block STUBBORN_MODDED_GRASS;

	/** Modded DoublePlantBlock that overrides mayPlaceOn to ONLY accept GRASS_BLOCK without calling super. */
	public static Block MODDED_TALL_FLOWER;

	/** Modded flower block that does NOT extend VegetationBlock, only tagged in #minecraft:flowers. */
	public static Block NON_VEGETATION_MODDED_FLOWER;

	/** Modded VegetationBlock explicitly excluded via #foliageonleaves:cannot_place_on_leaves. */
	public static Block BLACKLISTED_MODDED_PLANT;

	/** Modded sapling that does NOT extend SaplingBlock, only tagged in #minecraft:saplings. */
	public static Block CUSTOM_MODDED_SAPLING;

	@Override
	public void onInitialize() {
		UNTAGGED_MODDED_LEAVES = register(
				"untagged_modded_leaves",
				p -> new LeavesBlock(AmbientLeavesBlockSoundPlayer.noAmbientSound(), p),
				BlockBehaviour.Properties.of().noOcclusion()
		);
		TAG_ONLY_MODDED_LEAVES = register(
				"tag_only_modded_leaves",
				Block::new,
				BlockBehaviour.Properties.of().noOcclusion()
		);
		EXCLUDED_MODDED_LEAVES = register(
				"excluded_modded_leaves",
				p -> new LeavesBlock(AmbientLeavesBlockSoundPlayer.noAmbientSound(), p),
				BlockBehaviour.Properties.of().noOcclusion()
		);
		STUBBORN_MODDED_GRASS = register(
				"stubborn_modded_grass",
				StubbornModdedGrassBlock::new,
				BlockBehaviour.Properties.of().noCollision().instabreak().replaceable()
		);
		MODDED_TALL_FLOWER = register(
				"modded_tall_flower",
				ModdedTallFlowerBlock::new,
				BlockBehaviour.Properties.of().noCollision().instabreak()
		);
		NON_VEGETATION_MODDED_FLOWER = register(
				"non_vegetation_modded_flower",
				NonVegetationModdedFlowerBlock::new,
				BlockBehaviour.Properties.of().noCollision().instabreak()
		);
		BLACKLISTED_MODDED_PLANT = register(
				"blacklisted_modded_plant",
				StubbornModdedGrassBlock::new,
				BlockBehaviour.Properties.of().noCollision().instabreak()
		);
		CUSTOM_MODDED_SAPLING = register(
				"custom_modded_sapling",
				CustomModdedSaplingBlock::new,
				BlockBehaviour.Properties.of().noCollision().instabreak().randomTicks()
		);
	}

	private static Block register(
			final String path,
			final Function<BlockBehaviour.Properties, Block> factory,
			final BlockBehaviour.Properties properties
	) {
		final ResourceKey<Block> key = ResourceKey.create(
				Registries.BLOCK,
				Identifier.fromNamespaceAndPath(TEST_MOD_ID, path)
		);
		final Block block = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	public static final class StubbornModdedGrassBlock extends VegetationBlock {
		public StubbornModdedGrassBlock(final BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
			return state.is(Blocks.GRASS_BLOCK);
		}
	}

	public static final class ModdedTallFlowerBlock extends DoublePlantBlock {
		public ModdedTallFlowerBlock(final BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
			return state.is(Blocks.GRASS_BLOCK);
		}
	}

	public static final class NonVegetationModdedFlowerBlock extends Block {
		public NonVegetationModdedFlowerBlock(final BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
			return level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK);
		}

		@Override
		protected BlockState updateShape(
				final BlockState state,
				final LevelReader level,
				final ScheduledTickAccess ticks,
				final BlockPos pos,
				final Direction directionToNeighbour,
				final BlockPos neighbourPos,
				final BlockState neighbourState,
				final RandomSource random
		) {
			return !state.canSurvive(level, pos)
					? Blocks.AIR.defaultBlockState()
					: super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
		}
	}

	public static final class CustomModdedSaplingBlock extends VegetationBlock implements BonemealableBlock {
		public CustomModdedSaplingBlock(final BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
			level.setBlockAndUpdate(pos, Blocks.OAK_LOG.defaultBlockState());
		}

		@Override
		public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final BonemealSource source) {
			return true;
		}

		@Override
		public boolean isBonemealSuccess(final Level level, final RandomSource random, final BlockPos pos, final BlockState state, final BonemealSource source) {
			return true;
		}

		@Override
		public void performBonemeal(final ServerLevel level, final RandomSource random, final BlockPos pos, final BlockState state, final BonemealSource source) {
			level.setBlockAndUpdate(pos, Blocks.OAK_LOG.defaultBlockState());
		}
	}
}
