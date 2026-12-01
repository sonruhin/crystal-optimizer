package com.example.crystalpvp;

/** Sound groups that get their own control block. */
public enum SoundCat {
    TOTEM("Totem Pop Sound", "Played when a totem of undying pops.", "sound",
            "item.totem.use", "totem pop undying"),
    ANCHOR_EXPLODE("Anchor Explosion Sound", "Explosion of a Respawn Anchor.", "anchor_explode",
            "entity.generic.explode", "anchor explosion explode boom"),
    CRYSTAL_EXPLODE("Crystal Explosion Sound", "Explosion of an End Crystal.", "crystal_break",
            "entity.generic.explode", "crystal explosion explode boom"),
    ANCHOR_CHARGE("Anchor Charge Sound", "Played when glowstone fills an anchor.", "anchor_charge",
            "block.respawn_anchor.charge", "anchor charge fill glowstone"),
    OTHER("Other Crystal Sounds", "Anchor deplete/ambient/spawn and player attack sounds.", "sound",
            "block.respawn_anchor.deplete", "other misc attack hit deplete ambient spawn");

    public final String label, description, icon, previewId, keywords;

    SoundCat(String label, String description, String icon, String previewId, String keywords) {
        this.label = label; this.description = description; this.icon = icon;
        this.previewId = previewId; this.keywords = keywords;
    }

    /**
     * Decides which group a played sound belongs to.
     * Both explosions use "entity.generic.explode"; they are told apart by position:
     * an anchor explodes at its block centre (y has a .5 fraction), a crystal sits on top of a block (whole y).
     */
    public static SoundCat classify(String path, double y) {
        switch (path) {
            case "item.totem.use": return TOTEM;
            case "block.respawn_anchor.charge": return ANCHOR_CHARGE;
            case "block.respawn_anchor.deplete":
            case "block.respawn_anchor.ambient":
            case "block.respawn_anchor.set_spawn":
            case "entity.player.attack.crit":
            case "entity.player.attack.strong":
            case "entity.player.attack.weak":
            case "entity.player.attack.knockback":
            case "entity.player.attack.sweep":
            case "entity.player.attack.nodamage":
                return OTHER;
            case "entity.generic.explode": {
                double f = y - Math.floor(y);
                if (Math.abs(f - 0.5) < 0.06) return ANCHOR_EXPLODE;
                if (f < 0.06 || f > 0.94) return CRYSTAL_EXPLODE;
                return null; // TNT, creepers etc. are left alone
            }
            default: return null;
        }
    }
}
