package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import com.foliageonleaves.config.FoliageConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents Bone Meal from being consumed on any sapling/mushroom/fungus resting on top of
 * leaf blocks, and resyncs held item state to vanilla clients on dedicated servers so no
 * temporary ghost decrement appears.
 */
@Mixin(BoneMealItem.class)
public abstract class BoneMealItemMixin {
	@Inject(method = "growCrop", at = @At("HEAD"), cancellable = true)
	private static void foliageonleaves$preventBoneMealOnLeafPlants(
			final ItemStack itemStack,
			final Level level,
			final BlockPos pos,
			final CallbackInfoReturnable<Boolean> cir
	) {
		final BlockState state = level.getBlockState(pos);
		if (LeafPlacementHelper.shouldPreventGrowthOnLeaves(state, level, pos)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "useOn", at = @At("RETURN"))
	private void foliageonleaves$resyncVanillaClientAfterRejectedBonemeal(
			final UseOnContext context,
			final CallbackInfoReturnable<InteractionResult> cir
	) {
		if (cir.getReturnValue().consumesAction()) {
			return;
		}
		final Level level = context.getLevel();
		if (level.isClientSide() || !FoliageConfig.get().shouldSendVanillaClientFeedback()) {
			return;
		}
		final BlockPos pos = context.getClickedPos();
		if (context.getPlayer() instanceof ServerPlayer serverPlayer
				&& serverPlayer.connection != null
				&& LeafPlacementHelper.shouldPreventGrowthOnLeaves(level.getBlockState(pos), level, pos)) {
			serverPlayer.inventoryMenu.sendAllDataToRemote();
		}
	}
}
