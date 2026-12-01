package com.example.crystalpvp;

/**
 * Independent speed parameters. Each one is stored separately in the config and never combined with another.
 * Speed is a percentage: 0% = vanilla behaviour, 100% = no client side delay.
 * vanillaDelay is the vanilla client delay in ticks (0 for the item switch, which is an animation).
 */
public enum Speed {
    CRYSTAL_BREAK("Crystal Break Speed",
            "Shortens the miss penalty (10t) when you swing at a crystal.",
            "crystal_break", 100, 10, "crystal break explode hit attack miss"),
    OBSIDIAN_PLACE("Obsidian Placement Speed",
            "Delay between placing obsidian blocks while holding right click.",
            "obsidian", 100, 4, "obsidian place block"),
    GLOWSTONE_PLACE("Glowstone Placement Speed",
            "Delay between placing glowstone blocks.",
            "glowstone", 100, 4, "glowstone place block"),
    ANCHOR_CHARGE("Anchor Charge Speed",
            "Delay between filling a Respawn Anchor with glowstone.",
            "anchor_charge", 100, 4, "anchor charge fill glowstone"),
    ANCHOR_PLACE("Anchor Placement Speed",
            "Delay between placing Respawn Anchors.",
            "anchor_place", 100, 4, "anchor place respawn"),
    ANCHOR_EXPLODE("Anchor Detonation Speed",
            "Delay between manually exploding a charged anchor.",
            "anchor_explode", 100, 4, "anchor explode detonate blow manual"),
    ITEM_SWITCH("Item Switch Speed",
            "How fast the held item swaps when you change slots.",
            "item_switch", 100, 0, "item slot switch swap hotbar hand animation"),
    CRYSTAL_PLACE("End Crystal Placement Speed",
            "Extra: delay between placing End Crystals.",
            "crystal_break", 100, 4, "end crystal place");

    public final String label, description, icon, keywords;
    public final int def, vanillaDelay;

    Speed(String label, String description, String icon, int def, int vanillaDelay, String keywords) {
        this.label = label; this.description = description; this.icon = icon;
        this.def = def; this.vanillaDelay = vanillaDelay; this.keywords = keywords;
    }

    /** Resulting delay in ticks for the given speed percentage. */
    public int delayTicks(int percent) {
        return Math.round(vanillaDelay * (1f - percent / 100f));
    }
}
