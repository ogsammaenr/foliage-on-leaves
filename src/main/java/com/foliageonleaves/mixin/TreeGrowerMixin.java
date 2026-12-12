package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Final safety net preventing any {@link TreeGrower} (vanilla or modded, single or 2x2)
 * from generating a tree at a position resting on top of a leaf block.
 */
@Mixin(TreeGrower.class)
public abstract class TreeGrowerMixin {
	@Inject(method = "growTree", at = @At("HEAD"), cancellable = true)
	private void foliageonleaves$preventTreeGrowerOnLeaves(
			final ServerLevel level,
			final ChunkGenerator generator,
			final BlockPos pos,
			final BlockState state,
			final RandomSource random,
			final CallbackInfoReturnable<Boolean> cir
	) {
		if (LeafPlacementHelper.isOnLeafSurface(level, pos)) {
			cir.setReturnValue(false);
		}
	}
}
