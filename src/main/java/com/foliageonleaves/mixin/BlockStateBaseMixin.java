package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ensures plants and flowers that override {@code mayPlaceOn} or {@code canSurvive}
 * without calling {@code super} (such as Wither Rose, Dry Grass, Cactus Flower, Leaf Litter,
 * Azalea, Nether Roots/Fungi, and custom modded plants/flowers) can also be placed
 * and survive on top of leaf blocks.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
	@Shadow
	protected abstract BlockState asState();

	@Inject(method = "canSurvive", at = @At("RETURN"), cancellable = true)
	private void foliageonleaves$allowSurviveOnLeaves(
			final LevelReader level,
			final BlockPos pos,
			final CallbackInfoReturnable<Boolean> cir
	) {
		if (cir.getReturnValueZ()) {
			return;
		}
		final BlockState self = this.asState();
		if (LeafPlacementHelper.canSurviveOnLeaves(self, level, pos)
				|| LeafPlacementHelper.canHangUnderLeaves(self, level, pos)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void foliageonleaves$preventSaplingRandomTickOnLeaves(
			final ServerLevel level,
			final BlockPos pos,
			final RandomSource random,
			final CallbackInfo ci
	) {
		if (LeafPlacementHelper.shouldPreventGrowthOnLeaves(this.asState(), level, pos)) {
			ci.cancel();
		}
	}
}
