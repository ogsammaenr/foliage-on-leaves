package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows {@link VegetationBlock} subclasses (vanilla and modded) to pass direct
 * {@code mayPlaceOn} checks when placed on top of leaf blocks.
 */
@Mixin(VegetationBlock.class)
public abstract class VegetationBlockMixin {
	@Inject(method = "mayPlaceOn", at = @At("RETURN"), cancellable = true)
	private void foliageonleaves$allowMayPlaceOnLeaves(
			final BlockState floorState,
			final BlockGetter level,
			final BlockPos floorPos,
			final CallbackInfoReturnable<Boolean> cir
	) {
		if (cir.getReturnValueZ()) {
			return;
		}
		final Block self = (Block) (Object) this;
		if (LeafPlacementHelper.canPlaceBlockOnLeaf(self, floorState, level)) {
			cir.setReturnValue(true);
		}
	}
}
