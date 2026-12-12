package com.foliageonleaves.mixin;

import com.foliageonleaves.LeafPlacementHelper;
import com.foliageonleaves.config.FoliageConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Handles two server-side post-placement actions when a plant or hanging decoration is
 * placed on/under a leaf block:
 * <ol>
 *     <li>Marks the supporting leaf block {@code PERSISTENT = true} when configured.</li>
 *     <li>On dedicated servers with {@code vanillaClientFeedback} enabled, sends the placement
 *     sound directly to the placing player and returns {@link InteractionResult#SUCCESS_SERVER}
 *     so unmodded vanilla clients still see the hand-swing animation and hear the block sound.</li>
 * </ol>
 */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
	@Shadow
	protected abstract SoundEvent getPlaceSound(BlockState blockState);

	@Inject(method = "place", at = @At("RETURN"), cancellable = true)
	private void foliageonleaves$handlePostPlacementOnLeaves(
			final BlockPlaceContext context,
			final CallbackInfoReturnable<InteractionResult> cir
	) {
		if (!cir.getReturnValue().consumesAction()) {
			return;
		}
		final Level level = context.getLevel();
		if (level.isClientSide()) {
			return;
		}
		final BlockPos placedPos = context.getClickedPos();
		final BlockState placedState = level.getBlockState(placedPos);
		final boolean placedOnOrUnderLeaf =
				LeafPlacementHelper.handleLeafPlacementPostAction(level, placedPos, placedState);

		if (placedOnOrUnderLeaf && FoliageConfig.get().shouldSendVanillaClientFeedback()) {
			if (context.getPlayer() instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
				final SoundType soundType = placedState.getSoundType();
				final SoundEvent placeSound = this.getPlaceSound(placedState);
				serverPlayer.connection.send(new ClientboundSoundPacket(
						BuiltInRegistries.SOUND_EVENT.wrapAsHolder(placeSound),
						SoundSource.BLOCKS,
						placedPos.getX() + 0.5,
						placedPos.getY() + 0.5,
						placedPos.getZ() + 0.5,
						(soundType.getVolume() + 1.0F) / 2.0F,
						soundType.getPitch() * 0.8F,
						level.getRandom().nextLong()
				));
			}
			cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
		}
	}
}
