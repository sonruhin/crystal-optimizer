package com.example.crystalpvp.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** Inspector tab: detailed analysis of the four armor pieces plus totals. */
public final class InspectorView {
    private final float[] hover = new float[4];

    public void render(GuiGraphics g, Font f, int x, int y, int w, int h, int mx, int my, float dt, boolean interactive) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            Gfx.text(g, f, "Join a world to inspect your armor.", x + 4, y + 10, Gfx.DIM);
            return;
        }
        int cardH = 46, gap = 4;
        int epfTotal = 0, protTotal = 0;
        for (int i = 0; i < 4; i++) {
            ArmorInfo a = ArmorInfo.of(p.getItemBySlot(ArmorInfo.SLOTS[i]), ArmorInfo.SLOTS[i]);
            epfTotal += a.explosionEpf();
            int cy = y + i * (cardH + gap);
            boolean hov = interactive && Gfx.in(mx, my, x, cy, w, cardH);
            hover[i] = Gfx.approach(hover[i], hov ? 1f : 0f, dt, 14f);
            Gfx.glow(g, x, cy, w, cardH, 6, Gfx.ACCENT, hover[i] * 0.8f);
            Gfx.rrectBordered(g, x, cy, w, cardH, 6, Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, hover[i]), Gfx.mix(Gfx.BORDER, Gfx.ACCENT, hover[i] * 0.7f));

            ItemStack st = a.stack;
            if (!st.isEmpty()) g.renderItem(st, x + 8, cy + 6);
            Gfx.text(g, f, ArmorInfo.NAMES[i], x + 30, cy + 5, Gfx.TEXT);
            if (st.isEmpty()) { Gfx.textScaled(g, f, "Nothing equipped", x + 30, cy + 18, 0.8f, Gfx.DIM); continue; }

            String name = st.getHoverName().getString();
            Gfx.textScaled(g, f, name, x + 30, cy + 16, 0.75f, Gfx.DIM);
            String stats = "Armor " + (int) a.armor + "  Tough " + (int) a.toughness + "  EPF " + a.explosionEpf();
            Gfx.textScaled(g, f, stats, x + w - 8 - (int) (f.width(stats) * 0.75f), cy + 6, 0.75f, Gfx.TEXT);

            // enchantments on one line
            StringBuilder sb = new StringBuilder();
            for (String e : a.enchants) { if (sb.length() > 0) sb.append(", "); sb.append(e); }
            String ench = a.enchants.isEmpty() ? "No enchantments" : sb.toString();
            int maxW = (int) ((w - 38) / 0.7f);
            while (ench.length() > 3 && f.width(ench) > maxW) ench = ench.substring(0, ench.length() - 4) + "...";
            Gfx.textScaled(g, f, ench, x + 30, cy + 27, 0.7f, a.enchants.isEmpty() ? Gfx.DIM : Gfx.ACCENT);

            // durability bar
            if (a.maxDurability > 0) {
                float frac = a.durability / (float) a.maxDurability;
                int bw = w - 38;
                Gfx.rrect(g, x + 30, cy + 38, bw, 4, 2, Gfx.TRACK);
                Gfx.rrect(g, x + 30, cy + 38, Math.max(2, Math.round(bw * frac)), 4, 2,
                        frac > 0.5f ? Gfx.GOOD : frac > 0.2f ? Gfx.WARN : Gfx.BAD);
            }
        }

        // totals
        int ty = y + 4 * (cardH + gap);
        double tough = p.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        int armor = p.getArmorValue();
        int epf = Math.min(20, epfTotal);
        Gfx.rrectBordered(g, x, ty, w, 34, 6, Gfx.CARD, Gfx.BORDER);
        Gfx.text(g, f, "Total   Armor " + armor + "/20   Toughness " + (int) tough, x + 8, ty + 5, Gfx.TEXT);
        Gfx.textScaled(g, f, "Explosion protection " + epf + "/20 EPF  =  up to " + (epf * 4) + "% less crystal/anchor damage (before armor)",
                x + 8, ty + 19, 0.7f, epf >= 16 ? Gfx.GOOD : epf >= 8 ? Gfx.WARN : Gfx.BAD);
    }
}
