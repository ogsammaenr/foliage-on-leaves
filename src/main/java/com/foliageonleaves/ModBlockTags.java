package com.foliageonleaves;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * Custom block tags allowing datapacks and modpacks to extend or fine-tune
 * which blocks count as leaf surfaces and which plants may be placed on them.
 */
public final class ModBlockTags {
	/**
	 * Blocks treated as valid leaf surfaces in addition to {@code #minecraft:leaves}
	 * and any {@link net.minecraft.world.level.block.LeavesBlock} subclass.
	 */
	public static final TagKey<Block> LEAF_SURFACES = create("leaf_surfaces");

	/**
	 * Leaf blocks explicitly excluded from supporting plants via this mod.
	 */
	public static final TagKey<Block> EXCLUDED_LEAF_SURFACES = create("excluded_leaf_surfaces");

	/**
	 * Extra blocks explicitly allowed to be placed on top of leaf surfaces,
	 * even if they do not extend {@link net.minecraft.world.level.block.VegetationBlock}.
	 */
	public static final TagKey<Block> PLACEABLE_ON_LEAVES = create("placeable_on_leaves");

	/**
	 * Blocks explicitly prevented from being placed on leaf surfaces via this mod.
	 * Takes precedence over all automatic rules and {@link #PLACEABLE_ON_LEAVES}.
	 */
	public static final TagKey<Block> CANNOT_PLACE_ON_LEAVES = create("cannot_place_on_leaves");

	/**
	 * Blocks that may be placed on leaf surfaces for decoration but must not grow
	 * (via random ticks, bonemeal, or tree growth) while resting on leaves.
	 * All {@code SaplingBlock}, {@code AzaleaBlock}, and {@code #minecraft:saplings}
	 * blocks are automatically treated this way even without being listed here.
	 */
	public static final TagKey<Block> NO_GROWTH_ON_LEAVES = create("no_growth_on_leaves");

	/**
	 * Extra ceiling-mounted / hanging decoration blocks explicitly allowed to hang
	 * underneath vanilla and modded leaf blocks.
	 */
	public static final TagKey<Block> HANGABLE_UNDER_LEAVES = create("hangable_under_leaves");

	/**
	 * Blocks explicitly prevented from hanging underneath leaf blocks via this mod.
	 */
	public static final TagKey<Block> CANNOT_HANG_UNDER_LEAVES = create("cannot_hang_under_leaves");

	private ModBlockTags() {
	}

	private static TagKey<Block> create(final String path) {
		return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(FoliageOnLeavesMod.MOD_ID, path));
	}
}
