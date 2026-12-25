package dev.remnants.config;

import dev.remnants.Remnants;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Plain .properties config: supports comments and needs no extra libraries. */
public final class RemnantsConfig {
	private static final Properties VALUES = new Properties();
	private static final String DEFAULTS = """
		# REMNANTS. Apply changes with /remnants reload
		# Performance profile: LOW, BALANCED, IMMERSIVE
		profile=BALANCED
		# Event frequency multiplier, 0.0 - 3.0
		eventFrequency=1.0
		# Fog density multiplier, 0.0 - 2.0
		fogIntensity=1.0
		# Particle amount multiplier, 0.0 - 2.0 (0 disables all visuals)
		particles=1.0
		# Volume of mod sounds, 0.0 - 1.0
		volume=0.7
		# Echoes of the past near structures
		echoes=true
		# Distorted Horizon visuals
		distortions=true
		# Minimum in-game days before rare events, 0 - 100
		rareMinDays=3
		# Debug messages in the log
		debug=false
		# Disable single events: event.<id>=false (ids: /remnants events)
		""";

	private RemnantsConfig() {
	}

	public static void load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("remnants.properties");
		VALUES.clear();
		try {
			if (Files.notExists(file)) {
				Files.createDirectories(file.getParent());
				Files.writeString(file, DEFAULTS, StandardCharsets.UTF_8);
			}
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				VALUES.load(reader);
			}
		} catch (IOException | IllegalArgumentException e) {
			Remnants.LOG.warn("Config unreadable, using defaults", e);
		}
	}

	private static double number(String key, double fallback, double min, double max) {
		try {
			double value = Double.parseDouble(VALUES.getProperty(key, "").trim());
			return Double.isFinite(value) ? Math.clamp(value, min, max) : fallback;
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	private static boolean flag(String key, boolean fallback) {
		String value = VALUES.getProperty(key);
		return value == null ? fallback : Boolean.parseBoolean(value.trim());
	}

	public static String profile() {
		String p = VALUES.getProperty("profile", "BALANCED").trim().toUpperCase(java.util.Locale.ROOT);
		return p.equals("LOW") || p.equals("IMMERSIVE") ? p : "BALANCED";
	}

	private static double profileFactor() {
		return switch (profile()) {
			case "LOW" -> 0.35;
			case "IMMERSIVE" -> 1.6;
			default -> 1.0;
		};
	}

	/** Particle count after profile and user multipliers. */
	public static int particles(int base) {
		return (int) Math.round(base * profileFactor() * number("particles", 1, 0, 2));
	}

	public static double eventFrequency() { return number("eventFrequency", 1, 0, 3); }
	public static double fogIntensity() { return number("fogIntensity", 1, 0, 2); }
	public static float volume() { return (float) number("volume", 0.7, 0, 1); }
	public static int rareMinDays() { return (int) number("rareMinDays", 3, 0, 100); }
	public static boolean echoes() { return flag("echoes", true); }
	public static boolean distortions() { return flag("distortions", true); }
	public static boolean debug() { return flag("debug", false); }
	public static boolean eventEnabled(String id) { return flag("event." + id, true); }
}
