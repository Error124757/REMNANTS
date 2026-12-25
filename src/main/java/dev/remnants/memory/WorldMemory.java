package dev.remnants.memory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class WorldMemory extends SavedData {
	private final Map<String, PlayerMemory> players;

	public WorldMemory() {
		this(Map.of());
	}

	private WorldMemory(Map<String, PlayerMemory> players) {
		this.players = new HashMap<>(players);
	}

	private static final Codec<WorldMemory> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.unboundedMap(Codec.STRING, PlayerMemory.CODEC).optionalFieldOf("players", Map.of())
					.forGetter((WorldMemory w) -> w.players)
	).apply(i, WorldMemory::new));

	private static final SavedDataType<WorldMemory> TYPE =
			new SavedDataType<>("remnants_memory", WorldMemory::new, CODEC, null);

	public static WorldMemory get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public PlayerMemory player(UUID uuid) {
		return players.computeIfAbsent(uuid.toString(), k -> new PlayerMemory());
	}
}
