package com.example.crystalpvp.ui;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.List;

/** Reads enchantments and stats of one armor piece. */
public final class ArmorInfo {
    public static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    public static final String[] NAMES = {"Helmet", "Chestplate", "Leggings", "Boots"};

    public ItemStack stack = ItemStack.EMPTY;
    public double armor, toughness, knockbackRes;
    public int durability, maxDurability;
    public int protection, blastProtection, otherProtection;
    public final List<String> enchants = new ArrayList<>();
    public final List<Integer> enchantColors = new ArrayList<>();

    /** Explosion protection factor of this piece (Protection x1, Blast Protection x2). */
    public int explosionEpf() { return protection + blastProtection * 2; }

    public static ArmorInfo of(ItemStack st, EquipmentSlot slot) {
        ArmorInfo a = new ArmorInfo();
        a.stack = st;
        if (st.isEmpty()) return a;

        if (st.isDamageableItem()) {
            a.maxDurability = st.getMaxDamage();
            a.durability = a.maxDurability - st.getDamageValue();
        }

        for (Object2IntMap.Entry<Holder<Enchantment>> e : st.getEnchantments().entrySet()) {
            Holder<Enchantment> h = e.getKey();
            int lvl = e.getIntValue();
            a.enchants.add(Enchantment.getFullname(h, lvl).getString());
            int color = Gfx.ACCENT;
            if (h.is(Enchantments.PROTECTION)) { a.protection += lvl; }
            else if (h.is(Enchantments.BLAST_PROTECTION)) { a.blastProtection += lvl; color = Gfx.WARN; }
            else if (h.is(Enchantments.FIRE_PROTECTION) || h.is(Enchantments.PROJECTILE_PROTECTION)) { a.otherProtection += lvl; }
            else if (h.is(Enchantments.MENDING)) { color = Gfx.GOOD; }
            a.enchantColors.add(color);
        }

        ItemAttributeModifiers mods = st.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        mods.forEach(slot, (Holder<Attribute> attr, net.minecraft.world.entity.ai.attributes.AttributeModifier mod) -> {
            if (attr.equals(Attributes.ARMOR)) a.armor += mod.amount();
            else if (attr.equals(Attributes.ARMOR_TOUGHNESS)) a.toughness += mod.amount();
            else if (attr.equals(Attributes.KNOCKBACK_RESISTANCE)) a.knockbackRes += mod.amount();
        });
        return a;
    }

    /** Lines for the info window: {text, ARGB colour}. */
    public List<Object[]> lines(String slotName) {
        List<Object[]> out = new ArrayList<>();
        if (stack.isEmpty()) {
            out.add(new Object[]{slotName, Gfx.TEXT});
            out.add(new Object[]{"Nothing equipped", Gfx.DIM});
            return out;
        }
        out.add(new Object[]{stack.getHoverName().getString(), Gfx.TEXT});
        out.add(new Object[]{slotName, Gfx.DIM});
        if (maxDurability > 0) {
            int pct = Math.round(durability * 100f / maxDurability);
            out.add(new Object[]{"Durability  " + durability + " / " + maxDurability + "  (" + pct + "%)",
                    pct > 50 ? Gfx.GOOD : pct > 20 ? Gfx.WARN : Gfx.BAD});
        }
        if (enchants.isEmpty()) out.add(new Object[]{"No enchantments", Gfx.DIM});
        else for (int i = 0; i < enchants.size(); i++) out.add(new Object[]{"- " + enchants.get(i), enchantColors.get(i)});
        out.add(new Object[]{"", 0});
        out.add(new Object[]{"Armor  +" + fmt(armor) + "   Toughness  +" + fmt(toughness), Gfx.TEXT});
        if (knockbackRes > 0) out.add(new Object[]{"Knockback resistance  +" + Math.round(knockbackRes * 100) + "%", Gfx.TEXT});
        int epf = explosionEpf();
        out.add(new Object[]{"Explosion protection  " + epf + " EPF  (-" + Math.min(20, epf) * 4 + "% max)", epf > 0 ? Gfx.WARN : Gfx.DIM});
        return out;
    }

    private static String fmt(double d) { return d == Math.rint(d) ? String.valueOf((int) d) : String.format("%.1f", d); }
}
