package com.example.crystalpvp.ui;

import com.example.crystalpvp.CrystalPvpClient;
import com.example.crystalpvp.CustomSounds;
import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.SoundCat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Control block for one sound group: mute switch, volume (scroll/drag, 0-200%), custom file picker and test button.
 * Custom files live in config/crystalpvp/sounds; drop a .ogg/.wav on the window while hovering the block to add one.
 */
public final class SoundRow extends Row {
    public static final int HEIGHT = 80;
    private final SoundCat cat;
    private boolean dragging = false;
    private float shown = -1f, knob = -1f;

    public SoundRow(SoundCat cat) {
        super(cat.label, cat.description, cat.icon, cat.keywords + " sound volume mute custom file ogg wav", HEIGHT);
        this.cat = cat;
    }

    private PvpConfig.SoundSetting s() { return PvpConfig.sound(cat); }

    // geometry helpers
    private int trackX() { return rx + 30; }
    private int trackW() { return rw - 30 - 14; }
    private int trackY() { return ry + 38; }
    private int[] toggleRect() { return new int[]{rx + rw - 66, ry + 6, 30, 14}; }
    private int[] resetRect() { return new int[]{rx + rw - 22, ry + 4, 16, 16}; }
    private int[] testRect() { return new int[]{rx + rw - 14 - 36, ry + 54, 36, 16}; }
    private int[] clearRect() { return new int[]{rx + rw - 14 - 36 - 4 - 36, ry + 54, 36, 16}; }
    private int[] fileRect() { int r = clearRect()[0] - 4; return new int[]{rx + 30, ry + 54, r - (rx + 30), 16}; }

    private static boolean hit(double mx, double my, int[] r) { return Gfx.in(mx, my, r[0], r[1], r[2], r[3]); }

    private void miniButton(GuiGraphics g, Font f, int[] r, String label, boolean hov, int accent) {
        Gfx.glow(g, r[0], r[1], r[2], r[3], 4, accent, hov ? 0.8f : 0f);
        Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 4, hov ? Gfx.CARD_HOVER : Gfx.TRACK, hov ? accent : Gfx.BORDER);
        String l = label;
        while (l.length() > 1 && f.width(l) > r[2] - 8) l = l.substring(0, l.length() - 1);
        Gfx.text(g, f, l, r[0] + 5, r[1] + 4, Gfx.TEXT);
    }

    @Override protected int reserveName(Font f) { return 76 + f.width("MUTED"); }
    @Override protected int reserveDesc(Font f) { return 76 + f.width("MUTED"); }

    @Override
    protected void renderControl(GuiGraphics g, Font font, int mx, int my, float dt) {
        PvpConfig.SoundSetting st = s();
        boolean on = st.enabled;
        if (knob < 0f) knob = on ? 1f : 0f;
        knob = Gfx.approach(knob, on ? 1f : 0f, dt, 18f);

        // mute switch
        int[] t = toggleRect();
        int col = Gfx.mix(0xFF202A29, Gfx.ACCENT2, knob);
        Gfx.glow(g, t[0], t[1], t[2], t[3], 7, Gfx.ACCENT, knob * (0.5f + hover * 0.5f));
        Gfx.rrectBordered(g, t[0], t[1], t[2], t[3], 7, col, Gfx.mix(Gfx.BORDER, Gfx.ACCENT, knob));
        Gfx.rrect(g, t[0] + 2 + Math.round((t[2] - 14) * knob), t[1] + 2, 10, 10, 5, 0xFFFFFFFF);
        String onoff = on ? "ON" : "MUTED";
        Gfx.text(g, font, onoff, t[0] - font.width(onoff) - 6, t[1] + 3, on ? Gfx.GOOD : Gfx.BAD);

        boolean isDefault = st.enabled && st.volume == 100 && (st.file == null || st.file.isEmpty());
        int[] rr = resetRect();
        Gfx.icon(g, "reset", rr[0], rr[1], 16, isDefault ? 0.25f : (hit(mx, my, rr) ? 1f : 0.7f));

        // volume
        float frac = st.volume / 200f;
        if (shown < 0f) shown = frac;
        shown = Gfx.approach(shown, frac, dt, 22f);
        Gfx.textScaled(g, font, "Volume", rx + 30, ry + 27, 0.75f, Gfx.DIM);
        String vs = st.volume + "%";
        Gfx.text(g, font, vs, rx + rw - 14 - font.width(vs), ry + 25, st.volume == 100 ? Gfx.TEXT : Gfx.ACCENT);
        int tx = trackX(), tw = trackW(), ty = trackY();
        Gfx.rrect(g, tx, ty, tw, 6, 3, Gfx.TRACK);
        int mid = tx + tw / 2;                       // marker for 100 %
        g.fill(mid, ty - 2, mid + 1, ty + 8, Gfx.alpha(Gfx.DIM, 0.6f));
        int fw = Math.max(0, Math.round(tw * shown));
        if (fw > 0) Gfx.rrect(g, tx, ty, fw, 6, 3, Gfx.mix(Gfx.ACCENT2, Gfx.ACCENT, shown * 2f));
        int kx = tx + fw - 3;
        Gfx.glow(g, kx, ty - 3, 6, 12, 3, Gfx.ACCENT, Math.max(hover * 0.8f, dragging ? 1f : 0f));
        Gfx.rrectBordered(g, kx, ty - 3, 6, 12, 3, 0xFFFFFFFF, Gfx.ACCENT);

        // custom file line
        int[] fr = fileRect(), cr = clearRect(), te = testRect();
        String file = (st.file == null || st.file.isEmpty()) ? "Vanilla sound" : st.file;
        miniButton(g, font, fr, "File: " + file, hit(mx, my, fr), Gfx.ACCENT);
        miniButton(g, font, cr, "Clear", hit(mx, my, cr), Gfx.BAD);
        miniButton(g, font, te, "Test", hit(mx, my, te), Gfx.GOOD);
    }

    private void setVolume(int v) {
        v = Gfx.clamp(v, 0, 200);
        if (v != s().volume) { s().volume = v; PvpConfig.save(); }
    }

    private void setFromMouse(double mx) {
        setVolume(Math.round(Gfx.clamp((float) ((mx - trackX()) / trackW()), 0f, 1f) * 200f));
    }

    private void cycleFile() {
        List<String> all = new ArrayList<>();
        all.add("");
        all.addAll(CustomSounds.listFiles());
        int i = all.indexOf(s().file == null ? "" : s().file);
        s().file = all.get((i + 1) % all.size());
        PvpConfig.save();
    }

    private void test() {
        PvpConfig.SoundSetting st = s();
        if (st.file != null && !st.file.isEmpty() && CustomSounds.play(st, 1f)) return;
        Minecraft mc = Minecraft.getInstance();
        CrystalPvpClient.bypassSoundHooks = true;
        try {
            SoundEvent ev = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(cat.previewId));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ev, 1.0f, Math.min(1f, st.volume / 100f)));
        } finally {
            CrystalPvpClient.bypassSoundHooks = false;
        }
    }

    @Override
    public boolean click(double mx, double my) {
        PvpConfig.SoundSetting st = s();
        if (hit(mx, my, resetRect())) {
            st.enabled = true; st.volume = 100; st.file = ""; PvpConfig.save(); flash = 1f; return true;
        }
        if (hit(mx, my, toggleRect())) { st.enabled = !st.enabled; PvpConfig.save(); flash = 0.6f; return true; }
        if (Gfx.in(mx, my, trackX() - 5, trackY() - 6, trackW() + 10, 18)) { dragging = true; setFromMouse(mx); return true; }
        if (hit(mx, my, fileRect())) { cycleFile(); return true; }
        if (hit(mx, my, clearRect())) { st.file = ""; PvpConfig.save(); return true; }
        if (hit(mx, my, testRect())) { test(); return true; }
        return false;
    }

    @Override public boolean drag(double mx, double my) { if (dragging) { setFromMouse(mx); return true; } return false; }
    @Override public void release() { dragging = false; }

    @Override
    public boolean scroll(double mx, double my, double dy, int step) {
        // no wheel value change: drag the knob instead
        return false;
    }

    @Override
    public boolean onFileDrop(String storedFileName) {
        s().file = storedFileName;
        PvpConfig.save();
        flash = 1f;
        return true;
    }
}
