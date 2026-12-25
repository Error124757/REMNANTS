package dev.remnants.events;

/**
 * Atmospheric events. Times are day-time ticks, durations and cooldowns are server ticks.
 * Add a constant here and a case in Effects to create a new event.
 */
public enum WorldEvent {
	GENTLE_FOG(10, 0, 24000, 0, 600, 1200, 18000, 1, 0, "MYSTERY"),
	QUIET_EVENING(8, 11500, 14500, 1, 500, 900, 30000, 2, 0, "CALM"),
	DISTANT_ECHO(7, 12000, 24000, 1, 200, 400, 14000, 1, 0, "MYSTERY"),
	RAINY_SHELTER(12, 0, 24000, 0, 600, 1200, 12000, 3, 0, "CALM"),
	FAMILIAR_PLACE(6, 0, 24000, 2, 200, 400, 36000, 3, 0, "NOSTALGIA"),
	FORGOTTEN_MORNING(4, 0, 3000, 3, 500, 900, 72000, 2, 0, "NOSTALGIA"),
	STRANGE_SILENCE(3, 0, 24000, 3, 400, 800, 48000, 1, 0, "UNEASE"),
	WANDERING_LIGHTS(5, 13000, 23000, 2, 400, 800, 24000, 1, 0, "MYSTERY"),
	FADING_MEMORY(9, 0, 24000, 1, 200, 400, 24000, 4, 0, "REVELATION"),
	DISTORTED_HORIZON(2, 0, 24000, 5, 200, 300, 96000, 2, 12, "DISTORTION"),
	LONG_WAY_HOME(8, 0, 24000, 2, 600, 900, 36000, 3, 0, "NOSTALGIA"),
	ORDINARY_DAY(20, 0, 24000, 0, 6000, 12000, 12000, 0, 0, "CALM");

	public final int weight;
	public final int from;
	public final int to;
	public final int minDays;
	public final int minDuration;
	public final int maxDuration;
	public final int cooldown;
	public final int priority;
	/** 0 means unlimited repeats. */
	public final int maxRepeats;
	public final String favouredState;

	WorldEvent(int weight, int from, int to, int minDays, int minDuration, int maxDuration, int cooldown,
			int priority, int maxRepeats, String favouredState) {
		this.weight = weight;
		this.from = from;
		this.to = to;
		this.minDays = minDays;
		this.minDuration = minDuration;
		this.maxDuration = maxDuration;
		this.cooldown = cooldown;
		this.priority = priority;
		this.maxRepeats = maxRepeats;
		this.favouredState = favouredState;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public static WorldEvent byId(String id) {
		for (WorldEvent e : values()) {
			if (e.id().equals(id)) {
				return e;
			}
		}
		return null;
	}
}
