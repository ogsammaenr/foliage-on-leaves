package com.foliageonleaves.command;

import com.foliageonleaves.config.FoliageConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * Server-side admin command {@code /foliageonleaves} for managing configuration live
 * without restarting the server or requiring client-side mods.
 */
public final class FoliageCommands {
	private record BooleanOption(
			String name,
			Function<FoliageConfig, Boolean> getter,
			BiConsumer<FoliageConfig, Boolean> setter
	) {
	}

	private static final Map<String, BooleanOption> BOOLEAN_OPTIONS = createBooleanOptions();

	private FoliageCommands() {
	}

	private static Map<String, BooleanOption> createBooleanOptions() {
		final Map<String, BooleanOption> map = new LinkedHashMap<>();
		registerOption(map, "enabled", c -> c.enabled, (c, v) -> c.enabled = v);
		registerOption(map, "allowSaplingsOnLeaves", c -> c.allowSaplingsOnLeaves, (c, v) -> c.allowSaplingsOnLeaves = v);
		registerOption(map, "preventSaplingGrowthOnLeaves", c -> c.preventSaplingGrowthOnLeaves, (c, v) -> c.preventSaplingGrowthOnLeaves = v);
		registerOption(map, "allowMushroomsAndFungiOnLeaves", c -> c.allowMushroomsAndFungiOnLeaves, (c, v) -> c.allowMushroomsAndFungiOnLeaves = v);
		registerOption(map, "preventMushroomGrowthOnLeaves", c -> c.preventMushroomGrowthOnLeaves, (c, v) -> c.preventMushroomGrowthOnLeaves = v);
		registerOption(map, "allowCropsOnLeaves", c -> c.allowCropsOnLeaves, (c, v) -> c.allowCropsOnLeaves = v);
		registerOption(map, "makeLeafPersistentOnPlant", c -> c.makeLeafPersistentOnPlant, (c, v) -> c.makeLeafPersistentOnPlant = v);
		registerOption(map, "allowUnderLeafDecoration", c -> c.allowUnderLeafDecoration, (c, v) -> c.allowUnderLeafDecoration = v);
		registerOption(map, "makeLeafPersistentOnUnderPlant", c -> c.makeLeafPersistentOnUnderPlant, (c, v) -> c.makeLeafPersistentOnUnderPlant = v);
		registerOption(map, "vanillaClientFeedback", c -> c.vanillaClientFeedback, (c, v) -> c.vanillaClientFeedback = v);
		return Map.copyOf(map);
	}

	private static void registerOption(
			final Map<String, BooleanOption> map,
			final String name,
			final Function<FoliageConfig, Boolean> getter,
			final BiConsumer<FoliageConfig, Boolean> setter
	) {
		map.put(name, new BooleanOption(name, getter, setter));
	}

	public static void register(final CommandDispatcher<CommandSourceStack> dispatcher) {
		final LiteralArgumentBuilder<CommandSourceStack> setNode = Commands.literal("set");
		for (final BooleanOption option : BOOLEAN_OPTIONS.values()) {
			setNode.then(Commands.literal(option.name())
					.then(Commands.argument("value", BoolArgumentType.bool())
							.executes(ctx -> {
								final boolean newValue = BoolArgumentType.getBool(ctx, "value");
								final FoliageConfig updated = FoliageConfig.get().copy();
								option.setter().accept(updated, newValue);
								FoliageConfig.save(updated);
								ctx.getSource().sendSuccess(
										() -> Component.literal("[FoliageOnLeaves] Set " + option.name() + " = " + newValue + " (saved)"),
										true
								);
								return 1;
							})));
		}

		dispatcher.register(
				Commands.literal("foliageonleaves")
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.then(Commands.literal("reload")
								.executes(ctx -> {
									FoliageConfig.load();
									ctx.getSource().sendSuccess(
											() -> Component.literal("[FoliageOnLeaves] Reloaded config from " + FoliageConfig.getConfigPath()),
											true
									);
									return 1;
								}))
						.then(Commands.literal("status")
								.executes(ctx -> {
									final FoliageConfig cfg = FoliageConfig.get();
									final StringBuilder sb = new StringBuilder("[FoliageOnLeaves] Active configuration:");
									for (final BooleanOption option : BOOLEAN_OPTIONS.values()) {
										sb.append("\n  ").append(option.name()).append(" = ").append(option.getter().apply(cfg));
									}
									ctx.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
									return 1;
								}))
						.then(setNode)
		);
	}
}
