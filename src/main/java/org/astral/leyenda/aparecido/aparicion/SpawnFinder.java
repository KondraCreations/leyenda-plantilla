package org.astral.leyenda.aparecido.aparicion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Busca el punto donde aparecer la leyenda, a la vista de los jugadores. */
public final class SpawnFinder {

	/** Margen libre alrededor de la caja del cuerpo. */
	private static final double CLEARANCE = 0.4;

	private SpawnFinder() {
	}

	/** Parametros de busqueda de un punto de aparicion. */
	public record Query(@NotNull List<ServerPlayer> viewers, @NotNull Vec3 origin, @Nullable Vec3 direction,
			double minDistance, double maxDistance, @Nullable BoundingBox area, boolean requireSight,
			boolean preferHomes, int attempts) {
	}

	/** Maximo de espectadores que se miran para puntuar. */
	private static final int MAX_VIEWERS = 6;
	/** Candidatos que se puntuan con las casas. */
	private static final int HOME_FINALISTS = 3;

	private record Candidate(@NotNull BlockPos pos, double score) {
	}

	public static @NotNull Optional<BlockPos> find(@NotNull ServerLevel level, @NotNull EntityType<?> type,
			@NotNull Query query) {
		RandomSource random = level.random;
		List<ServerPlayer> viewers = nearestViewers(query);
		List<Candidate> candidates = new ArrayList<>();
		for (int attempt = 0; attempt < query.attempts(); attempt++) {
			BlockPos column = sampleColumn(query, random, attempt);
			BlockPos pos = groundAt(level, column.atY(Mth.floor(query.origin().y)), type, 6);
			if (pos == null) {
				pos = surface(level, column, type);
			}
			if (pos == null || (query.area() != null && !query.area().isInside(pos))) {
				continue;
			}
			int seenBy = seenBy(level, viewers, pos);
			if (query.requireSight() && seenBy == 0) {
				continue;
			}
			candidates.add(new Candidate(pos, score(level, query, viewers, pos, seenBy)));
		}
		if (candidates.isEmpty()) {
			return Optional.empty();
		}
		if (!query.preferHomes()) {
			return Optional.of(best(candidates));
		}
		candidates.sort(Comparator.comparingDouble(Candidate::score).reversed());
		BlockPos best = null;
		double bestScore = Double.NEGATIVE_INFINITY;
		for (Candidate candidate : candidates.subList(0, Math.min(HOME_FINALISTS, candidates.size()))) {
			double score = candidate.score() + Math.min(15L, homesAround(level, candidate.pos(), 16) * 5L);
			if (score > bestScore) {
				bestScore = score;
				best = candidate.pos();
			}
		}
		return Optional.ofNullable(best);
	}

	private static @NotNull BlockPos best(@NotNull List<Candidate> candidates) {
		Candidate best = candidates.getFirst();
		for (Candidate candidate : candidates) {
			if (candidate.score() > best.score()) {
				best = candidate;
			}
		}
		return best.pos();
	}

	private static @NotNull List<ServerPlayer> nearestViewers(@NotNull Query query) {
		if (query.viewers().size() <= MAX_VIEWERS) {
			return query.viewers();
		}
		List<ServerPlayer> sorted = new ArrayList<>(query.viewers());
		sorted.sort(Comparator.comparingDouble(viewer -> viewer.distanceToSqr(query.origin())));
		return sorted.subList(0, MAX_VIEWERS);
	}

	private static @NotNull BlockPos sampleColumn(@NotNull Query query, @NotNull RandomSource random, int attempt) {
		BoundingBox area = query.area();
		if (area != null && attempt % 2 == 1) {
			return new BlockPos(Mth.randomBetweenInclusive(random, area.minX(), area.maxX()), area.minY(),
					Mth.randomBetweenInclusive(random, area.minZ(), area.maxZ()));
		}
		double angle;
		if (query.direction() != null && query.direction().horizontalDistanceSqr() > 1.0E-4) {
			// Cono hacia donde mira el jugador.
			angle = Mth.atan2(query.direction().z, query.direction().x) + random.nextGaussian() * 0.45;
		} else {
			angle = random.nextDouble() * Math.PI * 2.0;
		}
		double distance = Mth.lerp(random.nextDouble(), query.minDistance(), Math.max(query.minDistance(), query.maxDistance()));
		return BlockPos.containing(query.origin().x + Math.cos(angle) * distance, query.origin().y,
				query.origin().z + Math.sin(angle) * distance);
	}

	/** Puntuacion de un punto de aparicion. */
	private static double score(@NotNull ServerLevel level, @NotNull Query query, @NotNull List<ServerPlayer> viewers,
			@NotNull BlockPos pos, int seenBy) {
		double score = seenBy * 100.0;
		Vec3 point = Vec3.atBottomCenterOf(pos);
		for (ServerPlayer viewer : viewers) {
			Vec3 eye = viewer.getEyePosition();
			double dx = point.x - eye.x;
			double dy = point.y - eye.y;
			double dz = point.z - eye.z;
			double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (length < 1.0E-7) {
				continue;
			}
			Vec3 look = viewer.getViewVector(1.0F);
			double dot = (look.x * dx + look.y * dy + look.z * dz) / length;
			if (dot > 0.5) {
				score += 20.0;
			}
		}
		if (level.canSeeSky(pos)) {
			score += 10.0;
		}
		double middle = (query.minDistance() + query.maxDistance()) / 2.0;
		score -= Math.abs(Math.sqrt(pos.distToCenterSqr(query.origin())) - middle);
		return score;
	}

	/** Cuantos espectadores la ven desde pos. */
	public static int seenBy(@NotNull ServerLevel level, @NotNull List<ServerPlayer> viewers, @NotNull BlockPos pos) {
		Vec3 head = Vec3.atBottomCenterOf(pos).add(0, 1.6, 0);
		Vec3 waist = Vec3.atBottomCenterOf(pos).add(0, 0.9, 0);
		int count = 0;
		for (ServerPlayer viewer : viewers) {
			if (canSee(level, viewer, head) || canSee(level, viewer, waist)) {
				count++;
			}
		}
		return count;
	}

	private static boolean canSee(@NotNull ServerLevel level, @NotNull ServerPlayer viewer, @NotNull Vec3 target) {
		Vec3 eye = viewer.getEyePosition();
		if (eye.distanceToSqr(target) > 128 * 128) {
			return false;
		}
		return level.clip(new ClipContext(eye, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer))
				.getType() == HitResult.Type.MISS;
	}

	/** Superficie de la columna. */
	public static @Nullable BlockPos surface(@NotNull ServerLevel level, @NotNull BlockPos column, @NotNull EntityType<?> type) {
		if (!level.isLoaded(column)) {
			return null;
		}
		BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
		return standable(level, pos, type) ? pos : null;
	}

	/** Suelo libre mas cercano en vertical a around. */
	public static @Nullable BlockPos groundAt(@NotNull ServerLevel level, @NotNull BlockPos around,
			@NotNull EntityType<?> type, int range) {
		for (int dy = 0; dy <= range; dy++) {
			for (int sign : new int[]{1, -1}) {
				BlockPos pos = around.above(dy * sign);
				if (level.isLoaded(pos) && standable(level, pos, type)) {
					return pos;
				}
				if (dy == 0) {
					break;
				}
			}
		}
		return null;
	}

	/** Suelo firme con espacio libre para el cuerpo. */
	public static boolean standable(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull EntityType<?> type) {
		BlockPos below = pos.below();
		if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) || !level.getFluidState(pos).isEmpty()) {
			return false;
		}
		AABB body = type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		return level.noCollision(body.inflate(CLEARANCE, 0, CLEARANCE).expandTowards(0, CLEARANCE, 0));
	}

	/** Numero de camas en el radio (casas). */
	public static long homesAround(@NotNull ServerLevel level, @NotNull BlockPos center, int radius) {
		return level.getPoiManager().getCountInRange(type -> type.is(PoiTypes.HOME), center, radius,
				PoiManager.Occupancy.ANY);
	}
}
