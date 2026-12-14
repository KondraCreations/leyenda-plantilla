package org.astral.leyenda.aparecido.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.astral.leyenda.aparecido.Aparecido;
import org.astral.leyenda.aparecido.config.setting.Setting;
import org.astral.leyenda.aparecido.config.setting.SettingGroup;
import org.astral.leyenda.aparecido.config.setting.SettingGroups;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Servidor -> cliente: ajustes para el menu de opciones. */
public record SettingsMenuPayload(boolean canEdit, @NotNull List<GroupData> groups) implements CustomPacketPayload {

	public static final Type<SettingsMenuPayload> TYPE = new Type<>(Aparecido.id("settings_menu"));
	public static final StreamCodec<ByteBuf, SettingsMenuPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, SettingsMenuPayload::canEdit,
			GroupData.CODEC.apply(ByteBufCodecs.list()), SettingsMenuPayload::groups,
			SettingsMenuPayload::new);

	/** Foto de los ajustes actuales del servidor. */
	public static @NotNull SettingsMenuPayload snapshot(boolean canEdit) {
		return new SettingsMenuPayload(canEdit, SettingGroups.all().stream().map(GroupData::of).toList());
	}

	@NotNull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** Un grupo: su id (lang aparecido.config.&lt;id&gt;) y sus ajustes. */
	public record GroupData(@NotNull String id, @NotNull List<SettingData> settings) {

		public static final StreamCodec<ByteBuf, GroupData> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, GroupData::id,
				SettingData.CODEC.apply(ByteBufCodecs.list()), GroupData::settings,
				GroupData::new);

		static @NotNull GroupData of(@NotNull SettingGroup group) {
			return new GroupData(group.id(), group.settings().stream().map(SettingData::of).toList());
		}
	}

	/** Un ajuste: clave, tipo (ordinal de Setting.Type), limites y valor actual como texto. */
	public record SettingData(@NotNull String key, int type, double min, double max, @NotNull String value) {

		public static final StreamCodec<ByteBuf, SettingData> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, SettingData::key,
				ByteBufCodecs.VAR_INT, SettingData::type,
				ByteBufCodecs.DOUBLE, SettingData::min,
				ByteBufCodecs.DOUBLE, SettingData::max,
				ByteBufCodecs.STRING_UTF8, SettingData::value,
				SettingData::new);

		static @NotNull SettingData of(@NotNull Setting setting) {
			return new SettingData(setting.key(), setting.type().ordinal(), setting.min(), setting.max(), setting.value());
		}

		public @NotNull Setting.Type settingType() {
			Setting.Type[] types = Setting.Type.values();
			return types[Math.floorMod(type, types.length)];
		}
	}
}
