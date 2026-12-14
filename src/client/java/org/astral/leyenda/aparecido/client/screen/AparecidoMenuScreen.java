package org.astral.leyenda.aparecido.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.astral.leyenda.aparecido.client.config.AparecidoClientConfig;
import org.astral.leyenda.aparecido.config.setting.Setting;
import org.astral.leyenda.aparecido.config.setting.SettingGroup;
import org.astral.leyenda.aparecido.network.payload.SettingsMenuPayload;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Locale;
import java.util.function.Consumer;

/** Menú de opciones del mod. */
public class AparecidoMenuScreen extends Screen {

	private static final int ITEM_HEIGHT = 24;
	private static final int PAD = 10;

	private final @Nullable Screen parent;
	private final List<MenuGroup> groups = new ArrayList<>();
	private final List<Button> groupButtons = new ArrayList<>();
	private int selected;
	private @Nullable MenuList settingList;

	public AparecidoMenuScreen(@Nullable Screen parent, @Nullable SettingsMenuPayload snapshot) {
		super(Component.translatable("aparecido.menu.title"));
		this.parent = parent;
		groups.add(clientGroup());
		if (snapshot != null && snapshot.canEdit()) {
			for (SettingsMenuPayload.GroupData group : snapshot.groups()) {
				groups.add(serverGroup(group));
			}
		}
	}

	/** Abre el menú. */
	public static void open(@NotNull Minecraft minecraft, @Nullable SettingsMenuPayload snapshot) {
		Screen current = minecraft.screen;
		if (current instanceof AparecidoMenuScreen menu) {
			current = menu.parent;
		}
		minecraft.setScreen(new AparecidoMenuScreen(current, snapshot));
	}

	private static @NotNull MenuGroup clientGroup() {
		SettingGroup group = AparecidoClientConfig.group();
		List<MenuSetting> settings = new ArrayList<>();
		for (Setting setting : group.settings()) {
			MenuSetting menu = new MenuSetting(setting.key(), setting.type(), setting.min(), setting.max(), setting.value());
			menu.apply = raw -> {
				if (setting.set(raw)) {
					group.save().run();
				}
				menu.value = setting.value();
			};
			settings.add(menu);
		}
		return new MenuGroup(group.id(), settings);
	}

	private static @NotNull MenuGroup serverGroup(@NotNull SettingsMenuPayload.GroupData group) {
		List<MenuSetting> settings = new ArrayList<>();
		for (SettingsMenuPayload.SettingData data : group.settings()) {
			MenuSetting menu = new MenuSetting(data.key(), data.settingType(), data.min(), data.max(), data.value());
			menu.apply = raw -> {
				menu.value = raw;
				ClientPacketListener connection = Minecraft.getInstance().getConnection();
				if (connection != null) {
					connection.sendCommand("leyenda aparecido config " + group.id() + " " + data.key() + " " + raw);
				}
			};
			settings.add(menu);
		}
		return new MenuGroup(group.id(), settings);
	}

	@Override
	protected void init() {
		groupButtons.clear();
		int top = 32;
		int listHeight = this.height - top - 32;
		int leftWidth = Mth.clamp(this.width / 4, 90, 140);

		MenuList groupList = new MenuList(Objects.requireNonNull(this.minecraft), leftWidth, listHeight, top, PAD);
		List<MenuList.Row> groupRows = new ArrayList<>();
		for (int i = 0; i < groups.size(); i++) {
			int index = i;
			Button button = Button.builder(groups.get(i).title(), pressed -> selectGroup(index))
					.bounds(0, 0, leftWidth, 20).build();
			groupButtons.add(button);
			groupRows.add(new MenuList.Row(null, button, null));
		}
		groupList.setRows(groupRows);
		this.addRenderableWidget(groupList);

		int rightX = PAD + leftWidth + 8;
		settingList = new MenuList(minecraft, this.width - rightX - PAD, listHeight, top, rightX);
		this.addRenderableWidget(settingList);
		selectGroup(Mth.clamp(selected, 0, groups.size() - 1));

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
				.bounds(this.width / 2 - 100, this.height - 26, 200, 20).build());
	}

	private void selectGroup(int index) {
		selected = index;
		for (int i = 0; i < groupButtons.size(); i++) {
			groupButtons.get(i).active = i != index;
		}
		if (settingList == null) {
			return;
		}
		MenuGroup group = groups.get(index);
		List<MenuList.Row> rows = new ArrayList<>();
		for (MenuSetting setting : group.settings()) {
			rows.add(createRow(group, setting));
		}
		settingList.setRows(rows);
	}

	private @NotNull MenuList.Row createRow(@NotNull MenuGroup group, @NotNull MenuSetting setting) {
		Component name = Component.translatable("aparecido.config." + group.id() + "." + setting.key);
		if (setting.type == Setting.Type.BOOLEAN) {
			Tooltip tooltip = Tooltip.create(Component.translatable("aparecido.menu.tooltip.bool", setting.key));
			CycleButton<Boolean> button = CycleButton.onOffBuilder(Boolean.parseBoolean(setting.value))
					.displayOnlyValue()
					.withTooltip(value -> tooltip)
					.create(0, 0, 150, 20, name, (cycle, value) -> setting.apply.accept(String.valueOf(value)));
			return new MenuList.Row(name, button, null);
		}
		SettingSlider slider = new SettingSlider(setting);
		slider.setTooltip(Tooltip.create(Component.translatable("aparecido.menu.tooltip", setting.key, setting.range())));
		return new MenuList.Row(name, slider, slider::commit);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		boolean result = super.mouseReleased(mouseX, mouseY, button);
		if (settingList != null) {
			settingList.commitAll();
		}
		return result;
	}

	@Override
	public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
	}

	@Override
	public void onClose() {
		if (settingList != null) {
			settingList.commitAll();
		}
		Objects.requireNonNull(this.minecraft).setScreen(parent);
	}

	private record MenuGroup(@NotNull String id, @NotNull List<MenuSetting> settings) {

		@NotNull Component title() {
			return Component.translatable("aparecido.config." + id);
		}
	}

	/** Copia local de un ajuste. */
	private static final class MenuSetting {

		private final @NotNull String key;
		private final Setting.@NotNull Type type;
		private final double min;
		private final double max;
		private @NotNull String value;
		private @NotNull Consumer<String> apply = raw -> {
		};

		private MenuSetting(@NotNull String key, Setting.@NotNull Type type, double min, double max, @NotNull String value) {
			this.key = key;
			this.type = type;
			this.min = min;
			this.max = max;
			this.value = value;
		}

		@NotNull String range() {
			return type == Setting.Type.INTEGER ? (int) min + " - " + (int) max
					: String.format(Locale.ROOT, "%.2f - %.2f", min, max);
		}
	}

	/** Slider entre min y max. */
	private static final class SettingSlider extends AbstractSliderButton {

		private final @NotNull MenuSetting setting;
		private @NotNull String sent;

		private SettingSlider(@NotNull MenuSetting setting) {
			super(0, 0, 150, 20, CommonComponents.EMPTY, initial(setting));
			this.setting = setting;
			this.sent = format(currentValue());
			updateMessage();
		}

		private static double initial(@NotNull MenuSetting setting) {
			double current;
			try {
				current = Double.parseDouble(setting.value);
			} catch (NumberFormatException error) {
				current = setting.min;
			}
			double span = setting.max - setting.min;
			return span <= 0.0 ? 0.0 : Mth.clamp((current - setting.min) / span, 0.0, 1.0);
		}

		private double currentValue() {
			double raw = setting.min + this.value * (setting.max - setting.min);
			return setting.type == Setting.Type.INTEGER ? Math.round(raw) : raw;
		}

		private @NotNull String format(double currentValue) {
			return setting.type == Setting.Type.INTEGER ? String.valueOf((long) currentValue)
					: String.format(Locale.ROOT, "%.3f", currentValue);
		}

		@Override
		protected void updateMessage() {
			double currentValue = currentValue();
			this.setMessage(Component.literal(setting.type == Setting.Type.INTEGER ? String.valueOf((long) currentValue)
					: String.format(Locale.ROOT, "%.2f", currentValue)));
		}

		@Override
		protected void applyValue() {
			double span = setting.max - setting.min;
			if (setting.type == Setting.Type.INTEGER && span > 0.0) {
				this.value = (currentValue() - setting.min) / span;
			}
		}

		@Override
		public void onRelease(double mouseX, double mouseY) {
			super.onRelease(mouseX, mouseY);
			commit();
		}

		@Override
		public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
			boolean handled = super.keyPressed(keyCode, scanCode, modifiers);
			// Flechas izquierda y derecha
			if (handled && (keyCode == 262 || keyCode == 263)) {
				commit();
			}
			return handled;
		}

		/** Aplica el valor si cambió. */
		private void commit() {
			String raw = format(currentValue());
			if (!raw.equals(sent)) {
				sent = raw;
				setting.apply.accept(raw);
			}
		}
	}

	/** Lista con scroll de filas. */
	private static final class MenuList extends ContainerObjectSelectionList<MenuList.Row> {

		private final int listX;
		private final List<Row> rows = new ArrayList<>();

		private MenuList(@NotNull Minecraft minecraft, int width, int height, int y, int x) {
			super(minecraft, width, height, y, ITEM_HEIGHT);
			this.listX = x;
			this.setX(x);
			this.centerListVertically = false;
		}

		private void setRows(@NotNull List<Row> newRows) {
			this.clearEntries();
			rows.clear();
			rows.addAll(newRows);
			newRows.forEach(this::addEntry);
			this.setScrollAmount(0.0);
		}

		private void commitAll() {
			for (Row row : rows) {
				if (row.commit != null) {
					row.commit.run();
				}
			}
		}

		@Override
		public int getRowWidth() {
			return this.width - 16;
		}

		@Override
		protected int getScrollbarPosition() {
			return this.listX + this.width - 6;
		}

		private static final class Row extends ContainerObjectSelectionList.Entry<Row> {

			private final @Nullable Component label;
			private final @NotNull AbstractWidget widget;
			private final @Nullable Runnable commit;

			private Row(@Nullable Component label, @NotNull AbstractWidget widget, @Nullable Runnable commit) {
				this.label = label;
				this.widget = widget;
				this.commit = commit;
			}

			@Override
			public void render(@NotNull GuiGraphics graphics, int index, int top, int left, int width, int height,
					int mouseX, int mouseY, boolean hovering, float partialTick) {
				if (label == null) {
					widget.setX(left);
					widget.setWidth(width);
				} else {
					int widgetWidth = Mth.clamp(width * 45 / 100, 60, 150);
					widget.setX(left + width - widgetWidth);
					widget.setWidth(widgetWidth);
					Font font = Minecraft.getInstance().font;
					int labelWidth = width - widgetWidth - 6;
					graphics.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(label, labelWidth)),
							left, top + (height - font.lineHeight) / 2, 0xFFFFFF);
				}
				widget.setY(top);
				widget.render(graphics, mouseX, mouseY, partialTick);
			}

			@NotNull
			@Override
			public @Unmodifiable List<? extends GuiEventListener> children() {
				return List.of(widget);
			}

			@NotNull
			@Override
			public @Unmodifiable List<? extends NarratableEntry> narratables() {
				return List.of(widget);
			}
		}
	}
}
