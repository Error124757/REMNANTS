package dev.remnants.items;

import dev.remnants.Remnants;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

public final class ModItems {
	private static final List<Item> ALL = new ArrayList<>();

	private ModItems() {
	}

	private static void add(String name, RemnantItem.Kind kind, int stack) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Remnants.id(name));
		Item item = new RemnantItem(kind, new Item.Properties().setId(key).stacksTo(stack));
		ALL.add(Registry.register(BuiltInRegistries.ITEM, key, item));
	}

	public static void register() {
		add("memory_fragment", RemnantItem.Kind.FRAGMENT, 16);
		add("weathered_note", RemnantItem.Kind.NOTE, 1);
		add("forgotten_token", RemnantItem.Kind.TOKEN, 1);
		add("old_journal", RemnantItem.Kind.OLD_JOURNAL, 1);
		add("remnant_compass", RemnantItem.Kind.COMPASS, 1);
		add("travelers_journal", RemnantItem.Kind.TRAVELER_JOURNAL, 1);
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(entries -> ALL.forEach(entries::accept));
	}
}
