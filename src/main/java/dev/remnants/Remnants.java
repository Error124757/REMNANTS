package dev.remnants;

import dev.remnants.commands.RemnantsCommands;
import dev.remnants.config.RemnantsConfig;
import dev.remnants.events.EventDirector;
import dev.remnants.items.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Remnants implements ModInitializer {
	public static final String MOD_ID = "remnants";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	public static SoundEvent ECHO;
	public static SoundEvent EVENING;
	public static SoundEvent HEARTH;
	public static SoundEvent CHIME;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static SoundEvent sound(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id(name), SoundEvent.createVariableRangeEvent(id(name)));
	}

	@Override
	public void onInitialize() {
		RemnantsConfig.load();
		ECHO = sound("echo");
		EVENING = sound("evening");
		HEARTH = sound("hearth");
		CHIME = sound("chime");
		ModItems.register();
		ServerTickEvents.END_SERVER_TICK.register(EventDirector::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> EventDirector.clear());
		CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> RemnantsCommands.register(dispatcher));
		LOG.info("REMNANTS loaded");
	}
}
