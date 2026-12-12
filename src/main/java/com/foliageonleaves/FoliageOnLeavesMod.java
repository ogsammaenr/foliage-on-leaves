package com.foliageonleaves;

import com.foliageonleaves.config.FoliageConfig;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FoliageOnLeavesMod implements ModInitializer {
	public static final String MOD_ID = "foliageonleaves";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		FoliageConfig.load();
		LOGGER.info("Foliage On Leaves initialized: config loaded from {}", FoliageConfig.getConfigPath());
	}
}
