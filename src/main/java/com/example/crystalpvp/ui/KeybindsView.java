package com.example.crystalpvp.ui;

import com.example.crystalpvp.CustomSounds;
import com.example.crystalpvp.Lang;
import com.example.crystalpvp.PvpConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Keybinds tab: save the whole key setup (vanilla + every mod) as a profile and switch between
 * profiles. Each list row has a checkbox (is this key part of the profile?) and its own key button,
 * so a single binding can be changed right here. Conflicts are marked in red.
 */
public final class KeybindsView {
    private static final int ROW = 19;
    private static final int LEFT = 92;

    private final Consumer<String> toast;

    private int selected = -1;
    private int listOffset = 0;
    private float scroll = 0f;
    private boolean editingName = false, capturing = false;
    private String nameBuf = "";
    private KeyMapping captureTarget = null;
    private boolean changedOnly = false;

    private int x0, y0, w0, viewTop, viewH;
    private int[] keyButtonRect = null;
    private final Map<String, Integer> conflictCounts = new LinkedHashMap<>();

    public KeybindsView(Consumer<String> toast) { this.toast = toast; }

    private List<PvpConfig.KbProfile> profiles() { PvpConfig.ensureKbProfiles(); return PvpConfig.I.keybindProfiles; }

    private PvpConfig.KbProfile sel() {
        List<PvpConfig.KbProfile> l = profiles();
        if (selected < 0 || selected >= l.size()) selected = Math.max(0, Math.min(PvpConfig.I.activeKbProfile, l.size() - 1));
        return l.get(selected);
    }

    private static KeyMapping[] mappings() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null || mc.options.keyMappings == null) return new KeyMapping[0];
        return mc.options.keyMappings;
    }

    public boolean typing() { return editingName; }

    public boolean capturing() { return capturing; }

    // ------------------------------------------------------------ geometry
    private int pageX() { return x0 + LEFT + 8; }
    private int pageW() { return w0 - LEFT - 8; }
    private int[] nameRect() { return new int[]{pageX(), y0, pageW(), 18}; }
    private int[] btn(int row, int col, int cols) {
        int gap = 4, bw = (pageW() - gap * (cols - 1)) / cols;
        return new int[]{pageX() + col * (bw + gap), y0 + 22 + row * 20, bw, 16};
    }
    private int[] chip(int i, int n) {
        int gap = 3, bw = (pageW() - gap * (n - 1)) / n;
        return new int[]{pageX() + i * (bw + gap), y0 + 66, bw, 14};
    }
    private int listTop() { return y0 + 96; }
    private int listH() { return Math.max(ROW, viewH - 100); }
    private int rows() { return Math.max(1, listH() / ROW); }

    private List<KeyMapping> shownKeys() {
        List<KeyMapping> out = new ArrayList<>();
        for (KeyMapping km : mappings()) {
            if (!changedOnly || !km.isDefault()) out.add(km);
        }
        return out;
    }

    private static boolean hit(double mx, double my, int[] r) { return Gfx.in(mx, my, r[0], r[1], r[2], r[3]); }

    private void button(GuiGraphics g, Font f, int[] r, String label, boolean hov, int accent) {
        Gfx.glow(g, r[0], r[1], r[2], r[3], 4, accent, hov ? 0.8f : 0f);
        Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 4, hov ? Gfx.CARD_HOVER : Gfx.CARD, hov ? accent : Gfx.BORDER);
        Gfx.textCentered(g, f, label, r[0] + r[2] / 2, r[1] + 4, Gfx.TEXT);
    }

    private static String keyName(KeyMapping km) {
        try { return Component.translatable(km.getName()).getString(); } catch (Exception e) { return km.getName(); }
    }

    private static String keyText(KeyMapping km) {
        try { return km.getTranslatedKeyMessage().getString(); } catch (Exception e) { return "?"; }
    }

    private int conflicts() {
        int n = 0;
        for (int c : conflictCounts.values()) if (c > 1) n += c - 1;
        return n;
    }

    private void buildConflictMap(List<KeyMapping> list) {
        conflictCounts.clear();
        for (KeyMapping km : list) {
            String a = km.saveString();
            if ("key.keyboard.unknown".equals(a)) continue;
            conflictCounts.merge(a, 1, Integer::sum);
        }
    }

    private String conflictLabel(KeyMapping km) {
        String a = km.saveString();
        if ("key.keyboard.unknown".equals(a)) return null;
        return conflictCounts.getOrDefault(a, 0) > 1 ? a : null;
    }

    // ------------------------------------------------------------ render
    public void render(GuiGraphics g, Font f, int x, int y, int w, int h, int mx, int my, float dt, boolean interactive) {
        x0 = x; y0 = y; w0 = w; viewTop = y; viewH = h;
        List<KeyMapping> list = shownKeys();
        buildConflictMap(list);
        List<PvpConfig.KbProfile> all = profiles();
        PvpConfig.KbProfile p = sel();

        // ---- left: profile list (fixed, like the presets tab) ----
        int listTop = y + 18;
        int leftRows = Math.max(1, (h - 96) / 20);
        listOffset = Gfx.clamp(listOffset, 0, Math.max(0, all.size() - leftRows));
        String listTitle = all.size() > leftRows
                ? Lang.s("Profiles") + " " + (listOffset + 1) + "-" + Math.min(all.size(), listOffset + leftRows) + "/" + all.size()
                : Lang.s("Profiles");
        Gfx.text(g, f, listTitle, x0 + 2, y + 3, Gfx.TEXT);
        for (int i = 0; i < leftRows && i + listOffset < all.size(); i++) {
            int idx = i + listOffset;
            int[] r = {x0, listTop + i * 20, LEFT, 18};
            if (r[1] + r[3] <= y || r[1] >= y + h) continue;
            boolean hov = interactive && hit(mx, my, r);
            boolean isSel = idx == selected;
            Gfx.glow(g, r[0], r[1], r[2], r[3], 5, Gfx.ACCENT, isSel ? 0.8f : hov ? 0.4f : 0f);
            Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 5, isSel ? Gfx.ACCENT2 : hov ? Gfx.CARD_HOVER : Gfx.CARD,
                    isSel ? Gfx.ACCENT : Gfx.BORDER);
            String nm = all.get(idx).name;
            while (nm.length() > 1 && f.width(nm) > r[2] - 20) nm = nm.substring(0, nm.length() - 1);
            Gfx.text(g, f, nm, r[0] + 6, r[1] + 5, Gfx.TEXT);
            if (idx == PvpConfig.I.activeKbProfile) Gfx.rrect(g, r[0] + r[2] - 10, r[1] + 7, 4, 4, 2, Gfx.GOOD);
        }
        if (all.size() > leftRows) {
            int trackH = leftRows * 20, maxOff = all.size() - leftRows;
            int th = Math.max(10, Math.round(trackH * leftRows / (float) all.size()));
            int ty = listTop + Math.round((trackH - th) * (listOffset / (float) maxOff));
            Gfx.rrect(g, x0 + LEFT - 2, listTop, 2, trackH, 1, Gfx.alpha(Gfx.BORDER, 0.5f));
            Gfx.rrect(g, x0 + LEFT - 3, ty, 3, th, 1, Gfx.alpha(Gfx.ACCENT, 0.75f));
        }
        int[] nr = {x0, listTop + leftRows * 20 + 2, LEFT, 16};
        button(g, f, nr, Lang.s("+ New"), interactive && hit(mx, my, nr), Gfx.ACCENT);
        Gfx.textScaled(g, f, Lang.s("green dot = active"), x0 + 2, nr[1] + 22, 0.62f, Gfx.DIM);

        // ---- right: name + profile buttons ----
        int[] nm = nameRect();
        Gfx.glow(g, nm[0], nm[1], nm[2], nm[3], 5, Gfx.ACCENT, editingName ? 1f : 0f);
        Gfx.rrectBordered(g, nm[0], nm[1], nm[2], nm[3], 5, Gfx.TRACK, editingName ? Gfx.ACCENT : Gfx.BORDER);
        String shown = editingName ? nameBuf : p.name;
        while (shown.length() > 4 && f.width(shown) > nm[2] - 80) shown = shown.substring(0, shown.length() - 1);
        Gfx.text(g, f, shown + (editingName && (System.nanoTime() / 500_000_000L) % 2 == 0 ? "_" : ""), nm[0] + 6, nm[1] + 5, Gfx.TEXT);
        if (!editingName) Gfx.textScaled(g, f, Lang.s("click to rename"), nm[0] + nm[2] - (int) (f.width(Lang.s("click to rename")) * 0.7f) - 4,
                nm[1] + 6, 0.7f, Gfx.DIM);

        String[] top = {Lang.s("Load"), Lang.s("Save"), Lang.s("Delete")};
        int[] topCol = {Gfx.GOOD, Gfx.ACCENT, Gfx.BAD};
        for (int i = 0; i < 3; i++) { int[] r = btn(0, i, 3); button(g, f, r, top[i], interactive && hit(mx, my, r), topCol[i]); }
        String[] bot = {Lang.s("Export JSON"), Lang.s("Import JSON")};
        for (int i = 0; i < 2; i++) { int[] r = btn(1, i, 2); button(g, f, r, bot[i], interactive && hit(mx, my, r), Gfx.ACCENT); }

        // ---- chips: filter + bulk include ----
        String[] chips = {Lang.s("All keys"), Lang.s("Changed only"), Lang.s("Include all"), Lang.s("Exclude all")};
        for (int i = 0; i < 4; i++) {
            int[] r = chip(i, 4);
            boolean hov = interactive && hit(mx, my, r);
            boolean on = i == 0 && !changedOnly || i == 1 && changedOnly;
            Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 3,
                    on ? Gfx.CARD_HOVER : hov ? Gfx.CARD : Gfx.TRACK, on ? Gfx.ACCENT : Gfx.BORDER);
            Gfx.textScaled(g, f, chips[i], r[0] + 3, r[1] + 4, 0.58f, on ? Gfx.TEXT : Gfx.DIM);
        }
        int cfg = conflicts();
        String ctext = cfg == 0 ? Lang.s("No conflicts") : Lang.s("Conflict") + ": " + cfg;
        Gfx.textScaled(g, f, ctext, pageX() + pageW() - (int) (f.width(ctext) * 0.62f), y0 + 83, 0.62f,
                cfg == 0 ? Gfx.GOOD : Gfx.BAD);

        // ---- the key list ----
        int lt = listTop();
        int lh = listH();
        g.enableScissor(pageX() - 2, lt, pageX() + pageW() + 2, lt + lh);
        float maxScroll = Math.max(0, list.size() * ROW - lh);
        scroll = Gfx.clamp(scroll, 0f, maxScroll);
        keyButtonRect = null;
        for (int i = 0; i < list.size(); i++) {
            int ry = lt + i * ROW - Math.round(scroll);
            if (ry + ROW < lt || ry > lt + lh) continue;
            drawRow(g, f, list.get(i), list, pageX(), ry, pageW(), mx, my, interactive);
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int th = Math.max(16, Math.round(lh * lh / (float) (list.size() * ROW)));
            int ty = lt + Math.round((lh - th) * (scroll / maxScroll));
            Gfx.rrect(g, pageX() + pageW() + 2, lt, 3, lh, 1, Gfx.alpha(Gfx.BORDER, 0.55f));
            Gfx.rrect(g, pageX() + pageW() + 1, ty, 4, th, 1, Gfx.alpha(Gfx.ACCENT, 0.8f));
        }
    }

    private void drawRow(GuiGraphics g, Font f, KeyMapping km, List<KeyMapping> list,
                         int x, int y, int w, int mx, int my, boolean interactive) {
        boolean inc = sel().keys.containsKey(km.getName());
        boolean hov = interactive && Gfx.in(mx, my, x, y, w, ROW - 1);
        if (hov) Gfx.rrectBordered(g, x, y, w, ROW - 1, 4, Gfx.CARD_HOVER, Gfx.alpha(Gfx.ACCENT, 0.5f));
        else Gfx.rrect(g, x, y, w, ROW - 1, 4, Gfx.alpha(Gfx.CARD, 0.55f));

        int[] cb = {x + 4, y + 4, 11, 11};
        Gfx.rrectBordered(g, cb[0], cb[1], cb[2], cb[3], 3, inc ? Gfx.ACCENT2 : Gfx.TRACK, inc ? Gfx.ACCENT : Gfx.BORDER);
        if (inc) Gfx.rrect(g, cb[0] + 3, cb[1] + 3, 5, 5, 1, Gfx.ACCENT);

        String name = keyName(km);
        int keyW = 76;
        int room = w - 22 - keyW - 12;
        while (name.length() > 2 && f.width(name) > room) name = name.substring(0, name.length() - 1);
        Gfx.text(g, f, name, x + 20, y + 5, inc ? Gfx.TEXT : Gfx.DIM);

        // current binding button (click = capture a new key)
        int[] kb = {x + w - keyW - 4, y + 2, keyW, ROW - 5};
        if (hov && Gfx.in(mx, my, kb[0], kb[1], kb[2], kb[3])) keyButtonRect = kb;
        boolean cap = capturing && captureTarget == km;
        boolean cfl = conflictLabel(km) != null;
        int border = cap ? Gfx.WARN : cfl ? Gfx.BAD : hov && Gfx.in(mx, my, kb[0], kb[1], kb[2], kb[3]) ? Gfx.ACCENT : Gfx.BORDER;
        Gfx.rrectBordered(g, kb[0], kb[1], kb[2], kb[3], 4, cap ? Gfx.CARD_HOVER : Gfx.TRACK, border);
        String kt = cap ? Lang.s("Hold a key...") : keyText(km);
        int col = cap ? Gfx.WARN : cfl ? Gfx.BAD : km.isDefault() ? Gfx.TEXT : Gfx.ACCENT;
        while (kt.length() > 3 && f.width(kt) > kb[2] - 6) kt = kt.substring(0, kt.length() - 1);
        Gfx.textCentered(g, f, kt, kb[0] + kb[2] / 2, kb[1] + 4, col);
    }

    // ------------------------------------------------------------ input
    public boolean click(double mx, double my, int button) {
        if (my < viewTop || my >= viewTop + viewH) return false;
        PvpConfig.KbProfile p = sel();
        List<PvpConfig.KbProfile> all = profiles();
        List<KeyMapping> list = shownKeys();

        if (hit(mx, my, nameRect())) {
            if (!editingName) { editingName = true; nameBuf = p.name; capturing = false; }
            return true;
        }
        if (editingName) commitName();
        if (capturing) { capturing = false; captureTarget = null; return true; }

        // key rows: key button first, then the checkbox / row body
        int lt = listTop(), lh = listH();
        if (mx >= pageX() && mx < pageX() + pageW() && my >= lt && my < lt + lh) {
            int index = (int) ((my - lt + scroll) / ROW);
            if (index >= 0 && index < list.size()) {
                KeyMapping km = list.get(index);
                int ry = lt + index * ROW - Math.round(scroll);
                int keyW = 76;
                int[] kb = {pageX() + pageW() - keyW - 4, ry + 2, keyW, ROW - 5};
                if (hit(mx, my, kb)) {
                    capturing = true;
                    captureTarget = km;
                    return true;
                }
                if (button == 0 && my < ry + ROW - 1) {
                    String id = km.getName();
                    if (p.keys.containsKey(id)) p.keys.remove(id);
                    else p.keys.put(id, km.saveString());
                    PvpConfig.save();
                    toast.accept(incMsg(km, p.keys.containsKey(id)));
                    return true;
                }
            }
            return false;
        }

        // left list
        int leftRows = Math.max(1, (viewH - 96) / 20);
        int listTop = viewTop + 18;
        for (int i = 0; i < leftRows && i + listOffset < all.size(); i++) {
            if (hit(mx, my, new int[]{x0, listTop + i * 20, LEFT, 18})) { selected = i + listOffset; return true; }
        }
        int nrY = listTop + leftRows * 20 + 2;
        if (hit(mx, my, new int[]{x0, nrY, LEFT, 16})) {
            PvpConfig.KbProfile np = PvpConfig.captureKb(nextName(all));
            all.add(np);
            selected = all.size() - 1;
            PvpConfig.save();
            toast.accept(Lang.s("Created") + ": \"" + np.name + "\"");
            return true;
        }

        // chips
        if (hit(mx, my, chip(0, 4))) { changedOnly = false; scroll = 0f; return true; }
        if (hit(mx, my, chip(1, 4))) { changedOnly = true; scroll = 0f; return true; }
        if (hit(mx, my, chip(2, 4))) { includeAll(true); return true; }
        if (hit(mx, my, chip(3, 4))) { includeAll(false); return true; }

        if (button != 0) return false;

        if (hit(mx, my, btn(0, 0, 3))) {            // Load
            int n = PvpConfig.applyKb(p);
            PvpConfig.I.activeKbProfile = selected;
            PvpConfig.save();
            toast.accept(Lang.s("Loaded") + " \"" + p.name + "\" (" + n + ")");
            return true;
        }
        if (hit(mx, my, btn(0, 1, 3))) {            // Save current keys into this profile
            saveProfile(p);
            return true;
        }
        if (hit(mx, my, btn(0, 2, 3))) {            // Delete
            if (all.size() <= 1) { toast.accept(Lang.s("At least one profile is required")); return true; }
            String nm = p.name;
            all.remove(selected);
            if (PvpConfig.I.activeKbProfile >= selected && PvpConfig.I.activeKbProfile > 0) PvpConfig.I.activeKbProfile--;
            selected = Math.max(0, selected - 1);
            PvpConfig.save();
            toast.accept(Lang.s("Deleted") + " \"" + nm + "\"");
            return true;
        }
        if (hit(mx, my, btn(1, 0, 2))) { exportProfile(p); return true; }
        if (hit(mx, my, btn(1, 1, 2))) { importFromClipboard(); return true; }
        return false;
    }

    public boolean scroll(double dy, int listHoverX) {
        if (listHoverX >= 0 && listHoverX < x0 + LEFT) {
            listOffset = Gfx.clamp(listOffset - (int) Math.signum(dy), 0, Math.max(0, profiles().size() - Math.max(1, (viewH - 96) / 20)));
            return true;
        }
        List<KeyMapping> list = shownKeys();
        float maxScroll = Math.max(0, list.size() * ROW - listH());
        scroll = Gfx.clamp(scroll - (float) dy * 16f, 0f, maxScroll);
        return true;
    }

    private String incMsg(KeyMapping km, boolean now) {
        return Lang.s(now ? "Added" : "Removed") + ": \"" + keyName(km) + "\"";
    }

    private void includeAll(boolean in) {
        PvpConfig.KbProfile p = sel();
        if (!in) {
            p.keys.clear();
        } else {
            for (KeyMapping km : mappings()) p.keys.put(km.getName(), km.saveString());
        }
        PvpConfig.save();
        toast.accept(in ? Lang.s("Every key is now part of") + " \"" + p.name + "\"" : Lang.s("Profile keeps no keys") + ": \"" + p.name + "\"");
    }

    private String nextName(List<PvpConfig.KbProfile> all) {
        int n = all.size() + 1;
        boolean clash = true;
        while (clash) {
            clash = false;
            for (PvpConfig.KbProfile q : all) if (q.name.equalsIgnoreCase("Profile " + n)) { n++; clash = true; break; }
        }
        return "Profile " + n;
    }

    private void saveProfile(PvpConfig.KbProfile p) {
        PvpConfig.KbProfile cur = PvpConfig.captureKb(p.name);
        Map<String, String> keep = new LinkedHashMap<>();
        for (KeyMapping km : mappings()) {
            if (p.keys.containsKey(km.getName())) {
                String v = cur.keys.get(km.getName());
                if (v != null) keep.put(km.getName(), v);
            }
        }
        if (keep.isEmpty()) {                        // nothing checked: the profile keeps no keys
            p.keys = new LinkedHashMap<>();
        } else {
            p.keys = keep;
        }
        PvpConfig.save();
        toast.accept(Lang.s("Saved the current keys to") + " \"" + p.name + "\" (" + p.keys.size() + ")");
    }

    private void bind(InputConstants.Key key) {
        if (captureTarget == null) { capturing = false; return; }
        KeyMapping km = captureTarget;
        try {
            km.setKey(key);
            KeyMapping.resetMapping();
            Minecraft mc = Minecraft.getInstance();
            if (mc.options != null) mc.options.save();
            PvpConfig.KbProfile p = sel();
            if (p.keys.containsKey(km.getName())) p.keys.put(km.getName(), km.saveString());
            PvpConfig.save();
            toast.accept(keyName(km) + " = " + keyText(km));
        } catch (Exception e) {
            toast.accept(Lang.s("Could not set that key"));
        }
        capturing = false;
        captureTarget = null;
    }

    // ---- text editing / key capture ----
    private void commitName() {
        String n = nameBuf.trim();
        if (!n.isEmpty()) { sel().name = n.length() > 24 ? n.substring(0, 24) : n; PvpConfig.save(); }
        editingName = false;
    }

    public boolean keyPressed(KeyEvent e) {
        if (capturing) {
            if (e.isEscape()) { capturing = false; captureTarget = null; return true; }
            int k = e.key();
            if (k == InputConstants.KEY_DELETE || k == InputConstants.KEY_BACKSPACE) {
                bind(InputConstants.UNKNOWN);
            } else if (k != GLFW.GLFW_KEY_UNKNOWN) {
                bind(InputConstants.Type.KEYSYM.getOrCreate(k));
            }
            return true;
        }
        if (!editingName) return false;
        if (e.isEscape()) { editingName = false; return true; }
        if (e.isConfirmation()) { commitName(); return true; }
        if (e.key() == InputConstants.KEY_BACKSPACE && !nameBuf.isEmpty()) nameBuf = nameBuf.substring(0, nameBuf.length() - 1);
        return true;
    }

    public boolean charTyped(CharacterEvent e) {
        if (!editingName || !e.isAllowedChatCharacter() || nameBuf.length() >= 24) return editingName;
        nameBuf += e.codepointAsString();
        return true;
    }

    public void stopTyping() {
        if (editingName) commitName();
        capturing = false;
        captureTarget = null;
    }

    // ---- export / import ----
    private void exportProfile(PvpConfig.KbProfile p) {
        String json = PvpConfig.kbToJson(p);
        Minecraft mc = Minecraft.getInstance();
        mc.keyboardHandler.setClipboard(json);
        String where = "clipboard";
        try {
            Path dir = CustomSounds.folder().getParent().resolve("keybinds");
            Files.createDirectories(dir);
            String safe = p.name.replaceAll("[^A-Za-z0-9._-]", "_");
            Files.writeString(dir.resolve(safe + ".json"), json);
            where = "clipboard + config/crystalpvp/keybinds/" + safe + ".json";
        } catch (Exception ignored) {}
        toast.accept(Lang.s("Exported to") + " " + where);
    }

    private void importFromClipboard() {
        PvpConfig.KbProfile np = PvpConfig.kbFromJson(Minecraft.getInstance().keyboardHandler.getClipboard());
        if (np == null) { toast.accept(Lang.s("Clipboard does not contain a valid keybind profile")); return; }
        List<PvpConfig.KbProfile> all = profiles();
        String base = np.name;
        int n = 2;
        boolean clash = true;
        while (clash) {
            clash = false;
            for (PvpConfig.KbProfile q : all) if (q.name.equalsIgnoreCase(np.name)) { np.name = base + " " + n++; clash = true; break; }
        }
        all.add(np);
        selected = all.size() - 1;
        PvpConfig.save();
        toast.accept(Lang.s("Imported") + ": \"" + np.name + "\" - " + Lang.s("Load"));
    }
}
