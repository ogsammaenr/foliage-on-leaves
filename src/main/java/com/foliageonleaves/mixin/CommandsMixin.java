package com.foliageonleaves.mixin;

import com.foliageonleaves.command.FoliageCommands;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Registers the {@code /foliageonleaves} server admin command directly without requiring Fabric API.
 */
@Mixin(Commands.class)
public abstract class CommandsMixin {
	@Shadow
	@Final
	private CommandDispatcher<CommandSourceStack> dispatcher;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void foliageonleaves$registerCommands(
			final Commands.CommandSelection commandSelection,
			final CommandBuildContext context,
			final CallbackInfo ci
	) {
		FoliageCommands.register(this.dispatcher);
	}
}
