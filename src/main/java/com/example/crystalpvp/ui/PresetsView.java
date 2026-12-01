package com.example.crystalpvp.ui;

import com.example.crystalpvp.CustomSounds;
import com.example.crystalpvp.InventoryManager;
import com.example.crystalpvp.ItemPalette;
import com.example.crystalpvp.PvpConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Presets tab: create / rename / save / load / delete profiles, edit the visual inventory layout,
 * export / import as JSON (clipboard + file), auto sort toggle and one-click arrange.
 */
public final class PresetsView {
    private static final int SLOT = 18;
    private final Consumer<String> toast;

    private int selected = -1;
    private String brush = "END_CRYSTAL";           // "" = eraser
    private boolean editingName = false;
    private String nameBuf = "";
    private int listOffset = 0;
    private float scrollY = 0f;
    private int viewH = 0, contentH = 0;
    private int x0, y0, w0;                         // view origin (with scroll applied to y0)

    public PresetsView(Consumer<String> toast) { this.toast = toast; }

    private List<PvpConfig.Preset> presets() { PvpConfig.ensurePreset(); return PvpConfig.I.presets; }
    private PvpConfig.Preset sel() {
        List<PvpConfig.Preset> l = presets();
        if (selected < 0 || selected >= l.size()) selected = Math.max(0, Math.min(PvpConfig.I.activePreset, l.size() - 1));
        return l.get(selected);
    }

    public boolean typing() { return editingName; }

    // ------------------------------------------------------------ geometry
    private int leftW() { return 92; }
    private int rx() { return x0 + leftW() + 8; }
    private int[] nameRect() { return new int[]{rx(), y0, w0 - leftW() - 8, 18}; }
    private int[] btn(int row, int col, int cols) {
        int total = w0 - leftW() - 8;
        int gap = 4, bw = (total - gap * (cols - 1)) / cols;
        return new int[]{rx() + col * (bw + gap), y0 + 22 + row * 20, bw, 16};
    }
    private int gridX() { return rx(); }
    private int gridY() { return y0 + 70; }
    private int[] slotRect(int idx) {
        if (idx == 36) return new int[]{gridX() + 9 * SLOT + 8, gridY() + 3 * SLOT + 4, SLOT, SLOT};
        int col = idx % 9;
        int y = idx <= 8 ? gridY() + 3 * SLOT + 4 : gridY() + ((idx - 9) / 9) * SLOT; // hotbar = bottom row
        return new int[]{gridX() + col * SLOT, y, SLOT, SLOT};
    }
    private int paletteY() { return gridY() + 4 * SLOT + 4 + 16; }
    private int[] paletteRect(int i) { return new int[]{rx() + (i % 9) * SLOT, paletteY() + (i / 9) * SLOT, SLOT, SLOT}; }
    private int paletteRows() { return Math.max(1, (ItemPalette.ITEMS.size() + 1 + 8) / 9); }
    private int bottomY() { return paletteY() + paletteRows() * SLOT + 8; }

    private static boolean hit(double mx, double my, int[] r) { return Gfx.in(mx, my, r[0], r[1], r[2], r[3]); }

    private void button(GuiGraphics g, Font f, int[] r, String label, boolean hov, int accent) {
        Gfx.glow(g, r[0], r[1], r[2], r[3], 4, accent, hov ? 0.8f : 0f);
        Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 4, hov ? Gfx.CARD_HOVER : Gfx.CARD, hov ? accent : Gfx.BORDER);
        Gfx.textCentered(g, f, label, r[0] + r[2] / 2, r[1] + 4, Gfx.TEXT);
    }

    // ------------------------------------------------------------ render
    public void render(GuiGraphics g, Font f, int x, int y, int w, int h, int mx, int my, float dt, boolean interactive) {
        viewH = h;
        int fullH = 70 + 4 * SLOT + 4 + 16 + paletteRows() * SLOT + 8 + 22;
        contentH = Math.max(fullH, 120);
        float maxScroll = Math.max(0, contentH - h);
        scrollY = Gfx.clamp(scrollY, 0f, maxScroll);
        x0 = x; y0 = y - Math.round(scrollY); w0 = w;

        PvpConfig.Preset p = sel();
        List<PvpConfig.Preset> all = presets();

        // ---- left: preset list ----
        Gfx.text(g, f, "Presets", x0 + 2, y0 + 3, Gfx.TEXT);
        int rows = Math.max(1, Math.min(all.size(), 9));
        listOffset = Gfx.clamp(listOffset, 0, Math.max(0, all.size() - rows));
        for (int i = 0; i < rows && i + listOffset < all.size(); i++) {
            int idx = i + listOffset;
            int[] r = {x0, y0 + 18 + i * 20, leftW(), 18};
            boolean hov = interactive && hit(mx, my, r);
            boolean isSel = idx == selected;
            Gfx.glow(g, r[0], r[1], r[2], r[3], 5, Gfx.ACCENT, isSel ? 0.8f : hov ? 0.4f : 0f);
            Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 5, isSel ? Gfx.ACCENT2 : hov ? Gfx.CARD_HOVER : Gfx.CARD, isSel ? Gfx.ACCENT : Gfx.BORDER);
            String nm = all.get(idx).name;
            while (nm.length() > 1 && f.width(nm) > r[2] - 20) nm = nm.substring(0, nm.length() - 1);
            Gfx.text(g, f, nm, r[0] + 6, r[1] + 5, Gfx.TEXT);
            if (idx == PvpConfig.I.activePreset) Gfx.rrect(g, r[0] + r[2] - 10, r[1] + 7, 4, 4, 2, Gfx.GOOD);
        }
        int[] nr = {x0, y0 + 18 + rows * 20 + 2, leftW(), 16};
        button(g, f, nr, "+ New", interactive && hit(mx, my, nr), Gfx.ACCENT);
        Gfx.textScaled(g, f, "green dot = active", x0 + 2, nr[1] + 22, 0.7f, Gfx.DIM);
        int[] de = {x0, nr[1] + 34, leftW(), 18};
        button(g, f, de, "Drop: " + (PvpConfig.I.dropExtras ? "ON" : "OFF"),
                interactive && hit(mx, my, de), PvpConfig.I.dropExtras ? Gfx.BAD : Gfx.ACCENT);
        Gfx.textScaled(g, f, "throw unused items", x0 + 2, de[1] + 20, 0.6f, Gfx.DIM);

        // ---- right: name + buttons ----
        int[] nm = nameRect();
        Gfx.glow(g, nm[0], nm[1], nm[2], nm[3], 5, Gfx.ACCENT, editingName ? 1f : 0f);
        Gfx.rrectBordered(g, nm[0], nm[1], nm[2], nm[3], 5, Gfx.TRACK, editingName ? Gfx.ACCENT : Gfx.BORDER);
        String shown = editingName ? nameBuf : p.name;
        while (shown.length() > 4 && f.width(shown) > nm[2] - 80) shown = shown.substring(0, shown.length() - 1);
        Gfx.text(g, f, shown + (editingName && (System.nanoTime() / 500_000_000L) % 2 == 0 ? "_" : ""), nm[0] + 6, nm[1] + 5, Gfx.TEXT);
        if (!editingName) Gfx.textScaled(g, f, "click to rename", nm[0] + nm[2] - 62, nm[1] + 6, 0.7f, Gfx.DIM);

        String[] top = {"Load", "Save", "Delete"};
        int[] topCol = {Gfx.GOOD, Gfx.ACCENT, Gfx.BAD};
        for (int i = 0; i < 3; i++) { int[] r = btn(0, i, 3); button(g, f, r, top[i], interactive && hit(mx, my, r), topCol[i]); }
        String[] bot = {"Export JSON", "Import JSON"};
        for (int i = 0; i < 2; i++) { int[] r = btn(1, i, 2); button(g, f, r, bot[i], interactive && hit(mx, my, r), Gfx.ACCENT); }

        // ---- inventory map ----
        Gfx.textScaled(g, f, "Inventory layout  (left click = place, right click = clear)", rx(), y0 + 62, 0.72f, Gfx.DIM);
        for (int idx = 0; idx <= 36; idx++) {
            int[] sr = slotRect(idx);
            if (sr[1] + SLOT < y0 || sr[1] > y0 + viewH) continue;   // off-screen: skip the draw work
            drawSlot(g, f, idx, p, mx, my, interactive);
        }
        Gfx.textScaled(g, f, "offhand", slotRect(36)[0] - 2, slotRect(36)[1] + SLOT + 1, 0.6f, Gfx.DIM);
        Gfx.textScaled(g, f, "hotbar", gridX() + 2, slotRect(0)[1] - 7, 0.6f, Gfx.DIM);

        // ---- palette ----
        Gfx.textScaled(g, f, "Brush", rx(), paletteY() - 9, 0.72f, Gfx.DIM);
        int n = 0;
        for (String key : ItemPalette.ITEMS.keySet()) {
            int[] r = paletteRect(n++);
            if (r[1] + SLOT < y0 || r[1] > y0 + viewH) continue;   // off-screen: skip 159 item slots
            boolean hov = interactive && hit(mx, my, r), on = key.equals(brush);
            Gfx.glow(g, r[0], r[1], r[2] - 1, r[3] - 1, 3, Gfx.ACCENT, on ? 0.9f : hov ? 0.4f : 0f);
            Gfx.rrectBordered(g, r[0], r[1], r[2] - 1, r[3] - 1, 3, on ? Gfx.CARD_HOVER : Gfx.TRACK, on ? Gfx.ACCENT : Gfx.BORDER);
            g.renderItem(ItemPalette.stack(key), r[0] + 1, r[1] + 1);
            if (hov) g.setTooltipForNextFrame(f, ItemPalette.stack(key), mx, my);
        }
        int[] er = paletteRect(n);
        boolean eraser = brush.isEmpty(), eh = interactive && hit(mx, my, er);
        Gfx.rrectBordered(g, er[0], er[1], er[2] - 1, er[3] - 1, 3, eraser ? Gfx.CARD_HOVER : Gfx.TRACK, eraser ? Gfx.BAD : eh ? Gfx.ACCENT : Gfx.BORDER);
        Gfx.textCentered(g, f, "x", er[0] + er[2] / 2, er[1] + 5, Gfx.BAD);

        // ---- bottom: auto sort + arrange ----
        int by = bottomY();
        int[] as = {rx(), by, (w0 - leftW() - 12) / 2, 16};
        int[] ar = {rx() + as[2] + 4, by, as[2], 16};
        button(g, f, as, "Auto Sort: " + (PvpConfig.I.autoSort ? "ON" : "OFF"), interactive && hit(mx, my, as), PvpConfig.I.autoSort ? Gfx.GOOD : Gfx.ACCENT);
        String q = InventoryManager.queued() > 0 ? " (" + InventoryManager.queued() + ")" : "";
        button(g, f, ar, "Arrange Now" + q, interactive && hit(mx, my, ar), Gfx.WARN);

        // scroll hint when the view is taller than the area
        if (maxScroll > 0) {
            int th = Math.max(16, Math.round(h * h / (float) contentH));
            int ty = y + Math.round((h - th) * (scrollY / maxScroll));
            Gfx.rrect(g, x + w + 2, ty, 3, th, 1, Gfx.alpha(Gfx.ACCENT, 0.6f));
        }
    }

    private void drawSlot(GuiGraphics g, Font f, int idx, PvpConfig.Preset p, int mx, int my, boolean interactive) {
        int[] r = slotRect(idx);
        boolean hov = interactive && hit(mx, my, r);
        String key = p.layout != null && idx < p.layout.length ? p.layout[idx] : null;
        Gfx.glow(g, r[0], r[1], r[2] - 1, r[3] - 1, 3, Gfx.ACCENT, hov ? 0.7f : 0f);
        Gfx.rrectBordered(g, r[0], r[1], r[2] - 1, r[3] - 1, 3, hov ? Gfx.CARD_HOVER : Gfx.TRACK, hov ? Gfx.ACCENT : Gfx.BORDER);
        if (key != null) {
            ItemStack st = ItemPalette.stack(key);
            g.renderItem(st, r[0] + 1, r[1] + 1);
            if (hov) g.setTooltipForNextFrame(f, st, mx, my);
        }
        if (idx <= 8) Gfx.textScaled(g, f, String.valueOf(idx + 1), r[0] + 2, r[1] + 1, 0.6f, Gfx.DIM);
    }

    // ------------------------------------------------------------ input
    public boolean click(double mx, double my, int button) {
        PvpConfig.Preset p = sel();
        List<PvpConfig.Preset> all = presets();

        if (hit(mx, my, nameRect())) {
            if (!editingName) { editingName = true; nameBuf = p.name; }
            return true;
        }
        if (editingName) commitName();

        // inventory slots
        for (int idx = 0; idx <= 36; idx++) {
            if (hit(mx, my, slotRect(idx))) {
                if (p.layout == null || p.layout.length < 37) p.layout = new String[37];
                p.layout[idx] = (button == 1 || brush.isEmpty()) ? null : brush;
                PvpConfig.save();
                return true;
            }
        }
        // palette
        int n = 0;
        for (String key : ItemPalette.ITEMS.keySet()) {
            if (hit(mx, my, paletteRect(n++))) { brush = key; return true; }
        }
        if (hit(mx, my, paletteRect(n))) { brush = ""; return true; }

        if (button != 0) return false;

        // list
        int rows = Math.max(1, Math.min(all.size(), 9));
        for (int i = 0; i < rows && i + listOffset < all.size(); i++) {
            if (hit(mx, my, new int[]{x0, y0 + 18 + i * 20, leftW(), 18})) { selected = i + listOffset; return true; }
        }
        int nrY = y0 + 18 + rows * 20 + 2;
        if (hit(mx, my, new int[]{x0, nrY, leftW(), 16})) {
            PvpConfig.Preset np = PvpConfig.capture("Preset " + (all.size() + 1), p.layout);
            all.add(np);
            selected = all.size() - 1;
            PvpConfig.save();
            toast.accept("Created \"" + np.name + "\" from the current settings");
            return true;
        }
        if (hit(mx, my, new int[]{x0, nrY + 34, leftW(), 18})) {
            PvpConfig.I.dropExtras = !PvpConfig.I.dropExtras;
            PvpConfig.save();
            toast.accept(PvpConfig.I.dropExtras
                    ? "Drop Extras ON - Arrange Now throws items that are not in the preset"
                    : "Drop Extras OFF - extra items stay in the inventory");
            return true;
        }

        if (hit(mx, my, btn(0, 0, 3))) {            // Load
            PvpConfig.applyPreset(p);
            PvpConfig.I.activePreset = selected;
            PvpConfig.save();
            Minecraft mc = Minecraft.getInstance();
            if (PvpConfig.I.dropExtras && mc.player != null) {
                int ops = InventoryManager.arrangeNow(mc);
                int drops = InventoryManager.lastDrops();
                toast.accept("Activated \"" + p.name + "\""
                        + (drops > 0 ? " - dropping " + drops + " unused stack(s)" : "")
                        + (ops > 0 ? " (" + ops + " clicks)" : ""));
            } else {
                toast.accept("Loaded \"" + p.name + "\"");
            }
            return true;
        }
        if (hit(mx, my, btn(0, 1, 3))) {            // Save current settings into this preset
            PvpConfig.Preset np = PvpConfig.capture(p.name, p.layout);
            all.set(selected, np);
            PvpConfig.save();
            toast.accept("Saved current settings to \"" + p.name + "\"");
            return true;
        }
        if (hit(mx, my, btn(0, 2, 3))) {            // Delete
            if (all.size() <= 1) { toast.accept("At least one preset is required"); return true; }
            String nm = p.name;
            all.remove(selected);
            if (PvpConfig.I.activePreset >= selected && PvpConfig.I.activePreset > 0) PvpConfig.I.activePreset--;
            selected = Math.max(0, selected - 1);
            PvpConfig.save();
            toast.accept("Deleted \"" + nm + "\"");
            return true;
        }
        if (hit(mx, my, btn(1, 0, 2))) { export(p); return true; }
        if (hit(mx, my, btn(1, 1, 2))) { importFromClipboard(); return true; }

        int by = bottomY();
        int half = (w0 - leftW() - 12) / 2;
        if (hit(mx, my, new int[]{rx(), by, half, 16})) { PvpConfig.I.autoSort = !PvpConfig.I.autoSort; PvpConfig.save(); return true; }
        if (hit(mx, my, new int[]{rx() + half + 4, by, half, 16})) {
            PvpConfig.I.activePreset = selected; // arrange uses the preset that is shown
            PvpConfig.save();
            int ops = InventoryManager.arrangeNow(Minecraft.getInstance());
            int drops = InventoryManager.lastDrops();
            if (ops == 0 && drops == 0) toast.accept("Inventory already matches \"" + p.name + "\"");
            else toast.accept("Arranging with \"" + p.name + "\" (" + ops + " clicks"
                    + (drops > 0 ? ", " + drops + " extras dropped" : "") + ")");
            return true;
        }
        return false;
    }

    public boolean scroll(double dy, int listHoverX) {
        if (listHoverX >= 0 && listHoverX < x0 + leftW()) {
            listOffset = Gfx.clamp(listOffset - (int) Math.signum(dy), 0, Math.max(0, presets().size() - 9));
            return true;
        }
        scrollY = Gfx.clamp(scrollY - (float) dy * 16f, 0f, Math.max(0, contentH - viewH));
        return true;
    }

    // ---- text editing (rename) ----
    private void commitName() {
        String n = nameBuf.trim();
        if (!n.isEmpty()) { sel().name = n.length() > 24 ? n.substring(0, 24) : n; PvpConfig.save(); }
        editingName = false;
    }

    public boolean keyPressed(KeyEvent e) {
        if (!editingName) return false;
        if (e.isEscape()) { editingName = false; return true; }
        if (e.isConfirmation()) { commitName(); return true; }
        if (e.key() == 259 && !nameBuf.isEmpty()) nameBuf = nameBuf.substring(0, nameBuf.length() - 1); // backspace
        return true;
    }

    public boolean charTyped(CharacterEvent e) {
        if (!editingName || !e.isAllowedChatCharacter() || nameBuf.length() >= 24) return editingName;
        nameBuf += e.codepointAsString();
        return true;
    }

    public void stopTyping() { if (editingName) commitName(); }

    // ---- export / import ----
    private void export(PvpConfig.Preset p) {
        String json = PvpConfig.presetToJson(p);
        Minecraft mc = Minecraft.getInstance();
        mc.keyboardHandler.setClipboard(json);
        String where = "clipboard";
        try {
            Path dir = CustomSounds.folder().getParent().resolve("presets");
            Files.createDirectories(dir);
            String safe = p.name.replaceAll("[^A-Za-z0-9._-]", "_");
            Files.writeString(dir.resolve(safe + ".json"), json);
            where = "clipboard + config/crystalpvp/presets/" + safe + ".json";
        } catch (Exception ignored) {}
        toast.accept("Exported to " + where);
    }

    private void importFromClipboard() {
        PvpConfig.Preset np = PvpConfig.presetFromJson(Minecraft.getInstance().keyboardHandler.getClipboard());
        if (np == null) { toast.accept("Clipboard does not contain a valid preset JSON"); return; }
        List<PvpConfig.Preset> all = presets();
        String base = np.name;
        int n = 2;
        boolean clash = true;
        while (clash) {
            clash = false;
            for (PvpConfig.Preset q : all) if (q.name.equalsIgnoreCase(np.name)) { np.name = base + " " + n++; clash = true; break; }
        }
        all.add(np);
        selected = all.size() - 1;
        PvpConfig.save();
        toast.accept("Imported \"" + np.name + "\" (press Load to apply it)");
    }
}
