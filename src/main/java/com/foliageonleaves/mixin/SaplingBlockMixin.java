package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows vanilla and modded {@link SaplingBlock}s to stay decorative on top of leaves
 * without ever advancing growth stages, accepting bonemeal, or growing into trees.
 */
@Mixin(SaplingBlock.class)
public abstract class SaplingBlockMixin {
	@Inject(method = "advanceTree", at = @At("HEAD"), cancellable = true)
	private void foliageonleaves$preventAdvanceTreeOnLeaves(
			final ServerLevel level,
			final BlockPos pos,
			final BlockState state,
			final RandomSource random,
			final CallbackInfo ci
	) {
		if (LeafPlacementHelper.shouldPreventGrowthOnLeaves(state, level, pos)) {
			ci.cancel();
		}
	}

	@Inject(method = "isValidBonemealTarget", at = @At("HEAD"), cancellable = true)
	private void foliageonleaves$preventBonemealTargetOnLeaves(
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
}
