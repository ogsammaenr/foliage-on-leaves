package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HangingMossBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows {@link HangingMossBlock} (Pale Hanging Moss and modded subclasses) to stay attached
 * underneath vanilla and modded leaf blocks during placement, neighbor updates, and ticks.
 */
@Mixin(HangingMossBlock.class)
public abstract class HangingMossBlockMixin {
	@Inject(method = "canStayAtPosition", at = @At("RETURN"), cancellable = true)
	private void foliageonleaves$allowHangingMossUnderLeaves(
			final BlockGetter level,
			final BlockPos pos,
			final CallbackInfoReturnable<Boolean> cir
	) {
		if (cir.getReturnValueZ()) {
			return;
		}
		final Block self = (Block) (Object) this;
		if (LeafPlacementHelper.canHangingMossStayUnderLeaves(self.defaultBlockState(), level, pos)) {
			cir.setReturnValue(true);
		}
	}
}
