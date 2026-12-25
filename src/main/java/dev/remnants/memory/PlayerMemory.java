package dev.remnants.memory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Bounded per-player memory. Every field is optional so old saves keep loading. */
public final class PlayerMemory {
	private static final Codec<Map<String, Long>> LONG_MAP = Codec.unboundedMap(Codec.STRING, Codec.LONG);
	private static final int MAX_CELLS = 64;
	private static final int MAX_BIOMES = 32;

	public final Map<String, Long> cells;
	public final Map<String, Long> biomes;
	public final Map<String, Long> events;
	public final Map<String, Long> cooldowns;
	public final List<String> structures;
	public final List<String> fragments;
	public String state;
	public long stateSince;
	public long homeReturns;
	public long trips;
	public long maxDistance;
	public boolean away;
	public long nextEventAt;

	public PlayerMemory() {
		this(Map.of(), Map.of(), Map.of(), Map.of(), List.of(), List.of(), "CALM", 0L, 0L, 0L, 0L, false, 0L);
	}

	private PlayerMemory(Map<String, Long> cells, Map<String, Long> biomes, Map<String, Long> events,
			Map<String, Long> cooldowns, List<String> structures, List<String> fragments, String state,
			long stateSince, long homeReturns, long trips, long maxDistance, boolean away, long nextEventAt) {
		this.cells = new HashMap<>(cells);
		this.biomes = new HashMap<>(biomes);
		this.events = new HashMap<>(events);
		this.cooldowns = new HashMap<>(cooldowns);
		this.structures = new ArrayList<>(structures);
		this.fragments = new ArrayList<>(fragments);
		this.state = state;
		this.stateSince = stateSince;
		this.homeReturns = homeReturns;
		this.trips = trips;
		this.maxDistance = maxDistance;
		this.away = away;
		this.nextEventAt = nextEventAt;
	}

	public static final Codec<PlayerMemory> CODEC = RecordCodecBuilder.create(i -> i.group(
			LONG_MAP.optionalFieldOf("cells", Map.of()).forGetter((PlayerMemory m) -> m.cells),
			LONG_MAP.optionalFieldOf("biomes", Map.of()).forGetter((PlayerMemory m) -> m.biomes),
			LONG_MAP.optionalFieldOf("events", Map.of()).forGetter((PlayerMemory m) -> m.events),
			LONG_MAP.optionalFieldOf("cooldowns", Map.of()).forGetter((PlayerMemory m) -> m.cooldowns),
			Codec.STRING.listOf().optionalFieldOf("structures", List.of()).forGetter((PlayerMemory m) -> m.structures),
			Codec.STRING.listOf().optionalFieldOf("fragments", List.of()).forGetter((PlayerMemory m) -> m.fragments),
			Codec.STRING.optionalFieldOf("state", "CALM").forGetter((PlayerMemory m) -> m.state),
			Codec.LONG.optionalFieldOf("state_since", 0L).forGetter((PlayerMemory m) -> m.stateSince),
			Codec.LONG.optionalFieldOf("home_returns", 0L).forGetter((PlayerMemory m) -> m.homeReturns),
			Codec.LONG.optionalFieldOf("trips", 0L).forGetter((PlayerMemory m) -> m.trips),
			Codec.LONG.optionalFieldOf("max_distance", 0L).forGetter((PlayerMemory m) -> m.maxDistance),
			Codec.BOOL.optionalFieldOf("away", false).forGetter((PlayerMemory m) -> m.away),
			Codec.LONG.optionalFieldOf("next_event_at", 0L).forGetter((PlayerMemory m) -> m.nextEventAt)
	).apply(i, PlayerMemory::new));

	/** Cell is a 128x128 block square. */
	public static String cell(int x, int z) {
		return (x >> 7) + "," + (z >> 7);
	}

	private static void add(Map<String, Long> map, String key, long amount, int limit) {
		if (!map.containsKey(key) && map.size() >= limit) {
			map.entrySet().stream().min(Map.Entry.comparingByValue())
					.map(Map.Entry::getKey).ifPresent(map::remove);
		}
		map.merge(key, amount, Long::sum);
	}

	/** Home is the most lived-in cell, once at least 5 minutes were spent there. */
	public String home() {
		return cells.entrySet().stream().filter(e -> e.getValue() >= 6000)
				.max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
	}

	/** Returns true when the player has just come back home after a journey. */
	public boolean observe(int x, int z, String biome, long ticks) {
		add(cells, cell(x, z), ticks, MAX_CELLS);
		add(biomes, biome, ticks, MAX_BIOMES);
		String home = home();
		if (home == null) {
			return false;
		}
		String[] parts = home.split(",");
		long hx = Long.parseLong(parts[0]) * 128 + 64;
		long hz = Long.parseLong(parts[1]) * 128 + 64;
		long distance = (long) Math.hypot(x - hx, z - hz);
		maxDistance = Math.max(maxDistance, distance);
		if (!away && distance > 500) {
			away = true;
			trips++;
		} else if (away && distance < 200) {
			away = false;
			homeReturns++;
			return true;
		}
		return false;
	}
}
