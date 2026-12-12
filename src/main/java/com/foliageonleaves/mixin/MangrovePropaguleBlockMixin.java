package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents grounded Mangrove Propagules placed on top of leaves from accepting bonemeal,
 * while leaving hanging propagules underneath leaves completely unaffected.
 */
@Mixin(MangrovePropaguleBlock.class)
public abstract class MangrovePropaguleBlockMixin {
	@Inject(method = "isValidBonemealTarget", at = @At("HEAD"), cancellable = true)
	private void foliageonleaves$preventGroundedPropaguleBonemealOnLeaves(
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
