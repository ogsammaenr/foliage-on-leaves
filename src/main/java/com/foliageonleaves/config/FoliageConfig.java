package com.foliageonleaves.config;

import com.foliageonleaves.FoliageOnLeavesMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * JSON configuration for Foliage On Leaves stored at {@code config/foliageonleaves.json}.
 * Editable on disk, via {@code /foliageonleaves} on servers, and via Mod Menu on clients.
 *
 * <p>Custom block ID lists are lazily resolved into identity-hashed {@link ReferenceOpenHashSet}s
 * for O(1) allocation-free lookups on server hot paths.
 */
public final class FoliageConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = FoliageOnLeavesMod.MOD_ID + ".json";
	private static final boolean IS_DEDICATED_SERVER =
			FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;

	private static volatile FoliageConfig instance = new FoliageConfig();

	// --- Top-of-leaf placement ---
	public boolean enabled = true;
	public boolean allowSaplingsOnLeaves = true;
	public boolean preventSaplingGrowthOnLeaves = true;
	public boolean allowMushroomsAndFungiOnLeaves = true;
	public boolean preventMushroomGrowthOnLeaves = true;
	public boolean allowCropsOnLeaves = false;
	public boolean makeLeafPersistentOnPlant = true;

	// --- Under-leaf hanging decoration ---
	public boolean allowUnderLeafDecoration = true;
	public boolean makeLeafPersistentOnUnderPlant = true;

	// --- Server-side-only vanilla client experience ---
	/**
	 * When running on a dedicated server, sends hand-swing animation, block placement sound,
	 * and bonemeal inventory resync packets to players so vanilla (unmodded) clients get
	 * native-feeling feedback. Automatically skipped on singleplayer integrated servers.
	 */
	public boolean vanillaClientFeedback = true;

	// --- Custom block ID lists (e.g. "modid:block_name") ---
	public List<String> customLeafBlocks = new ArrayList<>();
	public List<String> excludedLeafBlocks = new ArrayList<>();
	public List<String> customAllowedPlants = new ArrayList<>();
	public List<String> customBlockedPlants = new ArrayList<>();
	public List<String> customHangablePlants = new ArrayList<>();

	// --- Fast runtime lookup caches (not serialized) ---
	private transient volatile ResolvedBlockSets resolvedSets;

	public FoliageConfig() {
		invalidateResolvedSets();
	}

	public static FoliageConfig get() {
		return instance;
	}

	public static void setForTesting(final FoliageConfig config) {
		config.sanitizeAndRebuild();
		instance = config;
	}

	public static Path getConfigPath() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	public static FoliageConfig load() {
		final Path path = getConfigPath();
		FoliageConfig loaded = new FoliageConfig();
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				final FoliageConfig parsed = GSON.fromJson(reader, FoliageConfig.class);
				if (parsed != null) {
					loaded = parsed;
				}
			} catch (IOException | JsonParseException e) {
				FoliageOnLeavesMod.LOGGER.error("Failed to read {}, falling back to defaults.", path, e);
			}
		} else {
			save(loaded);
		}
		loaded.sanitizeAndRebuild();
		instance = loaded;
		return loaded;
	}

	public static void save(final FoliageConfig config) {
		config.sanitizeAndRebuild();
		instance = config;
		final Path path = getConfigPath();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException e) {
			FoliageOnLeavesMod.LOGGER.error("Failed to write config file {}", path, e);
		}
	}

	public boolean shouldSendVanillaClientFeedback() {
		return this.vanillaClientFeedback && IS_DEDICATED_SERVER;
	}

	public FoliageConfig copy() {
		final FoliageConfig copy = new FoliageConfig();
		copy.enabled = this.enabled;
		copy.allowSaplingsOnLeaves = this.allowSaplingsOnLeaves;
		copy.preventSaplingGrowthOnLeaves = this.preventSaplingGrowthOnLeaves;
		copy.allowMushroomsAndFungiOnLeaves = this.allowMushroomsAndFungiOnLeaves;
		copy.preventMushroomGrowthOnLeaves = this.preventMushroomGrowthOnLeaves;
		copy.allowCropsOnLeaves = this.allowCropsOnLeaves;
		copy.makeLeafPersistentOnPlant = this.makeLeafPersistentOnPlant;
		copy.allowUnderLeafDecoration = this.allowUnderLeafDecoration;
		copy.makeLeafPersistentOnUnderPlant = this.makeLeafPersistentOnUnderPlant;
		copy.vanillaClientFeedback = this.vanillaClientFeedback;
		copy.customLeafBlocks = new ArrayList<>(this.customLeafBlocks);
		copy.excludedLeafBlocks = new ArrayList<>(this.excludedLeafBlocks);
		copy.customAllowedPlants = new ArrayList<>(this.customAllowedPlants);
		copy.customBlockedPlants = new ArrayList<>(this.customBlockedPlants);
		copy.customHangablePlants = new ArrayList<>(this.customHangablePlants);
		copy.sanitizeAndRebuild();
		return copy;
	}

	public void sanitizeAndRebuild() {
		this.customLeafBlocks = sanitizeList(this.customLeafBlocks);
		this.excludedLeafBlocks = sanitizeList(this.excludedLeafBlocks);
		this.customAllowedPlants = sanitizeList(this.customAllowedPlants);
		this.customBlockedPlants = sanitizeList(this.customBlockedPlants);
		this.customHangablePlants = sanitizeList(this.customHangablePlants);
		invalidateResolvedSets();
	}

	public void invalidateResolvedSets() {
		this.resolvedSets = null;
	}

	private ResolvedBlockSets resolved() {
		ResolvedBlockSets sets = this.resolvedSets;
		if (sets == null) {
			sets = new ResolvedBlockSets(
					resolveBlocks(this.customLeafBlocks),
					resolveBlocks(this.excludedLeafBlocks),
					resolveBlocks(this.customAllowedPlants),
					resolveBlocks(this.customBlockedPlants),
					resolveBlocks(this.customHangablePlants)
			);
			this.resolvedSets = sets;
		}
		return sets;
	}

	public boolean isCustomLeaf(final Block block) {
		final ReferenceOpenHashSet<Block> set = resolved().customLeaves;
		return set != null && set.contains(block);
	}

	public boolean isExcludedLeaf(final Block block) {
		final ReferenceOpenHashSet<Block> set = resolved().excludedLeaves;
		return set != null && set.contains(block);
	}

	public boolean isCustomAllowedPlant(final Block block) {
		final ReferenceOpenHashSet<Block> set = resolved().customAllowedPlants;
		return set != null && set.contains(block);
	}

	public boolean isCustomBlockedPlant(final Block block) {
		final ReferenceOpenHashSet<Block> set = resolved().customBlockedPlants;
		return set != null && set.contains(block);
	}

	public boolean isCustomHangablePlant(final Block block) {
		final ReferenceOpenHashSet<Block> set = resolved().customHangablePlants;
		return set != null && set.contains(block);
	}

	public static List<String> parseCommaSeparated(final String raw) {
		final List<String> out = new ArrayList<>();
		if (raw == null || raw.isBlank()) {
			return out;
		}
		for (final String token : raw.split(",")) {
			final String trimmed = token.trim();
			if (!trimmed.isEmpty()) {
				out.add(trimmed);
			}
		}
		return sanitizeList(out);
	}

	public static String joinCommaSeparated(final List<String> list) {
		if (list == null || list.isEmpty()) {
			return "";
		}
		return String.join(", ", list);
	}

	private static List<String> sanitizeList(final List<String> input) {
		if (input == null) {
			return new ArrayList<>();
		}
		final Set<String> unique = new LinkedHashSet<>();
		for (final String item : input) {
			if (item != null) {
				final String trimmed = item.trim();
				if (!trimmed.isEmpty()) {
					unique.add(trimmed);
				}
			}
		}
		return new ArrayList<>(unique);
	}

	private static ReferenceOpenHashSet<Block> resolveBlocks(final List<String> rawIds) {
		if (rawIds == null || rawIds.isEmpty()) {
			return null;
		}
		final ReferenceOpenHashSet<Block> resolved = new ReferenceOpenHashSet<>(rawIds.size());
		for (final String raw : rawIds) {
			final Identifier id = Identifier.tryParse(raw);
			if (id == null) {
				FoliageOnLeavesMod.LOGGER.warn("Ignoring invalid block identifier in config: '{}'", raw);
				continue;
			}
			if (BuiltInRegistries.BLOCK.containsKey(id)) {
				final Block block = BuiltInRegistries.BLOCK.getValue(id);
				if (block != Blocks.AIR) {
					resolved.add(block);
				}
			}
		}
		return resolved.isEmpty() ? null : resolved;
	}

	private record ResolvedBlockSets(
			ReferenceOpenHashSet<Block> customLeaves,
			ReferenceOpenHashSet<Block> excludedLeaves,
			ReferenceOpenHashSet<Block> customAllowedPlants,
			ReferenceOpenHashSet<Block> customBlockedPlants,
			ReferenceOpenHashSet<Block> customHangablePlants
	) {
	}
}
