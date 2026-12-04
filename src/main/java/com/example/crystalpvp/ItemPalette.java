package com.example.crystalpvp;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Map;

/** Items that can be placed into the layout map. Keys are what gets stored in the config / exported JSON. */
public final class ItemPalette {
    private ItemPalette() {}

    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    static {
        // --- crystal / anchor core ---
        put("END_CRYSTAL", Items.END_CRYSTAL);
        put("OBSIDIAN", Items.OBSIDIAN);
        put("CRYING_OBSIDIAN", Items.CRYING_OBSIDIAN);
        put("RESPAWN_ANCHOR", Items.RESPAWN_ANCHOR);
        put("GLOWSTONE", Items.GLOWSTONE);
        put("TOTEM_OF_UNDYING", Items.TOTEM_OF_UNDYING);

        // --- swords / melee ---
        put("NETHERITE_SWORD", Items.NETHERITE_SWORD);
        put("DIAMOND_SWORD", Items.DIAMOND_SWORD);
        put("IRON_SWORD", Items.IRON_SWORD);
        put("GOLDEN_SWORD", Items.GOLDEN_SWORD);
        put("STONE_SWORD", Items.STONE_SWORD);
        put("WOODEN_SWORD", Items.WOODEN_SWORD);
        put("MACE", Items.MACE);
        putId("NETHERITE_SPEAR", "netherite_spear");
        putId("DIAMOND_SPEAR", "diamond_spear");
        putId("IRON_SPEAR", "iron_spear");
        putId("GOLDEN_SPEAR", "golden_spear");
        putId("STONE_SPEAR", "stone_spear");
        putId("WOODEN_SPEAR", "wooden_spear");
        putId("COPPER_SPEAR", "copper_spear");

        // --- axes ---
        put("NETHERITE_AXE", Items.NETHERITE_AXE);
        put("DIAMOND_AXE", Items.DIAMOND_AXE);
        put("IRON_AXE", Items.IRON_AXE);
        put("GOLDEN_AXE", Items.GOLDEN_AXE);
        put("STONE_AXE", Items.STONE_AXE);
        put("WOODEN_AXE", Items.WOODEN_AXE);
        putId("COPPER_AXE", "copper_axe");

        // --- pickaxes ---
        put("NETHERITE_PICKAXE", Items.NETHERITE_PICKAXE);
        put("DIAMOND_PICKAXE", Items.DIAMOND_PICKAXE);
        put("IRON_PICKAXE", Items.IRON_PICKAXE);
        put("GOLDEN_PICKAXE", Items.GOLDEN_PICKAXE);
        put("STONE_PICKAXE", Items.STONE_PICKAXE);
        put("WOODEN_PICKAXE", Items.WOODEN_PICKAXE);
        putId("COPPER_PICKAXE", "copper_pickaxe");

        // --- shovels & hoes ---
        put("NETHERITE_SHOVEL", Items.NETHERITE_SHOVEL);
        put("DIAMOND_SHOVEL", Items.DIAMOND_SHOVEL);
        put("IRON_SHOVEL", Items.IRON_SHOVEL);
        put("GOLDEN_SHOVEL", Items.GOLDEN_SHOVEL);
        put("STONE_SHOVEL", Items.STONE_SHOVEL);
        put("WOODEN_SHOVEL", Items.WOODEN_SHOVEL);
        putId("COPPER_SHOVEL", "copper_shovel");
        put("NETHERITE_HOE", Items.NETHERITE_HOE);
        put("DIAMOND_HOE", Items.DIAMOND_HOE);
        put("IRON_HOE", Items.IRON_HOE);
        put("GOLDEN_HOE", Items.GOLDEN_HOE);
        put("STONE_HOE", Items.STONE_HOE);
        put("WOODEN_HOE", Items.WOODEN_HOE);
        putId("COPPER_HOE", "copper_hoe");

        // --- ranged / offhand / movement ---
        put("TRIDENT", Items.TRIDENT);
        put("BOW", Items.BOW);
        put("CROSSBOW", Items.CROSSBOW);
        put("ARROW", Items.ARROW);
        put("SPECTRAL_ARROW", Items.SPECTRAL_ARROW);
        put("TIPPED_ARROW", Items.TIPPED_ARROW);
        put("WIND_CHARGE", Items.WIND_CHARGE);
        put("SHIELD", Items.SHIELD);
        put("ELYTRA", Items.ELYTRA);

        // --- pearls / consumables ---
        put("ENDER_PEARL", Items.ENDER_PEARL);
        put("EXPERIENCE_BOTTLE", Items.EXPERIENCE_BOTTLE);
        put("FIREWORK_ROCKET", Items.FIREWORK_ROCKET);
        put("GOLDEN_APPLE", Items.GOLDEN_APPLE);
        put("ENCHANTED_GOLDEN_APPLE", Items.ENCHANTED_GOLDEN_APPLE);
        put("CHORUS_FRUIT", Items.CHORUS_FRUIT);
        put("GOLDEN_CARROT", Items.GOLDEN_CARROT);
        put("COOKED_BEEF", Items.COOKED_BEEF);
        put("COOKED_PORKCHOP", Items.COOKED_PORKCHOP);
        put("BREAD", Items.BREAD);
        put("HONEY_BOTTLE", Items.HONEY_BOTTLE);
        put("SUSPICIOUS_STEW", Items.SUSPICIOUS_STEW);
        put("POTION", Items.POTION);
        put("SPLASH_POTION", Items.SPLASH_POTION);
        put("LINGERING_POTION", Items.LINGERING_POTION);

        // --- traps / explosives / buckets ---
        put("COBWEB", Items.COBWEB);
        put("WATER_BUCKET", Items.WATER_BUCKET);
        put("LAVA_BUCKET", Items.LAVA_BUCKET);
        put("MILK_BUCKET", Items.MILK_BUCKET);
        put("POWDER_SNOW_BUCKET", Items.POWDER_SNOW_BUCKET);
        put("BUCKET", Items.BUCKET);
        put("SCAFFOLDING", Items.SCAFFOLDING);
        put("OAK_BOAT", Items.OAK_BOAT);
        put("MINECART", Items.MINECART);
        put("TNT_MINECART", Items.TNT_MINECART);
        put("CHEST_MINECART", Items.CHEST_MINECART);
        put("HOPPER_MINECART", Items.HOPPER_MINECART);
        put("TNT", Items.TNT);
        put("FIRE_CHARGE", Items.FIRE_CHARGE);
        put("SNOWBALL", Items.SNOWBALL);
        put("EGG", Items.EGG);

        // --- blocks / storage / beds ---
        put("END_STONE", Items.END_STONE);
        put("NETHERRACK", Items.NETHERRACK);
        put("COBBLESTONE", Items.COBBLESTONE);
        put("STONE", Items.STONE);
        put("DIRT", Items.DIRT);
        put("OAK_PLANKS", Items.OAK_PLANKS);
        put("SAND", Items.SAND);
        put("GRAVEL", Items.GRAVEL);
        put("SOUL_SAND", Items.SOUL_SAND);
        put("ICE", Items.ICE);
        put("PACKED_ICE", Items.PACKED_ICE);
        put("BLUE_ICE", Items.BLUE_ICE);
        put("SLIME_BLOCK", Items.SLIME_BLOCK);
        put("HONEY_BLOCK", Items.HONEY_BLOCK);
        put("ENDER_CHEST", Items.ENDER_CHEST);
        put("CHEST", Items.CHEST);
        put("SHULKER_BOX", Items.SHULKER_BOX);
        put("BLACK_SHULKER_BOX", Items.BLACK_SHULKER_BOX);
        put("CYAN_SHULKER_BOX", Items.CYAN_SHULKER_BOX);
        put("WHITE_SHULKER_BOX", Items.WHITE_SHULKER_BOX);
        put("WHITE_BED", Items.WHITE_BED);
        put("RED_BED", Items.RED_BED);
        put("BLACK_BED", Items.BLACK_BED);
        put("HOPPER", Items.HOPPER);
        put("DROPPER", Items.DROPPER);
        put("DISPENSER", Items.DISPENSER);
        put("PISTON", Items.PISTON);
        put("STICKY_PISTON", Items.STICKY_PISTON);
        put("REDSTONE_BLOCK", Items.REDSTONE_BLOCK);
        put("CRAFTING_TABLE", Items.CRAFTING_TABLE);
        put("ANVIL", Items.ANVIL);

        // --- utility / misc tools ---
        put("FLINT_AND_STEEL", Items.FLINT_AND_STEEL);
        put("SHEARS", Items.SHEARS);
        put("FISHING_ROD", Items.FISHING_ROD);
        put("BRUSH", Items.BRUSH);
        put("SPYGLASS", Items.SPYGLASS);
        put("COMPASS", Items.COMPASS);
        put("RECOVERY_COMPASS", Items.RECOVERY_COMPASS);
        put("CLOCK", Items.CLOCK);
        put("ENDER_EYE", Items.ENDER_EYE);
        put("TORCH", Items.TORCH);
        put("SOUL_TORCH", Items.SOUL_TORCH);
        put("LADDER", Items.LADDER);
        put("STRING", Items.STRING);
        put("TRIPWIRE_HOOK", Items.TRIPWIRE_HOOK);
        put("LEVER", Items.LEVER);
        put("STONE_BUTTON", Items.STONE_BUTTON);
        put("RAIL", Items.RAIL);
        put("POWERED_RAIL", Items.POWERED_RAIL);
        put("DETECTOR_RAIL", Items.DETECTOR_RAIL);
        put("ACTIVATOR_RAIL", Items.ACTIVATOR_RAIL);
        put("LEAD", Items.LEAD);
        put("NAME_TAG", Items.NAME_TAG);
        put("SADDLE", Items.SADDLE);

        // --- armor (all tiers) ---
        put("NETHERITE_HELMET", Items.NETHERITE_HELMET);
        put("NETHERITE_CHESTPLATE", Items.NETHERITE_CHESTPLATE);
        put("NETHERITE_LEGGINGS", Items.NETHERITE_LEGGINGS);
        put("NETHERITE_BOOTS", Items.NETHERITE_BOOTS);
        put("DIAMOND_HELMET", Items.DIAMOND_HELMET);
        put("DIAMOND_CHESTPLATE", Items.DIAMOND_CHESTPLATE);
        put("DIAMOND_LEGGINGS", Items.DIAMOND_LEGGINGS);
        put("DIAMOND_BOOTS", Items.DIAMOND_BOOTS);
        put("IRON_HELMET", Items.IRON_HELMET);
        put("IRON_CHESTPLATE", Items.IRON_CHESTPLATE);
        put("IRON_LEGGINGS", Items.IRON_LEGGINGS);
        put("IRON_BOOTS", Items.IRON_BOOTS);
        put("GOLDEN_HELMET", Items.GOLDEN_HELMET);
        put("GOLDEN_CHESTPLATE", Items.GOLDEN_CHESTPLATE);
        put("GOLDEN_LEGGINGS", Items.GOLDEN_LEGGINGS);
        put("GOLDEN_BOOTS", Items.GOLDEN_BOOTS);
        put("CHAINMAIL_HELMET", Items.CHAINMAIL_HELMET);
        put("CHAINMAIL_CHESTPLATE", Items.CHAINMAIL_CHESTPLATE);
        put("CHAINMAIL_LEGGINGS", Items.CHAINMAIL_LEGGINGS);
        put("CHAINMAIL_BOOTS", Items.CHAINMAIL_BOOTS);
        put("LEATHER_HELMET", Items.LEATHER_HELMET);
        put("LEATHER_CHESTPLATE", Items.LEATHER_CHESTPLATE);
        put("LEATHER_LEGGINGS", Items.LEATHER_LEGGINGS);
        put("LEATHER_BOOTS", Items.LEATHER_BOOTS);
        put("TURTLE_HELMET", Items.TURTLE_HELMET);
        putId("COPPER_HELMET", "copper_helmet");
        putId("COPPER_CHESTPLATE", "copper_chestplate");
        putId("COPPER_LEGGINGS", "copper_leggings");
        putId("COPPER_BOOTS", "copper_boots");
    }

    private static void put(String key, Item item) {
        if (item != null) ITEMS.put(key, item);
    }

    private static void putId(String key, String id) {
        try {
            Identifier rid = Identifier.withDefaultNamespace(id);
            Item item = BuiltInRegistries.ITEM.getOptional(rid).orElse(null);
            if (item != null && item != Items.AIR) ITEMS.put(key, item);
        } catch (Exception ignored) {}
    }

    public static Item get(String key) { return key == null ? null : ITEMS.get(key); }

    /** Cached stacks: a new ItemStack per frame per slot was pure garbage on a phone. */
    private static final Map<String, ItemStack> STACKS = new LinkedHashMap<>();

    public static ItemStack stack(String key) {
        if (key == null) return ItemStack.EMPTY;
        ItemStack cached = STACKS.get(key);
        if (cached != null) return cached;
        Item i = ITEMS.get(key);
        if (i == null) return ItemStack.EMPTY;
        ItemStack st = new ItemStack(i);
        STACKS.put(key, st);
        return st;
    }

    /** Cached stack for an item that was picked from the game itself (armor, offhand...). */
    public static ItemStack stackOf(Item item) {
        if (item == null || item == Items.AIR) return ItemStack.EMPTY;
        return STACKS.computeIfAbsent("item:" + BuiltInRegistries.ITEM.getKey(item), k -> new ItemStack(item));
    }
}
