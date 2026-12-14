package org.astral.leyenda.aparecido.entity.mode;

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
import org.astral.leyenda.aparecido.entity.AparecidoEntity;
import org.astral.leyenda.aparecido.registry.AparecidoSounds;
import org.astral.leyenda.aparecido.spawn.SpawnFinder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** El encuentro completo: atrae, espera, se revela, y a veces ataca o se teletransporta. */
public final class Encounter extends LegendMode {

	/** Ticks del revelado antes de moverse. */
	private static final int REVEAL_TICKS = 50;
	private static final int REVEALED_MAX_TICKS = 20 * 45;
	private static final int LURE_MAX_TICKS = 20 * 50;

	@Override
	public void tick(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target,
			AparecidoEntity.@NotNull Phase phase) {
		switch (phase) {
			case LURING -> tickLure(spirit, target);
			case WAITING -> tickWait(spirit, target);
			case UNVEILED -> tickRevealed(spirit, level, target);
			default -> {
			}
		}
	}

	/** Pelea si la golpean: se revela y escapa al bajar de escapeAtHealth. */
	@Override
	public @NotNull Reaction onHit() {
		return Reaction.FIGHTING;
	}

	/** Acecho: atrae si la miran un rato; si no, parpadea a un punto mas cerca. */
	@Override
	protected void watch(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @NotNull Player target,
			double distance, boolean watched) {
		LegendState modeState = spirit.modeState();
		if (watched) {
			if (++modeState.lookedAtTicks > 40) {
				spirit.setPhase(AparecidoEntity.Phase.LURING);
				return;
			}
		} else {
			modeState.lookedAtTicks = Math.max(0, modeState.lookedAtTicks - 1);
			// Parpadea a un punto mas cerca si nadie la mira
			if (--modeState.blinkCooldown <= 0) {
				modeState.blinkCooldown = 160 + spirit.getRandom().nextInt(140);
				double closer = Math.max(28.0, distance - 6.0);
				if (target instanceof ServerPlayer viewer) {
					SpawnFinder.find(level, spirit.getType(), new SpawnFinder.Query(List.of(viewer), viewer.position(), null,
									closer - 4, closer + 4, null, true, false, 10))
							.ifPresent(spot -> spirit.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5));
				}
			}
		}
		if (distance < 20.0) {
			spirit.setPhase(AparecidoEntity.Phase.WAITING);
		}
	}

	private void tickLure(@NotNull AparecidoEntity spirit, @Nullable Player target) {
		if (target == null) {
			return;
		}
		double distance = spirit.distanceTo(target);
		if (distance < 14.0) {
			spirit.setPhase(AparecidoEntity.Phase.WAITING);
			return;
		}
		if (distance > 72.0) {
			spirit.dismiss();
			return;
		}
		if (spirit.phaseTicks() > LURE_MAX_TICKS) {
			spirit.dismiss();
			return;
		}
		if (spirit.phaseTicks() % 40 == 1 || spirit.getNavigation().isDone()) {
			Vec3 away = spirit.position().subtract(target.position()).multiply(1, 0, 1);
			if (away.lengthSqr() < 1.0E-4) {
				away = new Vec3(1, 0, 0);
			}
			Vec3 goal = spirit.position().add(away.normalize().scale(10.0));
			spirit.getNavigation().moveTo(goal.x, goal.y, goal.z, 0.6);
		}
	}

	private void tickWait(@NotNull AparecidoEntity spirit, @Nullable Player target) {
		spirit.getNavigation().stop();
		if (target == null) {
			return;
		}
		int phaseTicks = spirit.phaseTicks();
		if (phaseTicks == 1) {
			// Se detiene de espaldas y gira la cabeza.
			float away = (float) (Mth.atan2(spirit.getZ() - target.getZ(), spirit.getX() - target.getX()) * Mth.RAD_TO_DEG) - 90.0F;
			spirit.setYRot(away);
			spirit.setYBodyRot(away);
			spirit.setYHeadRot(away);
			spirit.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.LOOK_BACK);
			spirit.level().playSound(null, spirit.getX(), spirit.getY(), spirit.getZ(), AparecidoSounds.APARECIDO_LAUGH, SoundSource.HOSTILE, 0.8F, 0.8F);
		} else if (phaseTicks > 40) {
			spirit.getLookControl().setLookAt(target, 6.0F, 6.0F);
		}
		double distance = spirit.distanceTo(target);
		if (distance < 5.0 || (phaseTicks > 160 && distance < 12.0)) {
			spirit.setPhase(AparecidoEntity.Phase.UNVEILED);
		} else if (distance > 28.0) {
			spirit.setPhase(AparecidoEntity.Phase.LURING);
		}
	}

	private void tickRevealed(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @Nullable Player target) {
		LegendState modeState = spirit.modeState();
		if (spirit.phaseTicks() > REVEALED_MAX_TICKS) {
			spirit.dismiss();
			return;
		}
		if (target == null) {
			return;
		}
		if (spirit.distanceTo(target) > LegendActions.ESCAPE_DISTANCE) {
			spirit.dismiss();
			return;
		}
		spirit.getLookControl().setLookAt(target, 30.0F, 30.0F);
		if (spirit.phaseTicks() < REVEAL_TICKS) {
			spirit.getNavigation().stop();
			return;
		}

		if (modeState.pendingAttack >= 0 && --modeState.pendingAttack < 0 && spirit.distanceTo(target) < 3.5) {
			target.hurt(spirit.damageSources().mobAttack(spirit), (float) spirit.getAttributeValue(Attributes.ATTACK_DAMAGE));
			target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0), spirit);
		}
		if (modeState.pendingTeleport >= 0 && --modeState.pendingTeleport < 0) {
			appearBehind(spirit, level, target);
		}
		if (modeState.pendingAttack >= 0 || modeState.pendingTeleport >= 0) {
			return;
		}

		double distance = spirit.distanceTo(target);
		if (--modeState.actionCooldown <= 0) {
			modeState.actionCooldown = 50 + spirit.getRandom().nextInt(40);
			if (distance < 3.2) {
				spirit.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.ATTACK);
				level.playSound(null, spirit.getX(), spirit.getY(), spirit.getZ(), AparecidoSounds.APARECIDO_ATTACK, SoundSource.HOSTILE, 1.0F, 1.0F);
				modeState.pendingAttack = 10;
				return;
			}
			if (distance > 5.0 && distance < 16.0 && spirit.getRandom().nextFloat() < 0.35F) {
				spirit.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.TELEPORT_OUT);
				modeState.pendingTeleport = 16;
				spirit.getNavigation().stop();
				return;
			}
			if (spirit.getRandom().nextFloat() < 0.2F) {
				spirit.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.SCREAM);
				level.playSound(null, spirit.blockPosition(), AparecidoSounds.APARECIDO_SCREAM, SoundSource.HOSTILE, 0.5F, 0.55F);
			}
		}
		// Desliza hacia el jugador.
		if (modeState.routedTo == null || spirit.phaseTicks() % 4 == 1
				|| modeState.routedTo.distanceToSqr(target.position()) > 1.0) {
			modeState.routedTo = target.position();
			spirit.getNavigation().moveTo(target, 0.85);
		}
	}

	/** Aparece a la espalda del jugador. */
	private void appearBehind(@NotNull AparecidoEntity spirit, @NotNull ServerLevel level, @NotNull Player target) {
		Vec3 back = target.getViewVector(1.0F).multiply(-1, 0, -1);
		if (back.lengthSqr() < 1.0E-4) {
			back = new Vec3(0, 0, 1);
		}
		Vec3 spot = target.position().add(back.normalize().scale(3.0 + spirit.getRandom().nextDouble() * 2.0));
		BlockPos pos = SpawnFinder.groundAt(level, BlockPos.containing(spot), spirit.getType(), 4);
		if (pos != null) {
			spirit.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		}
		spirit.triggerAnim(AparecidoEntity.ACTIONS, AparecidoEntity.TELEPORT_IN);
	}
}
