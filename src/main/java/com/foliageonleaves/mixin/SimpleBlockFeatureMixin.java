package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Suppresses leaf-placement overrides while {@link SimpleBlockFeature} runs directly
 * (such as from grass/moss bonemeal or direct configured-feature placement on
 * {@code ServerLevel}) so vanilla vegetation features never scatter plants onto leaves.
 */
@Mixin(SimpleBlockFeature.class)
public abstract class SimpleBlockFeatureMixin {
	@WrapMethod(method = "place")
	private boolean foliageonleaves$suppressDuringSimpleBlockFeature(
			final WorldGenLevel level,
			final ChunkGenerator generator,
			final RandomSource random,
			final BlockPos pos,
			final Operation<Boolean> original
	) {
		LeafPlacementHelper.pushLeafPlacementSuppression();
		try {
			return original.call(level, generator, random, pos);
		} finally {
			LeafPlacementHelper.popLeafPlacementSuppression();
		}
	}
}
