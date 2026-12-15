package com.foliageonleaves;

import com.foliageonleaves.config.FoliageConfig;
import com.foliageonleaves.mixin.GrowingPlantBlockAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.AzaleaBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.CaveVinesPlantBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.HangingMossBlock;
import net.minecraft.world.level.block.HangingRootsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LilyPadBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.NetherFungusBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.SporeBlossomBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.WeepingVinesBlock;
import net.minecraft.world.level.block.WeepingVinesPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Central decision logic for:
 * <ul>
 *     <li>Placing vanilla &amp; modded plants/flowers on top of vanilla &amp; modded leaves</li>
 *     <li>Hanging vanilla &amp; modded ceiling plants underneath vanilla &amp; modded leaves</li>
 *     <li>Preventing saplings, azaleas, mushrooms, and nether fungi from growing on leaves</li>
 *     <li>Marking supporting leaf blocks persistent when decorated by players</li>
 * </ul>
 */
public final class LeafPlacementHelper {
	private static final ThreadLocal<int[]> LEAF_PLACEMENT_SUPPRESSION_DEPTH =
			ThreadLocal.withInitial(() -> new int[1]);

	private LeafPlacementHelper() {
	}

	/**
	 * Temporarily suppresses this mod's leaf-placement and survival overrides on the current
	 * thread (e.g. during worldgen feature placement, survival predicates, or natural mushroom
	 * spreading) so Minecraft's original vanilla rules run untouched.
	 * Always pair with {@link #popLeafPlacementSuppression()} in a {@code finally} block.
	 */
	public static void pushLeafPlacementSuppression() {
		LEAF_PLACEMENT_SUPPRESSION_DEPTH.get()[0]++;
	}

	/**
	 * Ends one level of leaf-placement suppression started by {@link #pushLeafPlacementSuppression()}.
	 */
	public static void popLeafPlacementSuppression() {
		final int[] depth = LEAF_PLACEMENT_SUPPRESSION_DEPTH.get();
		if (depth[0] > 0) {
			depth[0]--;
		}
	}

	/**
	 * Returns {@code true} when leaf-placement overrides must step aside so vanilla Minecraft
	 * behavior runs untouched (during chunk generation via {@link WorldGenRegion}, feature
	 * placement, worldgen survival predicates, or natural block spreading).
	 */
	public static boolean isLeafPlacementSuppressed(final BlockGetter level) {
		return level instanceof WorldGenRegion || LEAF_PLACEMENT_SUPPRESSION_DEPTH.get()[0] > 0;
	}

	/**
	 * Returns {@code true} if {@code state} is a vanilla or modded leaf surface.
	 * Ordered for fastest O(1) server evaluation: rejects air first, checks exclusions,
	 * then prefers a direct JVM {@code instanceof LeavesBlock} check before tag lookups.
	 */
	public static boolean isLeafSurface(final BlockState state) {
		if (state == null || state.isAir()) {
			return false;
		}
		final Block block = state.getBlock();
		final FoliageConfig config = FoliageConfig.get();
		if (config.isExcludedLeaf(block) || state.is(ModBlockTags.EXCLUDED_LEAF_SURFACES)) {
			return false;
		}
		return block instanceof LeavesBlock
				|| state.is(BlockTags.LEAVES)
				|| config.isCustomLeaf(block)
				|| state.is(ModBlockTags.LEAF_SURFACES);
	}

	/**
	 * Returns {@code true} if {@code state} represents a ground-planted plant, grass,
	 * fern, bush, sapling, mushroom, fungus, or flower eligible to sit on top of leaves.
	 */
	public static boolean isEligiblePlant(final BlockState state) {
		final FoliageConfig config = FoliageConfig.get();
		if (!config.enabled || state == null || state.isAir()) {
			return false;
		}
		final Block block = state.getBlock();
		// 1. Explicit blacklist always wins (tag or config).
		if (state.is(ModBlockTags.CANNOT_PLACE_ON_LEAVES) || config.isCustomBlockedPlant(block)) {
			return false;
		}
		// 2. Structural state guards:
		//    - Upper half of any double-tall plant must only survive on its own lower half.
		//    - Hanging plants attach to the block above, never on top of a leaf below.
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
			return false;
		}
		if (state.hasProperty(BlockStateProperties.HANGING)
				&& state.getValue(BlockStateProperties.HANGING)) {
			return false;
		}
		// 3. Explicit whitelist (tag or config).
		if (state.is(ModBlockTags.PLACEABLE_ON_LEAVES) || config.isCustomAllowedPlant(block)) {
			return true;
		}
		// 4. Never treat leaves, ceiling-only spore blossoms, or End chorus flowers as top-of-leaf ground plants.
		if (block instanceof LeavesBlock
				|| block instanceof SporeBlossomBlock
				|| block instanceof ChorusFlowerBlock) {
			return false;
		}
		// 5. Configurable category toggles (checked before #minecraft:flowers so Flowering Azalea / Propagule respect it).
		if (isSaplingOrAzalea(state, block)) {
			return config.allowSaplingsOnLeaves;
		}
		if (isMushroomOrFungus(block)) {
			return config.allowMushroomsAndFungiOnLeaves;
		}
		// 6. Modded or vanilla flowers tagged in #minecraft:small_flowers or #minecraft:flowers.
		if (state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.FLOWERS)) {
			return true;
		}
		// 7. All VegetationBlock subclasses (vanilla & modded).
		if (block instanceof VegetationBlock) {
			if (block instanceof AttachedStemBlock || isAquaticPlant(block)) {
				return false;
			}
			if (isFarmCrop(block)) {
				return config.allowCropsOnLeaves;
			}
			return true;
		}
		return false;
	}

	/**
	 * Returns {@code true} if {@code state} is a ceiling-mounted / downward-hanging plant
	 * eligible to hang underneath a leaf block.
	 */
	public static boolean isEligibleUnderLeafPlant(final BlockState state) {
		final FoliageConfig config = FoliageConfig.get();
		if (!config.allowUnderLeafDecoration || state == null || state.isAir()) {
			return false;
		}
		final Block block = state.getBlock();
		if (state.is(ModBlockTags.CANNOT_HANG_UNDER_LEAVES)) {
			return false;
		}
		if (state.is(ModBlockTags.HANGABLE_UNDER_LEAVES) || config.isCustomHangablePlant(block)) {
			return true;
		}
		if (block instanceof SporeBlossomBlock
				|| block instanceof HangingRootsBlock
				|| block instanceof HangingMossBlock
				|| block instanceof CaveVinesBlock
				|| block instanceof CaveVinesPlantBlock
				|| block instanceof WeepingVinesBlock
				|| block instanceof WeepingVinesPlantBlock) {
			return true;
		}
		if (block instanceof GrowingPlantBlock growing
				&& ((GrowingPlantBlockAccessor) growing).foliageonleaves$getGrowthDirection() == Direction.DOWN) {
			return true;
		}
		if (block instanceof MangrovePropaguleBlock
				&& state.hasProperty(BlockStateProperties.HANGING)
				&& state.getValue(BlockStateProperties.HANGING)) {
			return true;
		}
		return false;
	}

	public static boolean canPlaceBlockOnLeaf(final Block block, final BlockState floorState) {
		return canPlaceBlockOnLeaf(block, floorState, null);
	}

	public static boolean canPlaceBlockOnLeaf(final Block block, final BlockState floorState, final BlockGetter level) {
		if (isLeafPlacementSuppressed(level)) {
			return false;
		}
		return block != null
				&& isLeafSurface(floorState)
				&& isEligiblePlant(block.defaultBlockState());
	}

	public static boolean isOnLeafSurface(final BlockGetter level, final BlockPos pos) {
		final BlockPos belowPos = pos.below();
		if (level instanceof LevelReader reader && !reader.isInsideBuildHeight(belowPos)) {
			return false;
		}
		return isLeafSurface(level.getBlockState(belowPos));
	}

	public static boolean isUnderLeafSurface(final BlockGetter level, final BlockPos pos) {
		final BlockPos abovePos = pos.above();
		if (level instanceof LevelReader reader && !reader.isInsideBuildHeight(abovePos)) {
			return false;
		}
		return isLeafSurface(level.getBlockState(abovePos));
	}

	/**
	 * Returns {@code true} if {@code state} may survive on top of a leaf block at {@code pos}.
	 */
	public static boolean canSurviveOnLeaves(final BlockState state, final LevelReader level, final BlockPos pos) {
		if (isLeafPlacementSuppressed(level)) {
			return false;
		}
		return isEligiblePlant(state) && isOnLeafSurface(level, pos);
	}

	/**
	 * Returns {@code true} if {@code state} may hang underneath a leaf block at {@code pos}.
	 */
	public static boolean canHangUnderLeaves(final BlockState state, final LevelReader level, final BlockPos pos) {
		if (isLeafPlacementSuppressed(level) || !isEligibleUnderLeafPlant(state)) {
			return false;
		}
		if (state.getBlock() instanceof SporeBlossomBlock && level.isWaterAt(pos)) {
			return false;
		}
		return isUnderLeafSurface(level, pos);
	}

	/**
	 * Overload for {@link HangingMossBlock#canStayAtPosition} which takes a {@link BlockGetter}.
	 */
	public static boolean canHangingMossStayUnderLeaves(final BlockState state, final BlockGetter level, final BlockPos pos) {
		if (isLeafPlacementSuppressed(level)) {
			return false;
		}
		return isEligibleUnderLeafPlant(state) && isUnderLeafSurface(level, pos);
	}

	/**
	 * Returns {@code true} when {@code state} should not grow/spread (via random ticks, bonemeal,
	 * tree grower, or huge mushroom/fungus features) while resting on top of a leaf block.
	 *
	 * <p>Hot-path optimized for server random ticks: immediately rejects {@link LeavesBlock}
	 * and avoids scanning {@code HANGING} properties or reading chunk neighbors unless the block
	 * actually matches a growth-restricted category.
	 */
	public static boolean isGrowthRestrictedOnLeaves(final BlockState state) {
		if (state == null || state.isAir()) {
			return false;
		}
		final Block block = state.getBlock();
		// Fast O(1) reject for leaves (the #1 most frequent random-ticking block in forests).
		if (block instanceof LeavesBlock) {
			return false;
		}
		final FoliageConfig config = FoliageConfig.get();
		final boolean matched =
				(config.preventSaplingGrowthOnLeaves && isSaplingOrAzalea(state, block))
						|| (config.preventMushroomGrowthOnLeaves && isMushroomOrFungus(block))
						|| state.is(ModBlockTags.NO_GROWTH_ON_LEAVES);
		if (!matched) {
			return false;
		}
		// Only inspect HANGING property after matching a restricted block (never on grass/crops/etc.).
		return !(state.hasProperty(BlockStateProperties.HANGING)
				&& state.getValue(BlockStateProperties.HANGING));
	}

	public static boolean shouldPreventGrowthOnLeaves(final BlockState state, final LevelReader level, final BlockPos pos) {
		return isGrowthRestrictedOnLeaves(state) && isOnLeafSurface(level, pos);
	}

	/**
	 * Marks the supporting leaf block (below for ground plants, above for hanging decorations)
	 * as {@code PERSISTENT = true} when a player decorates it, preventing natural leaf decay.
	 *
	 * @return {@code true} if the placed block was placed on top of or hung underneath a leaf block.
	 */
	public static boolean handleLeafPlacementPostAction(final Level level, final BlockPos placedPos, final BlockState placedState) {
		if (level.isClientSide() || placedState == null || placedState.isAir()) {
			return false;
		}
		final FoliageConfig config = FoliageConfig.get();
		boolean placedRelativeToLeaf = false;
		if (isEligiblePlant(placedState) && isOnLeafSurface(level, placedPos)) {
			placedRelativeToLeaf = true;
			if (config.makeLeafPersistentOnPlant) {
				markLeafPersistent(level, placedPos.below());
			}
		}
		if (isEligibleUnderLeafPlant(placedState) && isUnderLeafSurface(level, placedPos)) {
			placedRelativeToLeaf = true;
			if (config.makeLeafPersistentOnUnderPlant) {
				markLeafPersistent(level, placedPos.above());
			}
		}
		return placedRelativeToLeaf;
	}

	private static void markLeafPersistent(final Level level, final BlockPos leafPos) {
		if (!level.isInsideBuildHeight(leafPos)) {
			return;
		}
		final BlockState leafState = level.getBlockState(leafPos);
		if (isLeafSurface(leafState)
				&& leafState.hasProperty(LeavesBlock.PERSISTENT)
				&& !leafState.getValue(LeavesBlock.PERSISTENT)) {
			level.setBlock(leafPos, leafState.setValue(LeavesBlock.PERSISTENT, true), Block.UPDATE_CLIENTS);
		}
	}

	private static boolean isSaplingOrAzalea(final BlockState state, final Block block) {
		return block instanceof SaplingBlock
				|| block instanceof AzaleaBlock
				|| state.is(BlockTags.SAPLINGS);
	}

	private static boolean isMushroomOrFungus(final Block block) {
		return block instanceof MushroomBlock || block instanceof NetherFungusBlock;
	}

	private static boolean isFarmCrop(final Block block) {
		return block instanceof CropBlock
				|| block instanceof StemBlock
				|| block instanceof PitcherCropBlock
				|| block instanceof NetherWartBlock;
	}

	private static boolean isAquaticPlant(final Block block) {
		return block instanceof SeagrassBlock
				|| block instanceof TallSeagrassBlock
				|| block instanceof SeaPickleBlock
				|| block instanceof LilyPadBlock;
	}
}
