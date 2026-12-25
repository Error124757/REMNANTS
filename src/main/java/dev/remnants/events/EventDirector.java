package dev.remnants.events;

import dev.remnants.Remnants;
import dev.remnants.config.RemnantsConfig;
import dev.remnants.memory.PlayerMemory;
import dev.remnants.memory.WorldMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public final class EventDirector {
	private static final class Active {
		WorldEvent event;
		int age;
		int duration;
	}

	public static final String[] PLACES = {"cabin", "campsite", "shelter", "ruins", "outpost"};
	private static final Map<UUID, Active> ACTIVE = new HashMap<>();

	private EventDirector() {
	}

	public static void clear() {
		ACTIVE.clear();
	}

	public static void tick(MinecraftServer server) {
		int time = server.getTickCount();
		if (time % 10 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isSpectator()) {
				continue;
			}
			Active active = ACTIVE.get(player.getUUID());
			if (active != null) {
				boolean silent = active.event == WorldEvent.STRANGE_SILENCE;
				Effects.pulse(player, active.event, active.age, silent);
				active.age += 10;
				if (active.age >= active.duration) {
					ACTIVE.remove(player.getUUID());
				}
			}
			// Spread the 5-second checks of different players over different ticks.
			if ((time / 10 + Math.floorMod(player.getId(), 10)) % 10 == 0) {
				observe(server, player);
			}
		}
	}

	private static void observe(MinecraftServer server, ServerPlayer player) {
		WorldMemory world = WorldMemory.get(server);
		PlayerMemory memory = world.player(player.getUUID());
		ServerLevel level = player.level();
		if (level.dimension() != Level.OVERWORLD) {
			return;
		}
		BlockPos pos = player.blockPosition();
		long now = level.getGameTime();
		String biome = level.getBiome(pos).unwrapKey().map(k -> k.identifier().toString()).orElse("unknown");
		boolean returned = memory.observe(pos.getX(), pos.getZ(), biome, 100);
		world.setDirty();

		String place = placeAt(level, pos);
		if (place != null) {
			String entry = place + "@" + PlayerMemory.cell(pos.getX(), pos.getZ());
			if (!memory.structures.contains(entry) && memory.structures.size() < 64) {
				memory.structures.add(entry);
				message(player, "message.remnants.place." + place);
				Effects.sound(player, Remnants.CHIME, 0, 0, 1f);
			}
			if (!"strange_silence".equals(active(player))) echo(player, memory, now);
		}
		if (now - memory.stateSince > 6000 && player.getRandom().nextInt(6) == 0) {
			changeState(player, memory, now);
		}
		if (nearCampfire(level, pos) && player.isShiftKeyDown()) {
			Effects.scatter(player, ParticleTypes.WAX_OFF, 4, 0.5, 2, 0.5, 1.5, 0);
		}
		if (ACTIVE.containsKey(player.getUUID())) {
			return;
		}
		if (returned && canStart(player, memory, WorldEvent.FAMILIAR_PLACE)) {
			start(player, memory, WorldEvent.FAMILIAR_PLACE);
			message(player, "message.remnants.familiar");
			return;
		}
		if (now < memory.nextEventAt || RemnantsConfig.eventFrequency() <= 0) {
			return;
		}
		// On average about 2 minutes between attempts once the quiet period is over.
		if (player.getRandom().nextDouble() >= 0.04 * RemnantsConfig.eventFrequency()) {
			return;
		}
		WorldEvent chosen = choose(player, memory);
		if (chosen != null) {
			start(player, memory, chosen);
		}
	}

	private static void changeState(ServerPlayer player, PlayerMemory memory, long now) {
		List<String> pool = new ArrayList<>(List.of("CALM", "CALM", "NOSTALGIA", "MYSTERY"));
		if (memory.away) pool.addAll(List.of("MYSTERY", "MYSTERY", "UNEASE"));
		if (memory.homeReturns > 2) pool.addAll(List.of("NOSTALGIA", "NOSTALGIA"));
		if (memory.structures.size() >= 2) pool.addAll(List.of("REVELATION", "DISTORTION"));
		memory.state = pool.get(player.getRandom().nextInt(pool.size()));
		memory.stateSince = now;
	}

	/** Deterministic per world seed: each event is 0.7 to 1.3 times as likely. */
	public static double worldFactor(ServerLevel level, WorldEvent event) {
		long seed = level.getServer().overworld().getSeed();
		return 0.7 + new Random(seed * 31 + event.id().hashCode()).nextDouble() * 0.6;
	}

	private static boolean canStart(ServerPlayer player, PlayerMemory memory, WorldEvent event) {
		ServerLevel level = player.level();
		long now = level.getGameTime();
		long days = now / 24000;
		long dayTime = level.getDayTime() % 24000;
		BlockPos pos = player.blockPosition();
		if (!RemnantsConfig.eventEnabled(event.id()) || dayTime < event.from || dayTime >= event.to) return false;
		if (days < event.minDays || (event.minDays >= 3 && days < RemnantsConfig.rareMinDays())) return false;
		if (now < memory.cooldowns.getOrDefault(event.id(), 0L)) return false;
		if (event.maxRepeats > 0 && memory.events.getOrDefault(event.id(), 0L) >= event.maxRepeats) return false;
		return switch (event) {
			case RAINY_SHELTER -> level.isRaining() && !level.canSeeSky(pos.above());
			case GENTLE_FOG, FORGOTTEN_MORNING, WANDERING_LIGHTS -> level.canSeeSky(pos.above());
			case FADING_MEMORY -> placeAt(level, pos) != null;
			case FAMILIAR_PLACE -> memory.home() != null;
			case LONG_WAY_HOME -> memory.away && memory.maxDistance > 800;
			case DISTORTED_HORIZON -> RemnantsConfig.distortions() && level.canSeeSky(pos.above());
			default -> true;
		};
	}

	private static WorldEvent choose(ServerPlayer player, PlayerMemory memory) {
		Map<WorldEvent, Double> options = new HashMap<>();
		double total = 0;
		for (WorldEvent event : WorldEvent.values()) {
			if (!canStart(player, memory, event)) continue;
			double weight = event.weight * worldFactor(player.level(), event)
					* (event.favouredState.equals(memory.state) ? 2 : 1) * (1 + event.priority * 0.15);
			options.put(event, weight);
			total += weight;
		}
		double roll = player.getRandom().nextDouble() * total;
		for (var entry : options.entrySet()) {
			roll -= entry.getValue();
			if (roll <= 0) return entry.getKey();
		}
		return null;
	}

	public static void start(ServerPlayer player, PlayerMemory memory, WorldEvent event) {
		Active active = new Active();
		active.event = event;
		active.duration = event.minDuration + player.getRandom().nextInt(event.maxDuration - event.minDuration + 1);
		ACTIVE.put(player.getUUID(), active);
		long now = player.level().getGameTime();
		memory.cooldowns.put(event.id(), now + event.cooldown);
		memory.events.merge(event.id(), 1L, Long::sum);
		// A guaranteed quiet period of 5 to 10 minutes follows every event.
		memory.nextEventAt = now + active.duration + 6000 + player.getRandom().nextInt(6000);
		if (RemnantsConfig.debug()) Remnants.LOG.info("Event {} for {}", event.id(), player.getScoreboardName());
	}

	public static void stop(ServerPlayer player) {
		ACTIVE.remove(player.getUUID());
	}

	public static String active(ServerPlayer player) {
		Active active = ACTIVE.get(player.getUUID());
		return active == null ? "-" : active.event.id();
	}

	private static void echo(ServerPlayer player, PlayerMemory memory, long now) {
		if (!RemnantsConfig.echoes() || now < memory.cooldowns.getOrDefault("echo", 0L)
				|| player.getRandom().nextInt(8) != 0) {
			return;
		}
		memory.cooldowns.put("echo", now + 24000);
		Effects.scatter(player, ParticleTypes.WAX_ON, 12, 1, 4, 0.3, 2, 0);
		Effects.sound(player, Remnants.HEARTH, 3, -2, 0.85f);
	}

	public static String placeAt(ServerLevel level, BlockPos pos) {
		for (String name : PLACES) {
			TagKey<Structure> tag = TagKey.create(Registries.STRUCTURE, Remnants.id(name));
			if (level.structureManager().getStructureWithPieceAt(pos, tag).isValid()) {
				return name;
			}
		}
		return null;
	}

	private static boolean nearCampfire(ServerLevel level, BlockPos pos) {
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) {
			var state = level.getBlockState(p);
			if (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT)) {
				return true;
			}
		}
		return false;
	}

	public static void message(ServerPlayer player, String key) {
		player.displayClientMessage(Component.translatable(key), true);
	}
}
