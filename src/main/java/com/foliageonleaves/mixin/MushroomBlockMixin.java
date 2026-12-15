package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents vanilla and modded {@link MushroomBlock}s placed on top of leaves from
 * accepting bonemeal or growing into huge mushrooms when configured.
 */
@Mixin(MushroomBlock.class)
public abstract class MushroomBlockMixin {
	@Inject(method = "isValidBonemealTarget", at = @At("HEAD"), cancellable = true)
	private void foliageonleaves$preventMushroomBonemealTargetOnLeaves(
			final LevelReader level,
			final BlockPos pos,
			final BlockState state,
			final BonemealSource source,
			final CallbackInfoReturnable<Boolean> cir
	) {
		if (LeafPlacementHelper.shouldPreventGrowthOnLeaves(state, level, pos)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "growMushroom", at = @At("HEAD"), cancellable = true)
	private void foliageonleaves$preventHugeMushroomOnLeaves(
			final ServerLevel level,
			final BlockPos pos,
			final BlockState state,
			final RandomSource random,
			final CallbackInfoReturnable<Boolean> cir
	) {
		if (LeafPlacementHelper.shouldPreventGrowthOnLeaves(state, level, pos)) {
			cir.setReturnValue(false);
		}
	}

	@WrapMethod(method = "randomTick")
	private void foliageonleaves$preventNaturalSpreadOntoLeaves(
			final BlockState state,
			final ServerLevel level,
			final BlockPos pos,
			final RandomSource random,
			final Operation<Void> original
	) {
		LeafPlacementHelper.pushLeafPlacementSuppression();
		try {
			original.call(state, level, pos, random);
		} finally {
			LeafPlacementHelper.popLeafPlacementSuppression();
		}
	}
}
