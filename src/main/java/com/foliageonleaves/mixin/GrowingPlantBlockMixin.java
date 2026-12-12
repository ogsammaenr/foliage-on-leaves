package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.GrowingPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows downward-hanging {@link GrowingPlantBlock}s (Cave Vines / Glow Berries, Weeping Vines,
 * and modded ceiling vines) to hang underneath vanilla and modded leaf blocks.
 */
@Mixin(GrowingPlantBlock.class)
public abstract class GrowingPlantBlockMixin {
	@Inject(method = "canSurvive", at = @At("RETURN"), cancellable = true)
	private void foliageonleaves$allowDownwardGrowingPlantsUnderLeaves(
			final BlockState state,
			final LevelReader level,
			final BlockPos pos,
			final CallbackInfoReturnable<Boolean> cir
	) {
		if (cir.getReturnValueZ()) {
			return;
		}
		if (LeafPlacementHelper.canHangUnderLeaves(state, level, pos)) {
			cir.setReturnValue(true);
		}
	}
}
