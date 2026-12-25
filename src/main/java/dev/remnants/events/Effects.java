package dev.remnants.events;

import dev.remnants.Remnants;
import dev.remnants.config.RemnantsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Server-sent particles and sounds: no client code, so renderer mods are unaffected. */
public final class Effects {
	private Effects() {
	}

	public static void sound(ServerPlayer player, SoundEvent sound, double dx, double dz, float pitch) {
		float volume = RemnantsConfig.volume();
		if (volume <= 0) {
			return;
		}
		player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
				SoundSource.AMBIENT, player.getX() + dx, player.getY(), player.getZ() + dz,
				volume, pitch, player.getRandom().nextLong()));
	}

	/** Scatters single particles around the player, only in already loaded chunks. */
	public static void scatter(ServerPlayer player, ParticleOptions type, int base, double near, double far,
			double minY, double maxY, double speed) {
		ServerLevel level = player.level();
		int count = RemnantsConfig.particles(base);
		var random = player.getRandom();
		for (int i = 0; i < count; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double radius = near + random.nextDouble() * (far - near);
			double x = player.getX() + Math.cos(angle) * radius;
			double y = player.getY() + minY + random.nextDouble() * (maxY - minY);
			double z = player.getZ() + Math.sin(angle) * radius;
			if (level.hasChunkAt(BlockPos.containing(x, y, z))) {
				level.sendParticles(player, type, false, false, x, y, z, 1, 0.1, 0.1, 0.1, speed);
			}
		}
	}

	/** Called every 10 ticks while the event is active. */
	public static void pulse(ServerPlayer player, WorldEvent event, int age, boolean silent) {
		switch (event) {
			case GENTLE_FOG -> scatter(player, ParticleTypes.CLOUD,
					(int) Math.round(6 * RemnantsConfig.fogIntensity()), 8, 18, 0, 1.5, 0.002);
			case QUIET_EVENING -> {
				scatter(player, ParticleTypes.FIREFLY, 3, 3, 12, 0, 2.5, 0);
				if (!silent && age == 0) sound(player, Remnants.EVENING, 0, 0, 1f);
			}
			case DISTANT_ECHO -> {
				if (!silent && age % 120 == 0) sound(player, Remnants.ECHO, 10, -8, 0.9f);
			}
			case RAINY_SHELTER -> {
				scatter(player, ParticleTypes.WAX_OFF, 1, 1, 3, 0.5, 2, 0);
				if (!silent && age % 200 == 0) sound(player, Remnants.HEARTH, 1, 1, 1f);
			}
			case FAMILIAR_PLACE -> {
				scatter(player, ParticleTypes.END_ROD, 3, 2, 7, 0, 2, 0.005);
				if (!silent && age == 0) sound(player, Remnants.CHIME, 0, 0, 0.8f);
			}
			case FORGOTTEN_MORNING -> scatter(player, ParticleTypes.CHERRY_LEAVES, 4, 2, 12, 2, 5, 0);
			case STRANGE_SILENCE -> scatter(player, ParticleTypes.WHITE_ASH, 5, 2, 10, 0, 4, 0);
			case WANDERING_LIGHTS -> scatter(player, ParticleTypes.END_ROD, 1, 10, 18, 0, 3, 0.01);
			case FADING_MEMORY -> {
				scatter(player, ParticleTypes.SOUL, 2, 3, 6, 0, 1.5, 0.01);
				if (!silent && age == 0) sound(player, Remnants.HEARTH, 4, 2, 0.7f);
			}
			case DISTORTED_HORIZON -> {
				scatter(player, ParticleTypes.PORTAL, 8, 16, 26, 0, 6, 0.05);
				if (!silent && age == 0) sound(player, Remnants.ECHO, -14, 6, 0.6f);
			}
			case LONG_WAY_HOME -> scatter(player, ParticleTypes.FIREFLY, 3, 2, 9, 0, 2, 0);
			case ORDINARY_DAY -> {
			}
		}
	}
}
