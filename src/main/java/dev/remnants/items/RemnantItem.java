package dev.remnants.items;

import dev.remnants.Remnants;
import dev.remnants.events.Effects;
import dev.remnants.events.EventDirector;
import dev.remnants.memory.PlayerMemory;
import dev.remnants.memory.WorldMemory;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public final class RemnantItem extends Item {
	public enum Kind { FRAGMENT, NOTE, TOKEN, OLD_JOURNAL, COMPASS, TRAVELER_JOURNAL }

	private static final int FRAGMENTS = 8;
	private final Kind kind;

	public RemnantItem(Kind kind, Properties properties) {
		super(properties);
		this.kind = kind;
	}

	@Override
	public InteractionResult use(Level level, Player user, InteractionHand hand) {
		if (!(user instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}
		WorldMemory world = WorldMemory.get(player.level().getServer());
		PlayerMemory memory = world.player(player.getUUID());
		switch (kind) {
			case FRAGMENT -> {
				if (reveal(player, memory)) {
					player.getItemInHand(hand).shrink(1);
				}
			}
			// Deterministic: the same world always starts the same note.
			case NOTE -> say(player, "story.remnants.note."
					+ Math.floorMod(player.level().getServer().overworld().getSeed()
							+ memory.structures.size(), 4));
			case OLD_JOURNAL -> say(player, "story.remnants.journal." + player.getRandom().nextInt(4));
			case TOKEN -> {
				boolean here = EventDirector.placeAt(player.level(), player.blockPosition()) != null;
				say(player, here ? "message.remnants.token.warm" : "message.remnants.token.cold");
				if (here) Effects.sound(player, Remnants.HEARTH, 2, 2, 0.8f);
			}
			case COMPASS -> compass(player, memory);
			case TRAVELER_JOURNAL -> journal(player, memory);
		}
		world.setDirty();
		user.getCooldowns().addCooldown(user.getItemInHand(hand), 40);
		return InteractionResult.SUCCESS;
	}

	private static void say(ServerPlayer player, String key) {
		player.displayClientMessage(Component.translatable(key), false);
	}

	private static boolean reveal(ServerPlayer player, PlayerMemory memory) {
		List<String> unknown = new ArrayList<>();
		for (int i = 0; i < FRAGMENTS; i++) {
			if (!memory.fragments.contains(Integer.toString(i))) unknown.add(Integer.toString(i));
		}
		if (unknown.isEmpty()) {
			say(player, "message.remnants.all_fragments");
			return false;
		}
		String next = unknown.get(player.getRandom().nextInt(unknown.size()));
		memory.fragments.add(next);
		say(player, "story.remnants.fragment." + next);
		Effects.sound(player, Remnants.CHIME, 0, 0, 0.9f);
		return true;
	}

	/** Reacts to remembered places in neighbouring cells. Never searches the world. */
	private static void compass(ServerPlayer player, PlayerMemory memory) {
		int x = player.blockPosition().getX() >> 7;
		int z = player.blockPosition().getZ() >> 7;
		boolean close = memory.structures.stream().anyMatch(s -> {
			String[] cell = s.substring(s.indexOf('@') + 1).split(",");
			return Math.abs(Integer.parseInt(cell[0]) - x) <= 1 && Math.abs(Integer.parseInt(cell[1]) - z) <= 1;
		});
		boolean home = PlayerMemory.cell(player.blockPosition().getX(), player.blockPosition().getZ())
				.equals(memory.home());
		say(player, home ? "message.remnants.compass.home"
				: close ? "message.remnants.compass.near" : "message.remnants.compass.still");
	}

	private static void journal(ServerPlayer player, PlayerMemory memory) {
		say(player, "message.remnants.journal.title");
		player.displayClientMessage(Component.translatable("message.remnants.journal.counts",
				memory.structures.size(), memory.fragments.size(), FRAGMENTS, memory.trips, memory.homeReturns), false);
		for (String entry : memory.structures.stream().limit(10).toList()) {
			say(player, "place.remnants." + entry.substring(0, entry.indexOf('@')));
		}
		for (String event : memory.events.keySet()) {
			if (!event.equals("ordinary_day")) say(player, "event.remnants." + event);
		}
		for (String fragment : memory.fragments) {
			say(player, "story.remnants.fragment." + fragment);
		}
	}
}
