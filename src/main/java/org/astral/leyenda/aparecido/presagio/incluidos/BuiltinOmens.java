package org.astral.leyenda.aparecido.presagio.incluidos;

import org.astral.leyenda.aparecido.presagio.AparecidoOmens;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.astral.leyenda.aparecido.presagio.Omen;
import org.astral.leyenda.aparecido.presagio.OmenContext;
import org.astral.leyenda.aparecido.registro.AparecidoParticles;
import org.astral.leyenda.aparecido.registro.AparecidoSounds;
import org.astral.leyenda.aparecido.util.ServerScheduler;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Sucesos raros incluidos en el mod. */
public final class BuiltinOmens {

	private static final String BAT_TAG = AparecidoOmens.TEMPORARY_TAG;
	private static final double PARTICLE_RANGE = 128.0;

	private BuiltinOmens() {
	}

	public static @NotNull List<Omen> create() {
		return List.of(
				new SimpleOmen("campana_lejana", BuiltinOmens::campana),
				new SimpleOmen("pasos", BuiltinOmens::pasos),
				new SimpleOmen("puertas", BuiltinOmens::puertas),
				new SimpleOmen("silencio", BuiltinOmens::silencio),
				new SimpleOmen("aullidos", BuiltinOmens::aullidos),
				new SimpleOmen("murcielagos", BuiltinOmens::murcielagos),
				new SimpleOmen("niebla", BuiltinOmens::niebla),
				new SimpleOmen("animales_inquietos", BuiltinOmens::animales),
				new SimpleOmen("luz_que_tiembla", BuiltinOmens::luz));
	}

	/** Punto lejano a distance bloques de la posicion del jugador, en una direccion al azar. */
	private static @NotNull Vec3 farPoint(@NotNull ServerPlayer player, @NotNull RandomSource random, double distance) {
		double angle = random.nextDouble() * Math.PI * 2.0;
		return new Vec3(player.getX() + Math.cos(angle) * distance, player.getY(), player.getZ() + Math.sin(angle) * distance);
	}

	private static @NotNull Vec3 flatLook(@NotNull ServerPlayer player) {
		Vec3 look = player.getLookAngle();
		Vec3 flat = new Vec3(look.x, 0.0, look.z);
		return flat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
	}

	private static boolean alive(@NotNull ServerPlayer player) {
		return !player.isRemoved() && !player.hasDisconnected();
	}

	private static void campana(@NotNull OmenContext ctx) {
		for (ServerPlayer player : ctx.players()) {
			Vec3 at = farPoint(player, ctx.random(), 30.0 + ctx.random().nextDouble() * 10.0);
			ctx.level().playSound(null, at.x, at.y, at.z, AparecidoSounds.APARECIDO_CAMPANA, SoundSource.AMBIENT,
					4.0F, 0.7F);
		}
	}

	private static void pasos(@NotNull OmenContext ctx) {
		int steps = 4 + ctx.random().nextInt(3);
		for (ServerPlayer player : ctx.players()) {
			for (int i = 0; i < steps; i++) {
				ServerScheduler.schedule(1 + i * 8, () -> {
					if (!alive(player)) {
						return;
					}
					ServerLevel level = ctx.level();
					if (player.level() != level) {
						return;
					}
					double distance = 4.0 + ctx.random().nextDouble() * 2.0;
					Vec3 at = player.position().subtract(flatLook(player).scale(distance));
					BlockPos below = BlockPos.containing(at.x, at.y - 0.5, at.z);
					BlockState ground = level.getBlockState(below);
					SoundEvent sound = ground.isAir() ? AparecidoSounds.APARECIDO_PASOS
							: ground.getSoundType().getStepSound();
					level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, 0.9F, 0.75F);
				});
			}
		}
	}

	private static void puertas(@NotNull OmenContext ctx) {
		ServerLevel level = ctx.level();
		for (ServerPlayer player : ctx.players()) {
			List<BlockPos> found = new ArrayList<>();
			BlockPos origin = player.blockPosition();
			for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-12, -4, -12), origin.offset(12, 4, 12))) {
				if (pos.distSqr(origin) > 144) {
					continue;
				}
				BlockState state = level.getBlockState(pos);
				if (state.is(BlockTags.DOORS) && state.getBlock() instanceof DoorBlock door
						&& door.type().canOpenByHand() && !door.isOpen(state)
						&& state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
					found.add(pos.immutable());
				}
			}
			Collections.shuffle(found, new java.util.Random(ctx.random().nextLong()));
			for (BlockPos pos : found.subList(0, Math.min(3, found.size()))) {
				BlockState state = level.getBlockState(pos);
				if (state.getBlock() instanceof DoorBlock door) {
					door.setOpen(null, level, state, pos, true);
					int delay = 40 + ctx.random().nextInt(41);
					ServerScheduler.schedule(delay, () -> restoreDoor(level, pos, door));
				}
			}
		}
	}

	private static void restoreDoor(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull DoorBlock door) {
		BlockState now = level.getBlockState(pos);
		if (now.is(door) && door.isOpen(now) && level.isLoaded(pos)) {
			door.setOpen(null, level, now, pos, false);
		}
	}

	private static void silencio(@NotNull OmenContext ctx) {
		for (ServerPlayer player : ctx.players()) {
			player.connection.send(new ClientboundStopSoundPacket(null, null));
		}
		ServerPlayer chosen = ctx.players().get(ctx.random().nextInt(ctx.players().size()));
		ServerScheduler.schedule(40, () -> {
			if (alive(chosen)) {
				chosen.playNotifySound(AparecidoSounds.APARECIDO_SUSURRO, SoundSource.AMBIENT, 0.5F, 0.8F);
			}
		});
	}

	private static void aullidos(@NotNull OmenContext ctx) {
		int howls = 2 + ctx.random().nextInt(2);
		int delay = 1;
		for (int i = 0; i < howls; i++) {
			ServerScheduler.schedule(delay, () -> {
				for (ServerPlayer player : ctx.players()) {
					if (!alive(player) || player.level() != ctx.level()) {
						continue;
					}
					Vec3 at = farPoint(player, ctx.random(), 35.0 + ctx.random().nextDouble() * 15.0);
					ctx.level().playSound(null, at.x, at.y, at.z, SoundEvents.WOLF_HOWL, SoundSource.AMBIENT, 3.0F,
							0.55F + ctx.random().nextFloat() * 0.15F);
				}
			});
			delay += 20 + ctx.random().nextInt(21);
		}
	}

	private static void murcielagos(@NotNull OmenContext ctx) {
		ServerLevel level = ctx.level();
		ServerPlayer player = ctx.players().get(ctx.random().nextInt(ctx.players().size()));
		Vec3 dir = flatLook(player);
		Vec3 spot = player.getEyePosition().add(dir.scale(10.0));
		Vec3 side = new Vec3(-dir.z, 0.0, dir.x);
		Vec3 flight = side.scale(ctx.random().nextBoolean() ? 1 : -1);
		List<Bat> bats = new ArrayList<>();
		int count = 4 + ctx.random().nextInt(3);
		for (int i = 0; i < count; i++) {
			Bat bat = EntityType.BAT.create(level);
			if (bat == null) {
				continue;
			}
			bat.moveTo(spot.x + ctx.random().nextGaussian(), spot.y + ctx.random().nextDouble() * 2.0 - 1.0,
					spot.z + ctx.random().nextGaussian(), 0.0F, 0.0F);
			bat.addTag(BAT_TAG);
			bat.setResting(false);
			bat.setDeltaMovement(flight.scale(0.35).add(0.0, 0.1, 0.0));
			if (level.addFreshEntity(bat)) {
				bats.add(bat);
			}
		}
		int life = 60 + ctx.random().nextInt(21);
		for (int t = 4; t < life; t += 4) {
			ServerScheduler.schedule(t, () -> bats.forEach(bat -> {
				if (!bat.isRemoved()) {
					bat.setResting(false);
					bat.setDeltaMovement(bat.getDeltaMovement().add(flight.scale(0.08)));
				}
			}));
		}
		ServerScheduler.schedule(life, () -> bats.forEach(bat -> {
			if (!bat.isRemoved()) {
				bat.discard();
			}
		}));
	}

	private static void niebla(@NotNull OmenContext ctx) {
		for (int t = 1; t <= 200; t += 20) {
			ServerScheduler.schedule(t, () -> {
				for (ServerPlayer player : ctx.players()) {
					if (!alive(player) || player.level() != ctx.level()) {
						continue;
					}
					for (int i = 0; i < 6; i++) {
						double angle = ctx.random().nextDouble() * Math.PI * 2.0;
						double dist = 3.0 + ctx.random().nextDouble() * 12.0;
						double x = player.getX() + Math.cos(angle) * dist;
						double z = player.getZ() + Math.sin(angle) * dist;
						forced(ctx.players(), ctx.level(), AparecidoParticles.NIEBLA, x, player.getY() + 0.1, z, 8, 1.0, 0.05, 1.0, 0.01);
					}
				}
			});
		}
	}

	// Envia particulas a los espectadores cercanos.
	@SuppressWarnings("SameParameterValue")
	private static <T extends ParticleOptions> void forced(@NotNull List<ServerPlayer> viewers, @NotNull ServerLevel level,
			@NotNull T options, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
		for (ServerPlayer viewer : viewers) {
			if (alive(viewer) && viewer.level() == level && viewer.distanceToSqr(x, y, z) < PARTICLE_RANGE * PARTICLE_RANGE) {
				level.sendParticles(viewer, options, true, x, y, z, count, dx, dy, dz, speed);
			}
		}
	}

	private static void animales(@NotNull OmenContext ctx) {
		ServerLevel level = ctx.level();
		double r = ctx.radius();
		AABB area = new AABB(ctx.center()).inflate(r);
		for (Animal animal : level.getEntitiesOfClass(Animal.class, area)) {
			ServerPlayer nearest = null;
			double best = Double.MAX_VALUE;
			for (ServerPlayer player : ctx.players()) {
				double d = player.distanceToSqr(animal);
				if (d < best) {
					best = d;
					nearest = player;
				}
			}
			if (nearest == null) {
				continue;
			}
			ServerPlayer target = nearest;
			animal.getNavigation().stop();
			for (int t = 1; t < 60; t += 5) {
				ServerScheduler.schedule(t, () -> {
					if (!animal.isRemoved() && alive(target)) {
						animal.getNavigation().stop();
						animal.getLookControl().setLookAt(target, 30.0F, 30.0F);
					}
				});
			}
			ServerScheduler.schedule(60, () -> {
				if (animal.isRemoved() || !alive(target)) {
					return;
				}
				Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(animal, 16, 7, target.position());
				if (away != null) {
					animal.getNavigation().moveTo(away.x, away.y, away.z, 1.4);
				}
			});
		}
	}

	private static void luz(@NotNull OmenContext ctx) {
		for (ServerPlayer player : ctx.players()) {
			player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false, false));
			ServerScheduler.schedule(70, () -> {
				if (alive(player)) {
					player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false, false));
				}
			});
		}
	}
}
