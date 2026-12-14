package org.astral.leyenda.aparecido.entidad.modo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.astral.leyenda.aparecido.entidad.AparecidoEntity;
import org.astral.leyenda.aparecido.registro.AparecidoSounds;
import org.astral.leyenda.aparecido.aparicion.SpawnFinder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** El encuentro completo: atrae, espera, se revela, y a veces ataca o se teletransporta. */
public final class Encuentro extends ModoLeyenda {

	/** Ticks del revelado antes de moverse. */
	private static final int REVEAL_TICKS = 50;
	private static final int REVEALED_MAX_TICKS = 20 * 45;
	private static final int LURE_MAX_TICKS = 20 * 50;

	@Override
	public void tick(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target,
			AparecidoEntity.@NotNull Phase phase) {
		switch (phase) {
			case ATRAE -> tickLure(ente, target);
			case ESPERA -> tickWait(ente, target);
			case REVELADA -> tickRevealed(ente, level, target);
			default -> {
			}
		}
	}

	/** Pelea si la golpean: se revela y escapa al bajar de escapeAtHealth. */
	@Override
	public @NotNull Reaccion alGolpe() {
		return Reaccion.PELEA;
	}

	/** Acecho: atrae si la miran un rato; si no, parpadea a un punto mas cerca. */
	@Override
	protected void vigilar(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched) {
		EstadoLeyenda estado = ente.estado();
		if (watched) {
			if (++estado.lookedAtTicks > 40) {
				ente.setPhase(AparecidoEntity.Phase.ATRAE);
				return;
			}
		} else {
			estado.lookedAtTicks = Math.max(0, estado.lookedAtTicks - 1);
			// Parpadea a un punto mas cerca si nadie la mira
			if (--estado.blinkCooldown <= 0) {
				estado.blinkCooldown = 160 + ente.getRandom().nextInt(140);
				double closer = Math.max(28.0, distance - 6.0);
				if (target instanceof ServerPlayer viewer) {
					SpawnFinder.find(level, ente.getType(), new SpawnFinder.Query(List.of(viewer), viewer.position(), null,
									closer - 4, closer + 4, null, true, false, 10))
							.ifPresent(spot -> ente.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5));
				}
			}
		}
		if (distance < 20.0) {
			ente.setPhase(AparecidoEntity.Phase.ESPERA);
		}
	}

	private void tickLure(@NotNull AparecidoEntity ente, @Nullable Player target) {
		if (target == null) {
			return;
		}
		double distance = ente.distanceTo(target);
		if (distance < 14.0) {
			ente.setPhase(AparecidoEntity.Phase.ESPERA);
			return;
		}
		if (distance > 72.0) {
			ente.dismiss();
			return;
		}
		if (ente.phaseTicks() > LURE_MAX_TICKS) {
			ente.dismiss();
			return;
		}
		if (ente.phaseTicks() % 40 == 1 || ente.getNavigation().isDone()) {
			Vec3 away = ente.position().subtract(target.position()).multiply(1, 0, 1);
			if (away.lengthSqr() < 1.0E-4) {
				away = new Vec3(1, 0, 0);
			}
			Vec3 goal = ente.position().add(away.normalize().scale(10.0));
			ente.getNavigation().moveTo(goal.x, goal.y, goal.z, 0.6);
		}
	}

	private void tickWait(@NotNull AparecidoEntity ente, @Nullable Player target) {
		ente.getNavigation().stop();
		if (target == null) {
			return;
		}
		int phaseTicks = ente.phaseTicks();
		if (phaseTicks == 1) {
			// Se detiene de espaldas y gira la cabeza.
			float away = (float) (Mth.atan2(ente.getZ() - target.getZ(), ente.getX() - target.getX()) * Mth.RAD_TO_DEG) - 90.0F;
			ente.setYRot(away);
			ente.setYBodyRot(away);
			ente.setYHeadRot(away);
			ente.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.LOOK_BACK);
			ente.level().playSound(null, ente.getX(), ente.getY(), ente.getZ(), AparecidoSounds.APARECIDO_RISA, SoundSource.HOSTILE, 0.8F, 0.8F);
		} else if (phaseTicks > 40) {
			ente.getLookControl().setLookAt(target, 6.0F, 6.0F);
		}
		double distance = ente.distanceTo(target);
		if (distance < 5.0 || (phaseTicks > 160 && distance < 12.0)) {
			ente.setPhase(AparecidoEntity.Phase.REVELADA);
		} else if (distance > 28.0) {
			ente.setPhase(AparecidoEntity.Phase.ATRAE);
		}
	}

	private void tickRevealed(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @Nullable Player target) {
		EstadoLeyenda estado = ente.estado();
		if (ente.phaseTicks() > REVEALED_MAX_TICKS) {
			ente.dismiss();
			return;
		}
		if (target == null) {
			return;
		}
		if (ente.distanceTo(target) > AccionesLeyenda.ESCAPE_DISTANCE) {
			ente.dismiss();
			return;
		}
		ente.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (ente.phaseTicks() < REVEAL_TICKS) {
			ente.getNavigation().stop();
			return;
		}

		if (estado.pendingAttack >= 0 && --estado.pendingAttack < 0 && ente.distanceTo(target) < 3.5) {
			target.hurt(ente.damageSources().mobAttack(ente), (float) ente.getAttributeValue(Attributes.ATTACK_DAMAGE));
			target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0), ente);
		}
		if (estado.pendingTeleport >= 0 && --estado.pendingTeleport < 0) {
			appearBehind(ente, level, target);
		}
		if (estado.pendingAttack >= 0 || estado.pendingTeleport >= 0) {
			return;
		}

		double distance = ente.distanceTo(target);
		if (--estado.actionCooldown <= 0) {
			estado.actionCooldown = 50 + ente.getRandom().nextInt(40);
			if (distance < 3.2) {
				ente.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.ATTACK);
				level.playSound(null, ente.getX(), ente.getY(), ente.getZ(), AparecidoSounds.APARECIDO_ATAQUE, SoundSource.HOSTILE, 1.0F, 1.0F);
				estado.pendingAttack = 10;
				return;
			}
			if (distance > 5.0 && distance < 16.0 && ente.getRandom().nextFloat() < 0.35F) {
				ente.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.TELEPORT_OUT);
				estado.pendingTeleport = 16;
				ente.getNavigation().stop();
				return;
			}
			if (ente.getRandom().nextFloat() < 0.2F) {
				ente.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.SCREAM);
				level.playSound(null, ente.blockPosition(), AparecidoSounds.APARECIDO_GRITO, SoundSource.HOSTILE, 0.5F, 0.55F);
			}
		}
		// Desliza hacia el jugador.
		if (estado.routedTo == null || ente.phaseTicks() % 4 == 1
				|| estado.routedTo.distanceToSqr(target.position()) > 1.0) {
			estado.routedTo = target.position();
			ente.getNavigation().moveTo(target, 0.85);
		}
	}

	/** Aparece a la espalda del jugador. */
	private void appearBehind(@NotNull AparecidoEntity ente, @NotNull ServerLevel level, @NotNull Player target) {
		Vec3 back = target.getViewVector(1.0F).multiply(-1, 0, -1);
		if (back.lengthSqr() < 1.0E-4) {
			back = new Vec3(0, 0, 1);
		}
		Vec3 spot = target.position().add(back.normalize().scale(3.0 + ente.getRandom().nextDouble() * 2.0));
		BlockPos pos = SpawnFinder.groundAt(level, BlockPos.containing(spot), ente.getType(), 4);
		if (pos != null) {
			ente.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		}
		ente.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.TELEPORT_IN);
	}
}
