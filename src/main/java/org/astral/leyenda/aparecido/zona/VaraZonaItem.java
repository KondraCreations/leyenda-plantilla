package org.astral.leyenda.aparecido.zona;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Vara de zona: marca las esquinas de una zona. */
public final class VaraZonaItem extends Item {

	public VaraZonaItem(@NotNull Properties properties) {
		super(properties);
	}

	@Override
	public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
		if (!context.getLevel().isClientSide() && context.getPlayer() instanceof ServerPlayer serverPlayer
				&& serverPlayer.isShiftKeyDown() && ZoneSelection.canUse(serverPlayer)) {
			ZoneSelection.pick(serverPlayer, 2, context.getClickedPos());
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context,
			@NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
		tooltip.add(Component.translatable("item.aparecido.vara_zona.desc").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
	}
}
