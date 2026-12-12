package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.NetherFungusBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents vanilla and modded {@link NetherFungusBlock}s placed on top of leaves from
 * accepting bonemeal or growing into huge nether fungi when configured.
 */
@Mixin(NetherFungusBlock.class)
public abstract class NetherFungusBlockMixin {
	@Inject(method = "isValidBonemealTarget", at = @At("HEAD"), cancellable = true)
	private void foliageonleaves$preventFungusBonemealTargetOnLeaves(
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

	@Inject(method = "performBonemeal", at = @At("HEAD"), cancellable = true)
	private void foliageonleaves$preventHugeFungusOnLeaves(
			final ServerLevel level,
			final RandomSource random,
			final BlockPos pos,
			final BlockState state,
			final BonemealSource source,
			final CallbackInfo ci
	) {
		if (LeafPlacementHelper.shouldPreventGrowthOnLeaves(state, level, pos)) {
			ci.cancel();
		}
	}
}
