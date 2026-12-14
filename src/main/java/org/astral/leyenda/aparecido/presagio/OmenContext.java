package org.astral.leyenda.aparecido.presagio;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Contexto de un suceso: centro, jugadores y radio. */
public record OmenContext(@NotNull ServerLevel level, @NotNull BlockPos center, int radius,
		@NotNull List<ServerPlayer> players, @NotNull RandomSource random) {
}
