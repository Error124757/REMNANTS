package dev.remnants.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.remnants.config.RemnantsConfig;
import dev.remnants.events.EventDirector;
import dev.remnants.events.WorldEvent;
import dev.remnants.memory.PlayerMemory;
import dev.remnants.memory.WorldMemory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Locale;

public final class RemnantsCommands {
	private RemnantsCommands() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("remnants")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("status").executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					return reply(c, "state=" + memory(p).state + " active=" + EventDirector.active(p)
							+ " day=" + p.level().getGameTime() / 24000);
				}))
				.then(Commands.literal("events").executes(c -> reply(c,
						String.join(", ", Arrays.stream(WorldEvent.values()).map(WorldEvent::id).toList()))))
				.then(Commands.literal("trigger").then(Commands.argument("event", StringArgumentType.word())
						.suggests((c, b) -> SharedSuggestionProvider.suggest(
								Arrays.stream(WorldEvent.values()).map(WorldEvent::id), b))
						.executes(RemnantsCommands::trigger)))
				.then(Commands.literal("stop").executes(c -> {
					EventDirector.stop(c.getSource().getPlayerOrException());
					return reply(c, "stopped");
				}))
				.then(Commands.literal("reload").executes(c -> {
					RemnantsConfig.load();
					return reply(c, "config reloaded");
				}))
				.then(Commands.literal("debug").executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					PlayerMemory m = memory(p);
					return reply(c, "place=" + EventDirector.placeAt(p.level(), p.blockPosition())
							+ " nextEventIn=" + Math.max(0, m.nextEventAt - p.level().getGameTime())
							+ " debugLog=" + RemnantsConfig.debug());
				}))
				.then(Commands.literal("memory").executes(c -> {
					PlayerMemory m = memory(c.getSource().getPlayerOrException());
					return reply(c, "home=" + m.home() + " trips=" + m.trips + " returns=" + m.homeReturns
							+ " maxDistance=" + m.maxDistance + " cells=" + m.cells.size()
							+ " places=" + m.structures + " fragments=" + m.fragments);
				}))
				.then(Commands.literal("profile").executes(c -> {
					var level = c.getSource().getLevel();
					StringBuilder out = new StringBuilder("performance=" + RemnantsConfig.profile());
					for (WorldEvent e : WorldEvent.values()) {
						out.append(String.format(Locale.ROOT, " %s=%.2f", e.id(), EventDirector.worldFactor(level, e)));
					}
					return reply(c, out.toString());
				})));
	}

	private static PlayerMemory memory(ServerPlayer player) {
		return WorldMemory.get(player.level().getServer()).player(player.getUUID());
	}

	private static int trigger(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		WorldEvent event = WorldEvent.byId(StringArgumentType.getString(c, "event"));
		if (event == null) {
			c.getSource().sendFailure(Component.literal("Unknown event, see /remnants events"));
			return 0;
		}
		EventDirector.start(player, memory(player), event);
		WorldMemory.get(player.level().getServer()).setDirty();
		return reply(c, "started " + event.id());
	}

	private static int reply(CommandContext<CommandSourceStack> c, String text) {
		c.getSource().sendSuccess(() -> Component.literal(text), false);
		return 1;
	}
}
