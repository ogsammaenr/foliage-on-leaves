package com.foliageonleaves.client;

import com.foliageonleaves.config.FoliageConfig;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Native Minecraft 26.3 configuration screen accessible from Mod Menu.
 * Requires no external config-GUI libraries and persists changes directly to
 * {@code config/foliageonleaves.json}.
 */
public final class FoliageConfigScreen extends OptionsSubScreen {
	private static final int FULL_WIDGET_WIDTH = 310;
	private static final int WIDGET_HEIGHT = 20;

	private FoliageConfig workingCopy;

	public FoliageConfigScreen(final Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable("config.foliageonleaves.title"));
		this.workingCopy = FoliageConfig.get().copy();
	}

	@Override
	protected void addOptions() {
		if (this.list == null) {
			return;
		}

		// Section 1: Top-of-leaf placement
		this.list.addHeader(Component.translatable("config.foliageonleaves.section.top_placement"));
		this.list.addBig(createToggle(
				"enabled",
				this.workingCopy.enabled,
				value -> this.workingCopy.enabled = value
		));
		this.list.addBig(createToggle(
				"make_leaf_persistent_on_plant",
				this.workingCopy.makeLeafPersistentOnPlant,
				value -> this.workingCopy.makeLeafPersistentOnPlant = value
		));
		this.list.addBig(createToggle(
				"allow_saplings_on_leaves",
				this.workingCopy.allowSaplingsOnLeaves,
				value -> this.workingCopy.allowSaplingsOnLeaves = value
		));
		this.list.addBig(createToggle(
				"prevent_sapling_growth_on_leaves",
				this.workingCopy.preventSaplingGrowthOnLeaves,
				value -> this.workingCopy.preventSaplingGrowthOnLeaves = value
		));
		this.list.addBig(createToggle(
				"allow_mushrooms_and_fungi_on_leaves",
				this.workingCopy.allowMushroomsAndFungiOnLeaves,
				value -> this.workingCopy.allowMushroomsAndFungiOnLeaves = value
		));
		this.list.addBig(createToggle(
				"prevent_mushroom_growth_on_leaves",
				this.workingCopy.preventMushroomGrowthOnLeaves,
				value -> this.workingCopy.preventMushroomGrowthOnLeaves = value
		));
		this.list.addBig(createToggle(
				"allow_crops_on_leaves",
				this.workingCopy.allowCropsOnLeaves,
				value -> this.workingCopy.allowCropsOnLeaves = value
		));

		// Section 2: Under-leaf hanging decoration
		this.list.addHeader(Component.translatable("config.foliageonleaves.section.under_leaf"));
		this.list.addBig(createToggle(
				"allow_under_leaf_decoration",
				this.workingCopy.allowUnderLeafDecoration,
				value -> this.workingCopy.allowUnderLeafDecoration = value
		));
		this.list.addBig(createToggle(
				"make_leaf_persistent_on_under_plant",
				this.workingCopy.makeLeafPersistentOnUnderPlant,
				value -> this.workingCopy.makeLeafPersistentOnUnderPlant = value
		));

		// Section 3: Server-side-only vanilla client feedback
		this.list.addHeader(Component.translatable("config.foliageonleaves.section.server_side"));
		this.list.addBig(createToggle(
				"vanilla_client_feedback",
				this.workingCopy.vanillaClientFeedback,
				value -> this.workingCopy.vanillaClientFeedback = value
		));

		// Section 4: Custom block ID lists (comma-separated)
		this.list.addHeader(Component.translatable("config.foliageonleaves.section.custom_lists"));
		addBlockListField(
				"custom_leaf_blocks",
				this.workingCopy.customLeafBlocks,
				values -> this.workingCopy.customLeafBlocks = values
		);
		addBlockListField(
				"excluded_leaf_blocks",
				this.workingCopy.excludedLeafBlocks,
				values -> this.workingCopy.excludedLeafBlocks = values
		);
		addBlockListField(
				"custom_allowed_plants",
				this.workingCopy.customAllowedPlants,
				values -> this.workingCopy.customAllowedPlants = values
		);
		addBlockListField(
				"custom_blocked_plants",
				this.workingCopy.customBlockedPlants,
				values -> this.workingCopy.customBlockedPlants = values
		);
		addBlockListField(
				"custom_hangable_plants",
				this.workingCopy.customHangablePlants,
				values -> this.workingCopy.customHangablePlants = values
		);
	}

	@Override
	protected void addFooter() {
		final LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		footer.addChild(Button.builder(
				Component.translatable("config.foliageonleaves.button.reset"),
				button -> {
					this.workingCopy = new FoliageConfig();
					this.rebuildWidgets();
				}
		).width(100).build());
		footer.addChild(Button.builder(
				CommonComponents.GUI_CANCEL,
				button -> this.onClose()
		).width(100).build());
		footer.addChild(Button.builder(
				CommonComponents.GUI_DONE,
				button -> {
					FoliageConfig.save(this.workingCopy);
					this.onClose();
				}
		).width(100).build());
	}

	@Override
	public void removed() {
		// Do not save vanilla game options on exit; mod config is saved explicitly via Done.
	}

	private CycleButton<Boolean> createToggle(
			final String key,
			final boolean initialValue,
			final Consumer<Boolean> onChange
	) {
		final Component label = Component.translatable("config.foliageonleaves.option." + key);
		final Tooltip tooltip = Tooltip.create(Component.translatable("config.foliageonleaves.tooltip." + key));
		return CycleButton.onOffBuilder(initialValue)
				.withTooltip(value -> tooltip)
				.create(0, 0, FULL_WIDGET_WIDTH, WIDGET_HEIGHT, label, (button, value) -> onChange.accept(value));
	}

	private void addBlockListField(
			final String key,
			final List<String> initialValues,
			final Consumer<List<String>> onChange
	) {
		final Component label = Component.translatable("config.foliageonleaves.option." + key);
		final Tooltip tooltip = Tooltip.create(Component.translatable("config.foliageonleaves.tooltip." + key));
		final StringWidget labelWidget = new StringWidget(FULL_WIDGET_WIDTH, 14, label, this.font);
		labelWidget.setTooltip(tooltip);
		this.list.addBig(labelWidget);

		final EditBox editBox = new EditBox(this.font, FULL_WIDGET_WIDTH, WIDGET_HEIGHT, label);
		editBox.setMaxLength(2048);
		editBox.setHint(Component.translatable("config.foliageonleaves.hint.block_ids"));
		editBox.setTooltip(tooltip);
		editBox.setValue(FoliageConfig.joinCommaSeparated(initialValues));
		editBox.setResponder(text -> onChange.accept(FoliageConfig.parseCommaSeparated(text)));
		this.list.addBig(editBox);
	}
}
