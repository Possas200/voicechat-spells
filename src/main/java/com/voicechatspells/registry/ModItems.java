package com.voicechatspells.registry;

import com.voicechatspells.VoicechatSpells;
import com.voicechatspells.item.GrimoireItem;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

public final class ModItems {
	public static final int MANA_SURGE_TICKS = 600;

	public static final Item ARCANE_WAND = register("arcane_wand", Item::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	public static final Item GRIMOIRE = register("grimoire", GrimoireItem::new,
			new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	public static final Item MANA_POTION = register("mana_potion", Item::new,
			new Item.Properties()
					.stacksTo(16)
					.rarity(Rarity.UNCOMMON)
					.component(DataComponents.CONSUMABLE, Consumables.defaultDrink()
							.onConsume(new ApplyStatusEffectsConsumeEffect(
									new MobEffectInstance(ModEffects.MANA_SURGE, MANA_SURGE_TICKS, 0)))
							.build())
					.component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
					.usingConvertsTo(Items.GLASS_BOTTLE));

	private ModItems() {
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, VoicechatSpells.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
	}
}
