package org.astral.leyenda.aparecido.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.astral.leyenda.aparecido.spawn.AparecidoSpawner;
import org.astral.leyenda.aparecido.spawn.SpawnFinder;
import org.astral.leyenda.aparecido.config.AparecidoConfig;
import org.astral.leyenda.aparecido.entity.mode.Sighting;
import org.astral.leyenda.aparecido.entity.mode.Corruption;
import org.astral.leyenda.aparecido.entity.mode.Encounter;
import org.astral.leyenda.aparecido.entity.mode.LegendState;
import org.astral.leyenda.aparecido.entity.mode.Glitch;
import org.astral.leyenda.aparecido.entity.mode.LegendMode;
import org.astral.leyenda.aparecido.registry.AparecidoEntityTypes;
import org.astral.leyenda.aparecido.registry.AparecidoSounds;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import static org.astral.leyenda.aparecido.entity.mode.LegendActions.DARK_DUST;
import static org.astral.leyenda.aparecido.entity.mode.LegendActions.particles;

/** Entidad de la leyenda: una aparicion con fases y modos. Lo propio de cada modo va en entidad/modo/. */
public class AparecidoEntity extends PathfinderMob implements GeoEntity {

	/** Fases. OMEN, STALKING y FLEEING son comunes; las demas son de algun modo. Las nuevas van al final. */
	public enum Phase {
		/** Invisible: presagio antes de formarse. */
		OMEN,
		/** Quieta, mirando al jugador. */
		STALKING,
		/** Encuentro: se aleja para que la sigan. */
		LURING,
		/** Encuentro: espera de espaldas. */
		WAITING,
		/** Encuentro: se revela y pelea. */
		UNVEILED,
		/** Se desvanece. */
		FLEEING,
		/** Corrupcion: corre hacia el jugador. */
		RUNNING,
		/** Corrupcion: delante de la cara, pantalla corrompida. */
		CORRUPTION,
		/** Glitch: parpadea alrededor del jugador. */
		BLINKING;

		private static final Phase[] VALUES = values();

		@NotNull
		static Phase of(int index) {
			return VALUES[Mth.clamp(index, 0, VALUES.length - 1)];
		}
	}

	/** Modos de aparicion: /leyenda aparecido <modo> y NBT Modo de /summon. Los nuevos van al final. */
	public enum Mode {
		/** Se deja ver a lo lejos y se va. */
		SIGHTING("avistamiento", new Sighting()),
		/** El encuentro completo: atrae, espera, se revela y pelea. */
		ENCOUNTER("encuentro", new Encounter()),
		/** Corre hacia el jugador y corrompe la pantalla. Sin dano. */
		CORRUPTION("corrupcion", new Corruption()),
		/** Parpadea alrededor del jugador con fallos de pantalla. Sin dano. */
		GLITCH("glitch", new Glitch());

		private final String id;
		private final LegendMode behavior;

		Mode(@NotNull String id, @NotNull LegendMode behavior) {
			this.id = id;
			this.behavior = behavior;
		}

		public @NotNull String id() {
			return id;
		}

		/** Lo propio de este modo (aparicion, presagio, acecho y sus fases). */
		public @NotNull LegendMode behavior() {
			return behavior;
		}

		private static final Mode[] VALUES = values();

		@NotNull
		static Mode of(int index) {
			return VALUES[Mth.clamp(index, 0, VALUES.length - 1)];
		}

		public static @NotNull Optional<Mode> byId(@Nullable String id) {
			for (Mode mode : VALUES) {
				if (mode.id.equalsIgnoreCase(id == null ? "" : id.trim())) {
					return Optional.of(mode);
				}
			}
			return Optional.empty();
		}
	}

	private static final EntityDataAccessor<Integer> DATA_PHASE =
			SynchedEntityData.defineId(AparecidoEntity.class, EntityDataSerializers.INT);

	/** Modo actual, sincronizado con el cliente. */
	private static final EntityDataAccessor<Integer> DATA_MODE =
			SynchedEntityData.defineId(AparecidoEntity.class, EntityDataSerializers.INT);

	/** Motas palidas alrededor mientras acecha. */
	private static final DustParticleOptions SPECKS = new DustParticleOptions(new Vector3f(0.75F, 0.78F, 0.85F), 0.7F);

	/** Animaciones del modelo (assets/aparecido/animations/entity/aparecido.animation.json). */
	private static final String ANIM = "animation.aparecido.";
	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(ANIM + "idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop(ANIM + "walk");
	private static final RawAnimation REVEAL = RawAnimation.begin().thenPlayAndHold(ANIM + "reveal");
	private static final RawAnimation VANISH = RawAnimation.begin().thenPlayAndHold(ANIM + "vanish");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop(ANIM + "run");
	private static final RawAnimation CORRUPT = RawAnimation.begin().thenLoop(ANIM + "corrupcion");

	/** Animaciones disparables (controlador acciones). */
	public static final String ACTIONS = "acciones";
	public static final String LOOK_BACK = "look_back";
	public static final String ATTACK = "attack";
	public static final String SCREAM = "scream";
	public static final String TELEPORT_OUT = "teleport_out";
	public static final String TELEPORT_IN = "teleport_in";
	public static final String HEAD_TILT = "glitch_cabeza";
	public static final String HEAD_TURN = "glitch_cabeza_giro";

	/** Ticks hasta borrar la entidad al desvanecerse. */
	private static final int VANISH_TICKS = 40;
	private static final double SIGHTING_MIN_DISTANCE = 24.0;

	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final ServerBossEvent bossBar = (ServerBossEvent) new ServerBossEvent(
			Component.translatable("entity.aparecido.aparecido"),
			BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10)
			.setDarkenScreen(true)
			.setCreateWorldFog(true);

	@Nullable
	private UUID targetId;
	private int phaseTicks;
	private int lifeTicks;
	private int noTargetTicks;
	/** Variantes: segundos propios y si es mortal. */
	private int customSeconds;
	private boolean mortal;
	/** Vida fijada por NBT, variante o config. */
	private boolean lifeSet;
	/** Aparicion natural: se va al amanecer. */
	private boolean natural;
	/** Distancia minima de avistamiento. */
	private double sightingMinDistance = SIGHTING_MIN_DISTANCE;
	private final LegendState modeState = new LegendState();

	public AparecidoEntity(@NotNull EntityType<? extends AparecidoEntity> type, @NotNull Level level) {
		super(type, level);
		this.xpReward = 0;
		this.setPersistenceRequired();
		this.setInvisible(true);
	}

	@NotNull
	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 120.0)
				.add(Attributes.MOVEMENT_SPEED, 0.26)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
				.add(Attributes.FOLLOW_RANGE, 96.0)
				.add(Attributes.ATTACK_DAMAGE, 4.0);
	}

	/** El jugador al que se le aparece (si no hay, elige al mas cercano). */
	public void setHaunted(@Nullable Player player) {
		this.targetId = player == null ? null : player.getUUID();
	}

	/** Si es el jugador al que se le aparece. */
	public boolean isTarget(@NotNull Player player) {
		return player.getUUID().equals(this.targetId);
	}

	public @NotNull LegendState modeState() {
		return modeState;
	}

	public int phaseTicks() {
		return phaseTicks;
	}

	public double sightingMinDistance() {
		return sightingMinDistance;
	}

	public void setMode(@NotNull Mode mode) {
		this.entityData.set(DATA_MODE, mode.ordinal());
	}

	@NotNull
	public Mode mode() {
		return Mode.of(this.entityData.get(DATA_MODE));
	}

	/** Aplica una variante: debil, fugaz o normal. */
	public void applyVariant(@Nullable String variant) {
		String name = variant == null ? "" : variant.trim().toLowerCase(Locale.ROOT);
		switch (name) {
			case "debil" -> applyVariantValues(20.0, 60, true);
			case "fugaz" -> applyVariantValues(AparecidoConfig.get().bossHealth, 20, false);
			case "normal" -> applyVariantValues(AparecidoConfig.get().bossHealth, 0, false);
			default -> {
			}
		}
	}

	private void applyVariantValues(double life, int seconds, boolean mortal) {
		setMaxLife(life);
		this.customSeconds = seconds;
		this.mortal = mortal;
	}

	private void setMaxLife(double life) {
		this.lifeSet = true;
		AttributeInstance attribute = getAttribute(Attributes.MAX_HEALTH);
		if (attribute != null) {
			attribute.setBaseValue(Mth.clamp(life, 1.0, 1024.0));
			setHealth(getMaxHealth());
		}
	}

	/** Si aparecio sola, se desvanece al amanecer. */
	public void setNatural(boolean natural) {
		this.natural = natural;
	}

	public void setSightingMinDistance(double distance) {
		this.sightingMinDistance = distance;
	}

	/** Crea la leyenda cerca de target, en un punto visible, segun su modo. Null si no hay lugar. */
	public static @Nullable AparecidoEntity appear(@NotNull ServerPlayer target, @NotNull Mode mode, boolean natural,
			@Nullable BoundingBox area) {
		LegendMode behavior = mode.behavior();
		ServerLevel level = target.serverLevel();
		double minDist = behavior.minDistance(natural);
		double maxDist = behavior.maxDistance(natural);
		Vec3 direction = behavior.ahead(natural) ? target.getViewVector(1.0F) : null;
		List<ServerPlayer> audience = AparecidoSpawner.audience(target);
		List<SpawnFinder.Query> queries = new ArrayList<>();
		if (area != null) {
			queries.add(new SpawnFinder.Query(audience, target.position(), direction, minDist, maxDist, area,
					behavior.inSight(), behavior.nearHomes(), 48));
		}
		queries.add(new SpawnFinder.Query(audience, target.position(), direction, minDist, maxDist, null,
				behavior.inSight(), behavior.nearHomes(), 48));
		// Ultimo intento: sin exigir que se vea.
		queries.add(new SpawnFinder.Query(audience, target.position(), direction, minDist, maxDist, null,
				false, true, 32));
		Optional<BlockPos> spot = Optional.empty();
		for (SpawnFinder.Query query : queries) {
			spot = SpawnFinder.find(level, AparecidoEntityTypes.APARECIDO, query);
			if (spot.isPresent()) {
				break;
			}
		}
		if (spot.isEmpty()) {
			return null;
		}
		BlockPos pos = spot.get();
		AparecidoEntity spirit = new AparecidoEntity(AparecidoEntityTypes.APARECIDO, level);
		double x = pos.getX() + 0.5;
		double z = pos.getZ() + 0.5;
		float yaw = (float) (Mth.atan2(target.getZ() - z, target.getX() - x) * Mth.RAD_TO_DEG) - 90.0F;
		spirit.moveTo(x, pos.getY(), z, yaw, 0.0F);
		spirit.setYHeadRot(yaw);
		spirit.setYBodyRot(yaw);
		spirit.setHaunted(target);
		spirit.setMode(mode);
		spirit.setNatural(natural);
		spirit.setSightingMinDistance(Math.min(SIGHTING_MIN_DISTANCE, Math.sqrt(target.distanceToSqr(x, pos.getY(), z)) * 0.6));
		level.addFreshEntity(spirit);
		return spirit;
	}

	@NotNull
	public Phase phase() {
		return Phase.of(this.entityData.get(DATA_PHASE));
	}

	/** Hace que se desvanezca. */
	public void dismiss() {
		if (phase() == Phase.OMEN) {
			discard();
		} else if (phase() != Phase.FLEEING) {
			setPhase(Phase.FLEEING);
		}
	}

	@Override
	protected void defineSynchedData(@NotNull SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_PHASE, Phase.OMEN.ordinal());
		builder.define(DATA_MODE, Mode.ENCOUNTER.ordinal());
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		ServerLevel level = (ServerLevel) this.level();
		if (!lifeSet) {
			setMaxLife(AparecidoConfig.get().bossHealth);
		}
		phaseTicks++;
		lifeTicks++;

		Player target = resolveTarget(level);
		if (target == null) {
			if (++noTargetTicks > 100) {
				dismiss();
			}
		} else {
			noTargetTicks = 0;
		}

		if (phase() != Phase.FLEEING) {
			int seconds = customSeconds > 0 ? customSeconds : AparecidoConfig.get().maxSeconds;
			if ((natural && level.isDay()) || lifeTicks > seconds * 20) {
				dismiss();
			}
		}

		if (isRemoved()) {
			return;
		}
		Phase phase = phase();
		LegendMode behavior = mode().behavior();
		switch (phase) {
			case OMEN -> {
				getNavigation().stop();
				behavior.presage(this, level, target);
			}
			case STALKING -> behavior.stalk(this, level, target);
			case FLEEING -> tickVanish(level);
			default -> behavior.tick(this, level, target, phase);
		}

		if ((phase == Phase.STALKING || phase == Phase.LURING || phase == Phase.WAITING) && this.tickCount % 8 == 0) {
			particles(level, SPECKS, getX(), getY() + 1.2, getZ(), 2, 0.35, 0.6, 0.35, 0.0);
			particles(level, DARK_DUST, getX(), getY() + 0.9, getZ(), 3, 0.6, 0.7, 0.6, 0.0);
			if (this.tickCount % 16 == 0) {
				particles(level, ParticleTypes.SMOKE, getX(), getY() + 0.3, getZ(), 2, 0.5, 0.2, 0.5, 0.01);
			}
		}
		updateBossBar(level);
	}

	public void form(@NotNull ServerLevel level) {
		setInvisible(false);
		mode().behavior().onForm(this, level);
	}

	private void tickVanish(ServerLevel level) {
		getNavigation().stop();
		if (phaseTicks % 4 == 0) {
			particles(level, ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.0, getZ(), 3, 0.3, 0.7, 0.3, 0.01);
		}
		if (phaseTicks >= VANISH_TICKS) {
			// Humo y almas al desvanecerse
			particles(level, ParticleTypes.SOUL, getX(), getY() + 1.0, getZ(), 12, 0.4, 0.8, 0.4, 0.02);
			particles(level, ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 30, 0.5, 0.9, 0.5, 0.02);
			discard();
		}
	}

	/** Si el modo es amable (sin musica de terror ni shader oscuro). */
	public boolean isFriendly() {
		return mode().behavior().isFriendly();
	}

	public void setPhase(@NotNull Phase phase) {
		Phase previous = phase();
		this.entityData.set(DATA_PHASE, phase.ordinal());
		phaseTicks = 0;
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		switch (phase) {
			case UNVEILED -> {
				modeState.onReveal();
				level.playSound(null, blockPosition(), AparecidoSounds.APARECIDO_REVEAL, SoundSource.HOSTILE, 1.0F, 1.0F);
				for (ServerPlayer player : level.getPlayers(p -> p.distanceToSqr(this) < 20 * 20 && !p.isSpectator())) {
					player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0), this);
					player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
				}
			}
			case RUNNING -> {
				modeState.onRun();
				level.playSound(null, getX(), getY(), getZ(), AparecidoSounds.APARECIDO_RUN, SoundSource.HOSTILE,
						1.6F, 1.0F);
			}
			case FLEEING -> {
				level.playSound(null, blockPosition(), AparecidoSounds.APARECIDO_VANISH, SoundSource.HOSTILE, 1.5F, 0.5F);
				if (previous == Phase.UNVEILED) {
					for (ServerPlayer player : level.getPlayers(p -> p.distanceToSqr(this) < 48 * 48)) {
						player.displayClientMessage(Component.translatable("aparecido.aparecido.escaped"), true);
					}
				}
			}
			default -> {
			}
		}
	}

	@Nullable
	private Player resolveTarget(ServerLevel level) {
		if (targetId != null) {
			Player player = level.getPlayerByUUID(targetId);
			if (player != null && player.isAlive() && !player.isSpectator() && player.distanceToSqr(this) < 128 * 128) {
				return player;
			}
		}
		Player nearest = level.getNearestPlayer(this, 64.0);
		if (nearest != null && !nearest.isSpectator()) {
			targetId = nearest.getUUID();
			return nearest;
		}
		return null;
	}

	public boolean isLookedAtBy(@NotNull Player player) {
		Vec3 view = player.getViewVector(1.0F).normalize();
		double dx = getX() - player.getX();
		double dy = getY(0.6) - player.getEyeY();
		double dz = getZ() - player.getZ();
		double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (distance < 1.0E-3) {
			return true;
		}
		double threshold = 1.0 - 0.06 / Math.max(1.0, distance / 16.0);
		double inverse = 1.0 / distance;
		double dot = view.x * (dx * inverse) + view.y * (dy * inverse) + view.z * (dz * inverse);
		return dot > threshold && player.hasLineOfSight(this);
	}

	@Override
	public boolean hurt(@NotNull DamageSource source, float amount) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurt(source, amount);
		}
		if (mortal) {
			return !this.level().isClientSide && phase() != Phase.OMEN && super.hurt(source, amount);
		}
		if (this.level().isClientSide || phase() == Phase.FLEEING || phase() == Phase.OMEN
				|| !(source.getEntity() instanceof Player)) {
			return false;
		}
		switch (mode().behavior().onHit()) {
			case IGNORING -> {
				return false;
			}
			case LEAVING -> {
				dismiss();
				return false;
			}
			case FIGHTING -> {
				if (phase() != Phase.UNVEILED) {
					setPhase(Phase.UNVEILED);
				}
				boolean hurt = super.hurt(source, Math.min(amount, getHealth() - 1.0F));
				if (getHealth() <= getMaxHealth() * (float) AparecidoConfig.get().escapeAtHealth) {
					dismiss();
				}
				return hurt;
			}
		}
		return false;
	}

	private void updateBossBar(ServerLevel level) {
		float progress = getHealth() / getMaxHealth();
		if (bossBar.getProgress() != progress) {
			bossBar.setProgress(progress);
		}
		boolean show = phase() == Phase.UNVEILED;
		if (this.tickCount % 10 != 0) {
			return;
		}
		if (!show && bossBar.getPlayers().isEmpty()) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			if (show && player.distanceToSqr(this) < 48 * 48) {
				bossBar.addPlayer(player);
			} else {
				bossBar.removePlayer(player);
			}
		}
	}

	@Override
	public void stopSeenByPlayer(@NotNull ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bossBar.removePlayer(player);
	}

	@Override
	public void remove(@NotNull RemovalReason reason) {
		bossBar.removeAllPlayers();
		super.remove(reason);
	}

	/** No se guarda con el mundo: las apariciones son pasajeras. */
	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	/** Muerte de la variante mortal: humo y almas, sin botin. */
	@Override
	protected void tickDeath() {
		if (this.level() instanceof ServerLevel level) {
			particles(level, ParticleTypes.SOUL, getX(), getY() + 1.0, getZ(), 14, 0.4, 0.8, 0.4, 0.02);
			particles(level, ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 30, 0.5, 0.9, 0.5, 0.02);
			level.playSound(null, blockPosition(), AparecidoSounds.APARECIDO_VANISH, SoundSource.HOSTILE, 1.2F, 0.7F);
		}
		discard();
	}

	@Override
	protected void dropAllDeathLoot(@NotNull ServerLevel level, @NotNull DamageSource source) {
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean isPickable() {
		return super.isPickable() && phase() != Phase.OMEN;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public void addAdditionalSaveData(@NotNull CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("Phase", phase().ordinal());
		tag.putString("Modo", mode().id());
		tag.putBoolean("Natural", natural);
		tag.putDouble("DistanciaMin", sightingMinDistance);
		tag.putDouble("Vida", getMaxHealth());
		tag.putInt("Segundos", customSeconds);
		tag.putBoolean("Mortal", mortal);
	}

	/** NBT de /summon: Modo, Variante, Vida, Segundos, Mortal, Natural, DistanciaMin. */
	@Override
	public void readAdditionalSaveData(@NotNull CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.entityData.set(DATA_PHASE, Phase.of(tag.getInt("Phase")).ordinal());
		if (tag.contains("Modo", Tag.TAG_STRING)) {
			setMode(Mode.byId(tag.getString("Modo")).orElse(Mode.ENCOUNTER));
		}
		natural = tag.getBoolean("Natural");
		if (tag.contains("DistanciaMin", Tag.TAG_ANY_NUMERIC)) {
			sightingMinDistance = tag.getDouble("DistanciaMin");
		}
		if (tag.contains("Variante", Tag.TAG_STRING)) {
			applyVariant(tag.getString("Variante"));
		}
		if (tag.contains("Vida", Tag.TAG_ANY_NUMERIC)) {
			setMaxLife(tag.getDouble("Vida"));
		}
		if (tag.contains("Segundos", Tag.TAG_ANY_NUMERIC)) {
			int seconds = tag.getInt("Segundos");
			customSeconds = seconds <= 0 ? 0 : Mth.clamp(seconds, 5, 3600);
		}
		if (tag.contains("Mortal", Tag.TAG_ANY_NUMERIC)) {
			mortal = tag.getBoolean("Mortal");
		}
	}

	@Override
	public void registerControllers(@NotNull AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<>(this, "cuerpo", 6, state -> switch (phase()) {
			case OMEN, STALKING, WAITING, BLINKING -> state.setAndContinue(IDLE);
			case LURING -> state.setAndContinue(state.isMoving() ? WALK : IDLE);
			case UNVEILED -> state.setAndContinue(REVEAL);
			case FLEEING -> state.setAndContinue(VANISH);
			case RUNNING -> state.setAndContinue(RUN);
			case CORRUPTION -> state.setAndContinue(CORRUPT);
		}));
		controllers.add(new AnimationController<>(this, ACTIONS, 2, state -> PlayState.STOP)
				.triggerableAnim(LOOK_BACK, RawAnimation.begin().thenPlay(ANIM + LOOK_BACK))
				.triggerableAnim(ATTACK, RawAnimation.begin().thenPlay(ANIM + ATTACK))
				.triggerableAnim(SCREAM, RawAnimation.begin().thenPlay(ANIM + SCREAM))
				.triggerableAnim(TELEPORT_OUT, RawAnimation.begin().thenPlayAndHold(ANIM + TELEPORT_OUT))
				.triggerableAnim(TELEPORT_IN, RawAnimation.begin().thenPlay(ANIM + TELEPORT_IN))
				.triggerableAnim(HEAD_TILT, RawAnimation.begin().thenPlay(ANIM + HEAD_TILT))
				.triggerableAnim(HEAD_TURN, RawAnimation.begin().thenPlay(ANIM + HEAD_TURN)));
	}

	@Override
	@NotNull
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}
}
