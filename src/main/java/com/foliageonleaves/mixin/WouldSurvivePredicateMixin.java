package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.blockpredicates.WouldSurvivePredicate;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Suppresses leaf-placement overrides while {@link WouldSurvivePredicate} evaluates block
 * survival (used by vanilla and modded tree/vegetation placement filters) so saplings and
 * plants never report leaves as valid worldgen ground.
 */
@Mixin(WouldSurvivePredicate.class)
public abstract class WouldSurvivePredicateMixin {
	@WrapMethod(method = "test(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Z")
	private boolean foliageonleaves$suppressDuringWouldSurviveCheck(
			final LevelAccessor level,
			final BlockPos pos,
			final Operation<Boolean> original
	) {
		LeafPlacementHelper.pushLeafPlacementSuppression();
		try {
			return original.call(level, pos);
		} finally {
			LeafPlacementHelper.popLeafPlacementSuppression();
		}
	}
}
