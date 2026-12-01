package com.example.crystalpvp.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Textures tab: lists the resource packs installed in .minecraft/resourcepacks and switches them on/off
 * with one click, so the cPvP block/item/HUD textures (obsidian, anchor, crystal, swords...) can be changed fast.
 */
public final class PacksView {
    private static final int ROW = 24;
    private final Consumer<String> toast;

    private int x0, y0, w0, h0;
    private int scroll = 0;
    private List<Pack> cached = null;
    private float[] hover = new float[0];
    private long lastCheck = 0L;
    private String folderSig = "";

    public PacksView(Consumer<String> toast) { this.toast = toast; }

    private static PackRepository repo() { return Minecraft.getInstance().getResourcePackRepository(); }

    /** Drops the cached list so the next frame rescans the resourcepacks folder. */
    public void invalidate() { cached = null; folderSig = ""; lastCheck = 0L; }

    private void rebuild() {
        List<Pack> out = new ArrayList<>();
        for (Pack p : repo().getAvailablePacks()) {
            String id = p.getId();
            if (id == null) continue;
            if (id.startsWith("file/") || id.startsWith("folder/")) out.add(p);
        }
        out.sort(Comparator.comparing(Pack::getId, String.CASE_INSENSITIVE_ORDER));
        cached = out;
        if (hover.length != out.size()) hover = new float[out.size()];
    }

    /** Cheap fingerprint of the resourcepacks folder: names, sizes and modification times. */
    private static String scanFolderSig() {
        Path dir = packDir();
        if (!Files.isDirectory(dir)) return "";
        StringBuilder sb = new StringBuilder();
        try (var stream = Files.list(dir)) {
            List<Path> entries = stream
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .toList();
            for (Path p : entries) {
                String n = p.getFileName().toString();
                long mod;
                try { mod = Files.getLastModifiedTime(p).toMillis(); } catch (Exception e) { mod = 0L; }
                if (Files.isDirectory(p)) {
                    sb.append(n).append("/dir/").append(mod).append(';');
                } else if (n.toLowerCase(Locale.ROOT).endsWith(".zip")) {
                    long size;
                    try { size = Files.size(p); } catch (Exception e) { size = 0L; }
                    sb.append(n).append('/').append(size).append('/').append(mod).append(';');
                }
            }
        } catch (Exception ignored) {}
        return sb.toString();
    }

    /**
     * Checks the folder every 2 seconds while the tab is open and only rescans the pack repository
     * when something actually changed, so a pack dropped in while playing shows up without a
     * restart and without a hitch every time.
     */
    private List<Pack> packs() {
        long now = System.currentTimeMillis();
        if (cached == null || now - lastCheck > 2000L) {
            lastCheck = now;
            String sig = scanFolderSig();
            if (cached == null || !sig.equals(folderSig)) {
                folderSig = sig;
                repo().reload();   // same rescan the vanilla resource pack screen does
                rebuild();
            }
        }
        return cached;
    }

    private static Path packDir() {
        try { return FabricLoader.getInstance().getGameDir().resolve("resourcepacks"); }
        catch (Exception e) { return Path.of("resourcepacks"); }
    }

    private static String packFolder() { return packDir().toString(); }

    private static String pretty(String id) {
        String s = id;
        int slash = s.indexOf('/');
        if (slash >= 0) s = s.substring(slash + 1);
        if (s.toLowerCase(Locale.ROOT).endsWith(".zip")) s = s.substring(0, s.length() - 4);
        return s.replace('_', ' ');
    }

    private static boolean selected(String id) {
        for (String s : repo().getSelectedIds()) if (s.equals(id)) return true;
        return false;
    }

    private void apply(List<String> ids, String message) {
        Minecraft mc = Minecraft.getInstance();
        PackRepository repo = repo();
        repo.setSelected(ids);
        mc.options.updateResourcePacks(repo);
        mc.options.save();
        mc.reloadResourcePacks();
        invalidate();
        toast.accept(message);
    }

    private void toggle(Pack p) {
        String id = p.getId();
        List<String> sel = new ArrayList<>(repo().getSelectedIds());
        boolean on = sel.remove(id);
        if (!on) sel.add(id); // last = highest priority
        apply(sel, (on ? "Disabled \"" : "Enabled \"") + pretty(id) + "\" - reloading textures");
    }

    private void vanillaOnly() {
        List<String> keep = new ArrayList<>();
        for (String id : repo().getSelectedIds())
            if (!id.startsWith("file/") && !id.startsWith("folder/")) keep.add(id);
        apply(keep, "Only the built-in packs are active");
    }

    private void refresh() {
        invalidate();
        int n = packs().size();
        toast.accept("Resource pack list refreshed (" + n + " pack" + (n == 1 ? "" : "s") + ")");
    }

    private int[] refreshRect() { return new int[]{x0 + w0 - 164, y0 + 2, 64, 16}; }
    private int[] vanillaRect() { return new int[]{x0 + w0 - 96, y0 + 2, 92, 16}; }
    private int[] rowRect(int i) { return new int[]{x0, listTop() + i * ROW - scroll, w0, ROW - 3}; }
    private int listTop() { return y0 + 40; }

    private void button(GuiGraphics g, Font f, int[] r, String label, boolean hov, int accent) {
        Gfx.glow(g, r[0], r[1], r[2], r[3], 4, accent, hov ? 0.7f : 0f);
        Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 4, hov ? Gfx.CARD_HOVER : Gfx.CARD, hov ? accent : Gfx.BORDER);
        Gfx.textCentered(g, f, label, r[0] + r[2] / 2, r[1] + 4, Gfx.TEXT);
    }

    public void render(GuiGraphics g, Font f, int x, int y, int w, int h, int mx, int my, float dt, boolean interactive) {
        x0 = x; y0 = y; w0 = w; h0 = h;
        List<Pack> list = packs();
        int visible = Math.max(1, (h - 40) / ROW);
        scroll = Gfx.clamp(scroll, 0, Math.max(0, list.size() - visible));

        Gfx.text(g, f, "Resource Packs", x + 2, y + 3, Gfx.TEXT);
        // hint sits on its own line and is cut short before the buttons on the right
        String hint = "click a pack to switch its textures on / off";
        int hintRoom = Math.max(30, w - 172);
        while (hint.length() > 6 && f.width(hint) * 0.65f > hintRoom) hint = hint.substring(0, hint.length() - 2);
        Gfx.textScaled(g, f, hint, x + 2, y + 15, 0.65f, Gfx.DIM);
        int[] rr = refreshRect(), vr = vanillaRect();
        button(g, f, rr, "Refresh", interactive && Gfx.in(mx, my, rr[0], rr[1], rr[2], rr[3]), Gfx.ACCENT);
        button(g, f, vr, "Vanilla Only", interactive && Gfx.in(mx, my, vr[0], vr[1], vr[2], vr[3]), Gfx.BAD);
        String cnt = list.size() + " installed pack" + (list.size() == 1 ? "" : "s");
        Gfx.textScaled(g, f, cnt, x + w - 2 - Math.round(f.width(cnt) * 0.62f), y + 24, 0.62f, Gfx.DIM);

        g.enableScissor(x - 2, listTop(), x + w + 2, y + h);
        if (list.isEmpty()) {
            Gfx.textScaled(g, f, "No packs found.", x + 4, listTop() + 8, 0.85f, Gfx.TEXT);
            Gfx.textScaled(g, f, "Put .zip packs in:", x + 4, listTop() + 24, 0.7f, Gfx.DIM);
            String dir = packFolder();
            while (dir.length() > 4 && f.width(dir) > (w - 10) / 0.62f) dir = dir.substring(0, dir.length() - 4) + "...";
            Gfx.textScaled(g, f, dir, x + 4, listTop() + 34, 0.62f, Gfx.ACCENT);
            Gfx.textScaled(g, f, "The list rescans every 2 seconds, no restart needed.", x + 4, listTop() + 48, 0.62f, Gfx.DIM);
        } else {
            for (int i = 0; i < list.size(); i++) {
                int[] r = rowRect(i);
                if (r[1] + ROW < listTop() || r[1] > y + h) continue;
                Pack p = list.get(i);
                String id = p.getId();
                boolean on = selected(id);
                boolean hov = interactive && Gfx.in(mx, my, r[0], r[1], r[2], r[3]);
                if (i < hover.length) hover[i] = Gfx.approach(hover[i], hov ? 1f : 0f, dt, 14f);
                Gfx.glow(g, r[0], r[1], r[2], r[3], 4, Gfx.ACCENT, on ? 0.25f : 0f);
                Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 4,
                        Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, hov ? 1f : 0f), on ? Gfx.ACCENT : Gfx.BORDER);
                String name = pretty(id);
                while (name.length() > 4 && f.width(name) > r[2] - 54) name = name.substring(0, name.length() - 1);
                Gfx.text(g, f, name, r[0] + 7, r[1] + 7, on ? Gfx.TEXT : Gfx.DIM);
                String state = on ? "ON" : "OFF";
                Gfx.text(g, f, state, r[0] + r[2] - 8 - f.width(state), r[1] + 7, on ? Gfx.GOOD : Gfx.DIM);
            }
            if (list.size() > visible) {
                int th = Math.max(12, Math.round((h - 40) * visible / (float) list.size()));
                int ty = listTop() + Math.round((h - 40 - th) * (scroll / (float) Math.max(1, list.size() - visible)));
                Gfx.rrect(g, x + w + 1, ty, 3, th, 1, Gfx.alpha(Gfx.ACCENT, 0.6f));
            }
        }
        g.disableScissor();
    }

    public boolean click(double mx, double my, int button) {
        if (button != 0) return false;
        List<Pack> list = packs();
        int[] rr = refreshRect(), vr = vanillaRect();
        if (Gfx.in(mx, my, rr[0], rr[1], rr[2], rr[3])) { refresh(); return true; }
        if (Gfx.in(mx, my, vr[0], vr[1], vr[2], vr[3])) { vanillaOnly(); return true; }
        if (my < listTop() || my > listTop() + (h0 - 40)) return false;
        for (int i = 0; i < list.size(); i++) {
            int[] r = rowRect(i);
            if (Gfx.in(mx, my, r[0], r[1], r[2], r[3])) { toggle(list.get(i)); return true; }
        }
        return false;
    }

    public boolean scroll(double dy) {
        int visible = Math.max(1, (h0 - 40) / ROW);
        scroll = Gfx.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, packs().size() - visible));
        return true;
    }
}
