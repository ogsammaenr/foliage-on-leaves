package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.FeaturePlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Suppresses leaf-placement overrides while {@link FeaturePlacer} executes any
 * {@link PlacedFeature} (including chunk decoration, {@code /place feature}, and bonemeal
 * features on {@code ServerLevel}) so trees, grass, flowers, and other features follow
 * untouched vanilla placement rules.
 */
@Mixin(FeaturePlacer.class)
public abstract class FeaturePlacerMixin {
	@WrapMethod(method = "place(Lnet/minecraft/world/level/levelgen/placement/PlacedFeature;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;Z)Z")
	private boolean foliageonleaves$suppressDuringFeaturePlacement(
			final PlacedFeature feature,
			final RandomSource random,
			final BlockPos origin,
			final boolean checkBiome,
			final Operation<Boolean> original
	) {
		LeafPlacementHelper.pushLeafPlacementSuppression();
		try {
			return original.call(feature, random, origin, checkBiome);
		} finally {
			LeafPlacementHelper.popLeafPlacementSuppression();
		}
	}
}
