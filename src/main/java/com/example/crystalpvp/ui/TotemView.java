package com.example.crystalpvp.ui;

import com.example.crystalpvp.Lang;
import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.module.HudOverlay;
import com.example.crystalpvp.module.ParticleColors;
import com.example.crystalpvp.module.RefillTracker;
import com.example.crystalpvp.module.TotemInspect;
import com.example.crystalpvp.module.TotemLogic;
import com.example.crystalpvp.module.TotemSkins;
import com.example.crystalpvp.module.TotemStats;
import com.example.crystalpvp.module.WarningHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Integrated totem settings inside Crystal Optimizer:
 * Sub-tabs: Pop, Hand, Skin (16x16 editor + MC username fetcher + PNG drop), Effects, Warn (Warning & PvP), Stats.
 */
public final class TotemView {
    private static final int POP = 0, HAND = 1, SKIN = 2, EFFECTS = 3, WARN = 4, STATS = 5;
    private static final String[] SUB_LABELS = {"Pop", "Hand", "Skin", "Effects", "Warn", "Stats"};
    private static final int SUBS = SUB_LABELS.length;

    private static final int[] PALETTE = {
            0xFFF7D54A, 0xFFE3A824, 0xFFB87414, 0xFF6B3E09,
            0xFF5CE66E, 0xFF1F9D45, 0xFFFF5959, 0xFF4D96FF,
            0xFF00E5FF, 0xFFB46CFF, 0xFFFF6EC7, 0xFFFFFFFF,
            0xFFB8C2CC, 0xFF4F5A65, 0xFF1B1F24, 0x00000000
    };

    private final Consumer<String> toast;
    private final List<List<Row>> subRows = new ArrayList<>();
    private final float[] subHover = new float[SUBS];

    private int sub = POP;
    private float scroll = 0f, targetScroll = 0f;
    private Row pressedRow = null;
    private TextRow editingRow = null;

    // Skin editor state
    private int[] editorPixels = TotemSkins.getCustomPixels();
    private int selectedColor = PALETTE[0];
    private boolean skinDirty = false;
    private boolean painting = false;
    private boolean erasing = false;
    private String skinUser = "";
    private boolean userFocused = false;
    private boolean fetching = false;
    private long resetStatsConfirmUntil = 0L;

    // Geometry cached on render
    private int vx, vy, vw, vh, cy, ch;

    public TotemView(Consumer<String> toast) {
        this.toast = toast;
        for (int i = 0; i < SUBS; i++) subRows.add(new ArrayList<>());

        // --- POP ---
        List<Row> pop = subRows.get(POP);
        pop.add(new ToggleRow("Totem System Enabled", "Master switch for totem pop scale, position, duration, particles, warnings and skin.",
                "totem", "totem system master enable disable pop", true,
                () -> PvpConfig.I.totemPlusEnabled, v -> {
                    PvpConfig.I.totemPlusEnabled = v;
                    PvpConfig.save();
                    TotemSkins.apply(Minecraft.getInstance());
                }));
        pop.add(new ToggleRow("Totem Inventory Optimizer", "Reduce stale totem-slot state after a pop where the server supports inventory resync.",
                "totem", "totem inventory optimizer ghost sync refresh", true,
                () -> PvpConfig.I.totemInventoryOptimizer, v -> {
                    PvpConfig.I.totemInventoryOptimizer = v;
                    PvpConfig.save();
                }));
        pop.add(new SliderRow("Pop Scale", "Size of the floating totem pop animation on your screen.",
                "totem", "totem pop scale size small tiny big", 10, 100, 45,
                () -> PvpConfig.I.totemPopScale, v -> { PvpConfig.I.totemPopScale = v; PvpConfig.save(); },
                v -> v + "%"));
        pop.add(new SliderRow("Pop Position", "Where the totem pop animation appears on screen.",
                "totem", "totem pop position center left right top bottom custom", 0, 5, 0,
                () -> PvpConfig.I.totemPopPosition, v -> { PvpConfig.I.totemPopPosition = v; PvpConfig.save(); },
                v -> Lang.s(TotemLogic.POS_NAMES[Gfx.clamp(v, 0, 5)])));
        pop.add(new SliderRow("Custom Pop X", "Horizontal offset when Pop Position is set to Custom.",
                "totem", "totem pop custom x offset horizontal", -500, 500, 0,
                () -> PvpConfig.I.totemPopXOffset, v -> { PvpConfig.I.totemPopXOffset = v; PvpConfig.I.totemPopPosition = 5; PvpConfig.save(); },
                v -> v + "px"));
        pop.add(new SliderRow("Custom Pop Y", "Vertical offset when Pop Position is set to Custom.",
                "totem", "totem pop custom y offset vertical", -300, 300, 0,
                () -> PvpConfig.I.totemPopYOffset, v -> { PvpConfig.I.totemPopYOffset = v; PvpConfig.I.totemPopPosition = 5; PvpConfig.save(); },
                v -> v + "px"));
        pop.add(new SliderRow("Pop Duration", "How long the totem pop animation stays on screen.",
                "totem", "totem pop duration time speed fast slow", 0, 4, 2,
                () -> PvpConfig.I.totemPopDuration, v -> { PvpConfig.I.totemPopDuration = v; PvpConfig.save(); },
                v -> Lang.s(TotemLogic.DUR_NAMES[Gfx.clamp(v, 0, 4)])));
        pop.add(new SliderRow("Custom Pop Duration", "Exact pop duration in milliseconds (Custom mode).",
                "totem", "totem pop duration ms milliseconds", 100, 3000, 2000,
                () -> PvpConfig.I.totemPopDurationMs, v -> { PvpConfig.I.totemPopDurationMs = v; PvpConfig.I.totemPopDuration = 4; PvpConfig.save(); },
                v -> String.format(Locale.ROOT, "%.1fs", v / 1000f)));
        pop.add(new ToggleRow("Rotate Totem", "Spin the totem during the pop animation.",
                "totem", "totem pop rotate spin", true,
                () -> PvpConfig.I.totemRotate, v -> { PvpConfig.I.totemRotate = v; PvpConfig.save(); }));
        pop.add(new ToggleRow("Fly-In Animation", "Use vanilla fly-in movement into the screen.",
                "totem", "totem pop fly in movement", true,
                () -> PvpConfig.I.totemFlyIn, v -> { PvpConfig.I.totemFlyIn = v; PvpConfig.save(); }));
        pop.add(new ActionRow("Test Pop Animation", "Trigger a totem pop animation preview right now.",
                "totem", "totem test preview pop", "TEST", () -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc != null && mc.gameRenderer != null) {
                        mc.gameRenderer.displayItemActivation(new ItemStack(Items.TOTEM_OF_UNDYING));
                    }
                    toast.accept(Lang.s("Totem pop preview triggered"));
                }));

        // --- HAND ---
        List<Row> hand = subRows.get(HAND);
        hand.add(new SliderRow("Held Totem Size", "Scale of the Totem of Undying held in your hand.",
                "totem", "held totem hand size tiny small vanilla large custom", 0, 4, 2,
                () -> PvpConfig.I.heldTotemSize, v -> { PvpConfig.I.heldTotemSize = v; PvpConfig.save(); },
                v -> Lang.s(TotemLogic.HELD_NAMES[Gfx.clamp(v, 0, 4)])));
        hand.add(new SliderRow("Custom Held Scale", "Exact held totem scale when Held Totem Size is Custom.",
                "totem", "custom held totem scale size percent", 10, 200, 100,
                () -> PvpConfig.I.customHeldTotemScale, v -> { PvpConfig.I.customHeldTotemScale = v; PvpConfig.I.heldTotemSize = 4; PvpConfig.save(); },
                v -> v + "%"));
        hand.add(new ToggleRow("3rd Person Totem Scale", "Apply the held totem scale to your own 3rd-person model.",
                "inspector", "third person totem scale 3rd", false,
                () -> PvpConfig.I.thirdPersonTotem, v -> { PvpConfig.I.thirdPersonTotem = v; PvpConfig.save(); }));
        hand.add(new ToggleRow("Other Players Totem Scale", "Apply the held totem scale to other players' totems.",
                "inspector", "other players totem scale", false,
                () -> PvpConfig.I.otherPlayersTotem, v -> { PvpConfig.I.otherPlayersTotem = v; PvpConfig.save(); }));
        hand.add(new ActionRow("Inspect Totem", "Play the totem inspect spin animation (or press I while holding a totem).",
                "totem", "inspect totem animation spin key i", "INSPECT", () -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc != null && mc.player != null) TotemInspect.start(mc.player);
                    toast.accept(Lang.s("Totem inspect started"));
                }));

        // --- EFFECTS ---
        List<Row> eff = subRows.get(EFFECTS);
        eff.add(new ToggleRow("Hide Totem Particles", "Hide all totem pop particles.",
                "explosion_opt", "hide totem particles off disable", false,
                () -> PvpConfig.I.hideTotemParticles, v -> {
                    PvpConfig.I.hideTotemParticles = v;
                    if (v) PvpConfig.I.totemParticleAmount = 0;
                    else if (PvpConfig.I.totemParticleAmount <= 0) PvpConfig.I.totemParticleAmount = 100;
                    PvpConfig.save();
                }));
        eff.add(new SliderRow("Particle Amount", "Duration / density of totem pop particles (0% hides them).",
                "explosion_opt", "totem particle amount density", 0, 100, 100,
                () -> PvpConfig.I.totemParticleAmount, v -> {
                    PvpConfig.I.totemParticleAmount = v;
                    PvpConfig.I.hideTotemParticles = (v <= 0);
                    PvpConfig.save();
                }, v -> v + "%"));
        eff.add(new SliderRow("Particle Color", "Color theme of totem pop particles.",
                "textures", "totem particle color rainbow red gold aqua blue purple pink white custom", 0, 9, 0,
                () -> PvpConfig.I.totemParticleColor, v -> { PvpConfig.I.totemParticleColor = v; PvpConfig.save(); },
                v -> Lang.s(ParticleColors.COLOR_NAMES[Gfx.clamp(v, 0, 9)])));
        eff.add(new SliderRow("Custom Particle Hue", "Hue for Custom particle color mode.",
                "textures", "totem custom particle hue", 0, 360, 275,
                () -> PvpConfig.I.totemParticleHue, v -> { PvpConfig.I.totemParticleHue = v; PvpConfig.I.totemParticleColor = 9; PvpConfig.save(); },
                v -> v + "\u00B0  #" + String.format("%06X", ParticleColors.customPreview() & 0xFFFFFF)));
        eff.add(new SliderRow("Custom Particle Saturation", "Saturation for Custom particle color mode.",
                "textures", "totem custom particle saturation", 0, 100, 82,
                () -> PvpConfig.I.totemParticleSat, v -> { PvpConfig.I.totemParticleSat = v; PvpConfig.I.totemParticleColor = 9; PvpConfig.save(); },
                v -> v + "%"));
        eff.add(new SliderRow("Custom Particle Brightness", "Brightness for Custom particle color mode.",
                "textures", "totem custom particle brightness", 0, 100, 100,
                () -> PvpConfig.I.totemParticleBri, v -> { PvpConfig.I.totemParticleBri = v; PvpConfig.I.totemParticleColor = 9; PvpConfig.save(); },
                v -> v + "%"));
        eff.add(new SliderRow("Totem Sound Volume", "Volume of the Totem of Undying pop sound (0-200%).",
                "sound", "totem sound volume mute loud", 0, 200, 100,
                TotemLogic::totemSoundPercent, TotemLogic::setTotemSoundPercent,
                v -> v == 0 ? Lang.s("Muted") : v + "%"));

        // --- WARNING & PVP ---
        List<Row> warn = subRows.get(WARN);
        warn.add(new SliderRow("Totem Warning Size", "Size of the warning icon and message under the crosshair.",
                "totem", "totem warning size scale", 50, 200, 100,
                () -> PvpConfig.I.totemWarningScale, v -> {
                    PvpConfig.I.totemWarningScale = v;
                    PvpConfig.save();
                }, v -> v + "%"));
        warn.add(new SliderRow("Totem Warning Color", "Set the warning color independently from the rest of the HUD.",
                "textures", "totem warning color theme", 0, 16, 0,
                () -> PvpConfig.I.totemWarningColor, v -> {
                    PvpConfig.I.totemWarningColor = v;
                    PvpConfig.save();
                }, HudOverlay::colorName));
        warn.add(new ToggleRow("Last Totem Warning", "Show \"No totems left!\" below crosshair when your last totem pops.",
                "totem", "last totem warning no totems left alert", true,
                () -> PvpConfig.I.lastTotemWarning, v -> { PvpConfig.I.lastTotemWarning = v; PvpConfig.save(); }));
        warn.add(new ToggleRow("Warn When Offhand Empty", "Show \"Totem not in offhand\" while you have totems in inventory.",
                "totem", "offhand empty warning missing totem", true,
                () -> PvpConfig.I.totemWarnMissing, v -> { PvpConfig.I.totemWarnMissing = v; PvpConfig.save(); }));
        warn.add(new SliderRow("Warning Style", "How the warning below the crosshair is drawn.",
                "totem", "totem warning style icon text", 0, 2, 0,
                () -> PvpConfig.I.totemWarningStyle, v -> { PvpConfig.I.totemWarningStyle = v; PvpConfig.save(); },
                v -> Lang.s(WarningHud.STYLE_NAMES[Gfx.clamp(v, 0, 2)])));
        warn.add(new SliderRow("Warning Text Mode", "Use default warning message or your own custom text.",
                "totem", "totem warning text default custom", 0, 1, 0,
                () -> PvpConfig.I.totemWarningTextMode, v -> { PvpConfig.I.totemWarningTextMode = v; PvpConfig.save(); },
                v -> Lang.s(WarningHud.TEXT_MODE_NAMES[Gfx.clamp(v, 0, 1)])));
        warn.add(new TextRow("Custom Warning Text", "Text shown when Warning Text Mode is Custom (max 32 chars).",
                "totem", "custom warning text message", Lang.s("No totems left!"), 32, false,
                () -> PvpConfig.I.customWarningText, v -> { PvpConfig.I.customWarningText = v; PvpConfig.save(); },
                this::beginEdit));
        warn.add(new ToggleRow("NameTag Pop Counter", "Show [N] totem pop counter next to other players' nametags.",
                "inspector", "nametag pop counter players pvp", true,
                () -> PvpConfig.I.nameTagPops, v -> { PvpConfig.I.nameTagPops = v; PvpConfig.save(); }));
        warn.add(new ToggleRow("Highlight Totems", "Highlight Totem of Undying slots in your inventory and hotbar.",
                "totem", "highlight totems inventory hotbar", true,
                () -> PvpConfig.I.highlightTotems, v -> { PvpConfig.I.highlightTotems = v; PvpConfig.save(); }));
        warn.add(new ToggleRow("Alert For All Players", "Also flash an alert when another player nearby pops a totem.",
                "inspector", "totem alarm all players others nearby", true,
                () -> PvpConfig.I.totemAlarmAll, v -> { PvpConfig.I.totemAlarmAll = v; PvpConfig.save(); }));
        warn.add(new ToggleRow("Totem Alarm", "Show a warning under the crosshair when a totem pops.",
                "totem", "totem alarm pop warning alert undying", true,
                () -> PvpConfig.I.totemAlarm, v -> { PvpConfig.I.totemAlarm = v; PvpConfig.save(); }));
        warn.add(new SliderRow("Alarm Duration", "How long the totem warning stays on screen.",
                "totem", "totem alarm duration time seconds", 300, 5000, 1800,
                () -> PvpConfig.I.totemAlarmMs, v -> { PvpConfig.I.totemAlarmMs = v; PvpConfig.save(); },
                v -> String.format(Locale.ROOT, "%.1fs", v / 1000f)));
    }

    /** Every Row across Pop/Hand/Effects/Warn so global Search finds them. */
    public List<Row> allRows() {
        List<Row> out = new ArrayList<>();
        for (List<Row> l : subRows) out.addAll(l);
        return out;
    }

    public boolean typing() { return userFocused || editingRow != null; }

    public void stopEditIfOutside(double mx, double my) {
        if (editingRow != null && !editingRow.isOver(mx, my)) {
            editingRow.stopEdit(true);
            editingRow = null;
        }
    }

    public void stopTyping() {
        userFocused = false;
        if (editingRow != null) { editingRow.stopEdit(true); editingRow = null; }
    }

    private void beginEdit(TextRow row) {
        if (editingRow != null && editingRow != row) editingRow.stopEdit(true);
        userFocused = false;
        editingRow = row;
    }

    // ------------------------------------------------------------ geometry
    private int[] subRect(int i) {
        int gap = 3;
        int bw = (vw - gap * (SUBS - 1)) / SUBS;
        return new int[]{vx + i * (bw + gap), vy, bw, 18};
    }

    private float maxScroll(List<Row> rows) {
        int total = 0;
        for (Row r : rows) total += r.h;
        return Math.max(0, total + 4 - ch);
    }

    // ------------------------------------------------------------ render
    public void render(GuiGraphics g, Font f, int x, int y, int w, int h, int mx, int my, float dt, boolean interactive) {
        vx = x; vy = y; vw = w; vh = h;
        cy = y + 22; ch = Math.max(40, h - 22);

        for (int i = 0; i < SUBS; i++) {
            int[] r = subRect(i);
            boolean hov = interactive && Gfx.in(mx, my, r[0], r[1], r[2], r[3]);
            subHover[i] = Gfx.approach(subHover[i], hov ? 1f : 0f, dt, 14f);
            boolean active = (sub == i);
            if (active) Gfx.glow(g, r[0], r[1], r[2], r[3], 5, Gfx.ACCENT, 0.75f);
            Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 6,
                    active ? Gfx.mix(Gfx.CARD_HOVER, Gfx.ACCENT, 0.25f) : Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, subHover[i]),
                    active ? Gfx.ACCENT : Gfx.mix(Gfx.BORDER, Gfx.ACCENT, subHover[i] * 0.6f));
            String lbl = Lang.s(SUB_LABELS[i]);
            float sc = f.width(lbl) > r[2] - 6 ? Math.max(0.65f, (r[2] - 6) / (float) f.width(lbl)) : 0.85f;
            Gfx.textScaled(g, f, lbl, r[0] + Math.max(2, (r[2] - Math.round(f.width(lbl) * sc)) / 2), r[1] + 5, sc, active ? Gfx.TEXT : Gfx.DIM);
        }

        if (sub == SKIN) {
            renderSkin(g, f, mx, my, dt, interactive);
        } else if (sub == STATS) {
            renderStats(g, f, mx, my, dt, interactive);
        } else {
            renderRows(g, f, subRows.get(sub), mx, my, dt, interactive);
        }
    }

    private void renderRows(GuiGraphics g, Font f, List<Row> rows, int mx, int my, float dt, boolean interactive) {
        g.enableScissor(vx - 2, cy, vx + vw + 2, cy + ch);
        float ms = maxScroll(rows);
        targetScroll = Gfx.clamp(targetScroll, 0f, ms);
        scroll = Gfx.approach(scroll, targetScroll, dt, 18f);
        if (PvpConfig.I.performanceMode) scroll = targetScroll;

        int ry = cy + 2 - Math.round(scroll);
        for (Row r : rows) {
            if (ry + r.h >= cy && ry <= cy + ch) r.render(g, f, vx, ry, vw - 6, mx, my, interactive, dt);
            ry += r.h;
        }
        if (ms > 0) {
            int total = 0;
            for (Row r : rows) total += r.h;
            int th = Math.max(16, Math.round(ch * ch / (float) (total + 4)));
            int ty = cy + Math.round((ch - th) * (scroll / ms));
            Gfx.rrect(g, vx + vw - 3, ty, 3, th, 1, Gfx.alpha(Gfx.ACCENT, 0.6f));
        }
        g.disableScissor();
    }

    // ------------------------------------------------------------ skin editor
    private int cellSize() { return Math.max(5, Math.min(8, (ch - 36) / 16)); }
    private int gridX() { return vx + 6; }
    private int gridY() { return cy + 24; }
    private int[] skinModeBtn() { return new int[]{vx, cy + 2, Math.min(130, vw / 2 - 4), 18}; }
    private int[] applyBtn() {
        int bw = Math.min(115, vw / 2 - 4);
        return new int[]{vx + vw - bw, cy + 2, bw, 18};
    }
    private int rightColX() { return gridX() + cellSize() * 16 + 12; }
    private int rightColW() { return Math.max(80, vx + vw - rightColX() - 2); }
    private int[] swatchRect(int i) {
        int cols = 8;
        int rw = rightColW();
        int sw = Math.max(11, Math.min(16, (rw - (cols - 1) * 2) / cols));
        int col = i % cols, row = i / cols;
        return new int[]{rightColX() + col * (sw + 2), gridY() + row * (sw + 2), sw, sw};
    }
    private int[] skinActionBtn(int idx) {
        int y = gridY() + 40;
        int rw = rightColW();
        int bw = (rw - 4) / 2;
        return new int[]{rightColX() + idx * (bw + 4), y, bw, 16};
    }
    private int[] userFieldRect() {
        int y = gridY() + 62;
        int rw = rightColW();
        return new int[]{rightColX(), y, rw, 16};
    }
    private int[] fetchBtnRect() {
        int y = gridY() + 82;
        int rw = rightColW();
        return new int[]{rightColX(), y, rw, 16};
    }

    private void renderSkin(GuiGraphics g, Font f, int mx, int my, float dt, boolean interactive) {
        int[] sm = skinModeBtn();
        boolean smHov = interactive && Gfx.in(mx, my, sm[0], sm[1], sm[2], sm[3]);
        String modeTxt = Lang.s("Skin") + ": " + Lang.s(PvpConfig.I.totemSkinCustom ? "Custom" : "Standard");
        Gfx.rrectBordered(g, sm[0], sm[1], sm[2], sm[3], 5,
                smHov ? Gfx.CARD_HOVER : Gfx.CARD, PvpConfig.I.totemSkinCustom ? Gfx.ACCENT : Gfx.BORDER);
        Gfx.textCentered(g, f, modeTxt, sm[0] + sm[2] / 2, sm[1] + 5, Gfx.TEXT);

        int[] ab = applyBtn();
        boolean pending = skinDirty || TotemSkins.pending();
        boolean abHov = interactive && Gfx.in(mx, my, ab[0], ab[1], ab[2], ab[3]);
        if (pending) Gfx.glow(g, ab[0], ab[1], ab[2], ab[3], 5, Gfx.ACCENT, 0.7f);
        Gfx.rrectBordered(g, ab[0], ab[1], ab[2], ab[3], 5,
                abHov ? Gfx.CARD_HOVER : Gfx.mix(Gfx.CARD, Gfx.ACCENT, pending ? 0.25f : 0.05f),
                pending ? Gfx.ACCENT : Gfx.BORDER);
        Gfx.textCentered(g, f, Lang.s(pending ? "Apply Skin" : "Applied"), ab[0] + ab[2] / 2, ab[1] + 5, Gfx.TEXT);

        int cs = cellSize(), gx = gridX(), gy = gridY(), gs = cs * 16;
        Gfx.rrectBordered(g, gx - 2, gy - 2, gs + 4, gs + 4, 4, Gfx.TRACK, Gfx.BORDER);
        for (int py = 0; py < 16; py++) {
            for (int px = 0; px < 16; px++) {
                int x0 = gx + px * cs, y0 = gy + py * cs;
                int bg = ((px + py) & 1) == 0 ? 0xFF14181A : 0xFF1B2023;
                g.fill(x0, y0, x0 + cs, y0 + cs, bg);
                int c = editorPixels[py * 16 + px];
                if ((c >>> 24) >= 128) g.fill(x0, y0, x0 + cs, y0 + cs, c | 0xFF000000);
                if (interactive && Gfx.in(mx, my, x0, y0, cs, cs)) {
                    g.fill(x0, y0, x0 + cs, y0 + cs, Gfx.alpha(0xFFFFFFFF, 0.25f));
                }
            }
        }

        // Palette swatches
        for (int i = 0; i < PALETTE.length; i++) {
            int[] sr = swatchRect(i);
            boolean sel = PALETTE[i] == selectedColor;
            Gfx.rrectBordered(g, sr[0], sr[1], sr[2], sr[3], 3,
                    PALETTE[i] == 0 ? 0xFF14181A : PALETTE[i], sel ? 0xFFFFFFFF : Gfx.BORDER);
            if (PALETTE[i] == 0) {
                g.fill(sr[0] + 2, sr[1] + sr[3] / 2, sr[0] + sr[2] - 2, sr[1] + sr[3] / 2 + 1, Gfx.BAD);
            }
        }

        int[] bCopy = skinActionBtn(0);
        int[] bClear = skinActionBtn(1);
        smallBtn(g, f, bCopy, Lang.s("Vanilla"), interactive && Gfx.in(mx, my, bCopy[0], bCopy[1], bCopy[2], bCopy[3]), Gfx.ACCENT);
        smallBtn(g, f, bClear, Lang.s("Clear"), interactive && Gfx.in(mx, my, bClear[0], bClear[1], bClear[2], bClear[3]), Gfx.BAD);

        int[] uf = userFieldRect();
        boolean ufHov = interactive && Gfx.in(mx, my, uf[0], uf[1], uf[2], uf[3]);
        Gfx.rrectBordered(g, uf[0], uf[1], uf[2], uf[3], 4, Gfx.TRACK,
                userFocused ? Gfx.ACCENT : Gfx.mix(Gfx.BORDER, Gfx.ACCENT, ufHov ? 0.5f : 0f));
        String shown = skinUser;
        while (!shown.isEmpty() && f.width(shown) > uf[2] - 8) shown = shown.substring(1);
        if (shown.isEmpty() && !userFocused) Gfx.text(g, f, Lang.s("MC Username..."), uf[0] + 4, uf[1] + 4, Gfx.DIM);
        else Gfx.text(g, f, shown, uf[0] + 4, uf[1] + 4, Gfx.TEXT);
        if (userFocused && (System.nanoTime() / 500_000_000L) % 2 == 0) {
            int cx = uf[0] + 4 + f.width(shown);
            g.fill(cx, uf[1] + 3, cx + 1, uf[1] + 13, Gfx.TEXT);
        }

        int[] fb = fetchBtnRect();
        smallBtn(g, f, fb, fetching ? "..." : Lang.s("Fetch Player Skin"),
                !fetching && interactive && Gfx.in(mx, my, fb[0], fb[1], fb[2], fb[3]), Gfx.ACCENT);

        Gfx.textScaled(g, f, Lang.s("Left click: draw  |  Right click: erase  |  Drop .png file"),
                vx + 2, gy + gs + 6, 0.72f, Gfx.DIM);
    }

    private void smallBtn(GuiGraphics g, Font f, int[] r, String label, boolean hov, int accent) {
        Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 4, hov ? Gfx.CARD_HOVER : Gfx.CARD, hov ? accent : Gfx.BORDER);
        float sc = f.width(label) > r[2] - 6 ? Math.max(0.65f, (r[2] - 6) / (float) f.width(label)) : 0.85f;
        Gfx.textScaled(g, f, label, r[0] + Math.max(2, (r[2] - Math.round(f.width(label) * sc)) / 2), r[1] + 4, sc, Gfx.TEXT);
    }

    // ------------------------------------------------------------ stats
    private int[] resetStatsRect() { return new int[]{vx + vw - 96, cy + ch - 20, 94, 18}; }

    private void renderStats(GuiGraphics g, Font f, int mx, int my, float dt, boolean interactive) {
        int colW = (vw - 6) / 2;
        int cardH = 40;
        statCard(g, f, vx, cy + 2, colW, cardH, Lang.s("Own Pops"),
                TotemStats.getOwnPops() + " (" + Lang.s("Session") + ": " + TotemStats.getSessionOwnPops() + ")");
        statCard(g, f, vx + colW + 6, cy + 2, colW, cardH, Lang.s("Today / Best"),
                TotemStats.todayOwnPops() + " / " + TotemStats.bestDayOwnPops());
        statCard(g, f, vx, cy + 46, colW, cardH, Lang.s("Other Players"),
                TotemStats.getOtherPops() + " (" + Lang.s("Session") + ": " + TotemStats.getSessionOtherPops() + ")");

        long avg = TotemStats.getRefillAverage(), best = TotemStats.getRefillBest(), last = TotemStats.getRefillLast();
        String refillTxt = TotemStats.getRefillCount() == 0 ? "--"
                : avg + "ms (" + Lang.s("Best") + ": " + best + "ms)";
        statCard(g, f, vx + colW + 6, cy + 46, colW, cardH, Lang.s("Refill Speed"), refillTxt);

        // Recent refills mini bars
        int ry = cy + 92;
        Gfx.rrectBordered(g, vx, ry, vw, 44, 6, Gfx.CARD, Gfx.BORDER);
        Gfx.textScaled(g, f, Lang.s("Recent Refills") + (last > 0 ? "  (" + Lang.s("Last") + ": " + last + "ms)" : ""),
                vx + 8, ry + 5, 0.8f, Gfx.TEXT);
        long[] recent = TotemStats.getRecentRefills();
        if (recent.length == 0) {
            Gfx.textScaled(g, f, Lang.s("Pop a totem and refill your offhand to record speed."), vx + 8, ry + 21, 0.72f, Gfx.DIM);
        } else {
            long maxV = 500;
            for (long v : recent) maxV = Math.max(maxV, v);
            int bx0 = vx + 8, bwTotal = vw - 16;
            int barW = Math.max(3, (bwTotal - (recent.length - 1) * 2) / Math.max(1, recent.length));
            for (int i = 0; i < recent.length; i++) {
                int bh = Math.max(3, Math.round(20 * recent[i] / (float) maxV));
                int bx = bx0 + i * (barW + 2);
                int by = ry + 39 - bh;
                int col = recent[i] <= 250 ? Gfx.GOOD : recent[i] <= 600 ? Gfx.WARN : Gfx.BAD;
                g.fill(bx, by, bx + barW, ry + 39, col);
            }
        }

        // Top servers
        int sy = ry + 48;
        int sh = Math.max(42, cy + ch - 24 - sy);
        Gfx.rrectBordered(g, vx, sy, vw, sh, 6, Gfx.CARD, Gfx.BORDER);
        Gfx.textScaled(g, f, Lang.s("Servers"), vx + 8, sy + 5, 0.8f, Gfx.TEXT);
        List<TotemStats.ServerStats> servers = TotemStats.getServers();
        if (servers.isEmpty()) {
            Gfx.textScaled(g, f, Lang.s("No pops recorded yet."), vx + 8, sy + 20, 0.75f, Gfx.DIM);
        } else {
            int maxRows = Math.max(1, (sh - 20) / 13);
            for (int i = 0; i < Math.min(maxRows, servers.size()); i++) {
                TotemStats.ServerStats ss = servers.get(i);
                int ly = sy + 18 + i * 13;
                Gfx.textScaled(g, f, ss.name, vx + 8, ly, 0.75f, Gfx.TEXT);
                String cnt = ss.ownPops + " / " + ss.otherPops;
                Gfx.textScaled(g, f, cnt, vx + vw - 8 - Math.round(f.width(cnt) * 0.75f), ly, 0.75f, Gfx.ACCENT);
            }
        }

        int[] rr = resetStatsRect();
        boolean confirming = System.nanoTime() < resetStatsConfirmUntil;
        smallBtn(g, f, rr, confirming ? Lang.s("Sure?") : Lang.s("Reset Stats"),
                interactive && Gfx.in(mx, my, rr[0], rr[1], rr[2], rr[3]), confirming ? Gfx.BAD : Gfx.ACCENT);
    }

    private void statCard(GuiGraphics g, Font f, int x, int y, int w, int h, String title, String val) {
        Gfx.rrectBordered(g, x, y, w, h, 6, Gfx.CARD, Gfx.BORDER);
        Gfx.textScaled(g, f, title, x + 8, y + 6, 0.75f, Gfx.DIM);
        float sc = f.width(val) > w - 16 ? Math.max(0.65f, (w - 16) / (float) f.width(val)) : 0.95f;
        Gfx.textScaled(g, f, val, x + 8, y + 20, sc, Gfx.ACCENT);
    }

    // ------------------------------------------------------------ input
    public boolean click(double mx, double my, int button) {
        if (editingRow != null && !editingRow.isOver(mx, my)) {
            editingRow.stopEdit(true);
            editingRow = null;
        }
        if (button == 0) {
            for (int i = 0; i < SUBS; i++) {
                int[] r = subRect(i);
                if (Gfx.in(mx, my, r[0], r[1], r[2], r[3])) {
                    stopTyping();
                    sub = i;
                    targetScroll = 0f;
                    scroll = 0f;
                    return true;
                }
            }
        }
        if (sub == SKIN) return clickSkin(mx, my, button);
        if (sub == STATS) {
            if (button == 0) {
                int[] rr = resetStatsRect();
                if (Gfx.in(mx, my, rr[0], rr[1], rr[2], rr[3])) {
                    long now = System.nanoTime();
                    if (now < resetStatsConfirmUntil) {
                        TotemStats.resetAll();
                        resetStatsConfirmUntil = 0L;
                        toast.accept(Lang.s("Totem stats reset"));
                    } else {
                        resetStatsConfirmUntil = now + 3_000_000_000L;
                    }
                    return true;
                }
            }
            return false;
        }

        List<Row> rows = subRows.get(sub);
        if (button == 1) {
            for (Row r : rows) {
                if (r instanceof TextRow tr && tr.isOver(mx, my)) {
                    tr.pasteFromClipboard();
                    toast.accept(Lang.s("Pasted"));
                    return true;
                }
            }
            return false;
        }
        if (button != 0) return false;
        for (Row r : rows) {
            if (r.isOver(mx, my) && r.click(mx, my)) {
                pressedRow = r;
                return true;
            }
        }
        return false;
    }

    private boolean clickSkin(double mx, double my, int button) {
        int[] uf = userFieldRect();
        userFocused = (button == 0 && Gfx.in(mx, my, uf[0], uf[1], uf[2], uf[3]));
        if (userFocused) return true;

        int cs = cellSize(), gx = gridX(), gy = gridY();
        if (Gfx.in(mx, my, gx, gy, cs * 16, cs * 16)) {
            painting = true;
            erasing = (button == 1);
            paintAt(mx, my);
            return true;
        }
        if (button != 0) return false;

        int[] sm = skinModeBtn();
        if (Gfx.in(mx, my, sm[0], sm[1], sm[2], sm[3])) {
            PvpConfig.I.totemSkinCustom = !PvpConfig.I.totemSkinCustom;
            PvpConfig.save();
            return true;
        }
        int[] ab = applyBtn();
        if (Gfx.in(mx, my, ab[0], ab[1], ab[2], ab[3])) {
            TotemSkins.setCustomPixels(editorPixels);
            PvpConfig.I.totemSkinCustom = true;
            PvpConfig.save();
            TotemSkins.apply(Minecraft.getInstance());
            skinDirty = false;
            toast.accept(Lang.s("Totem skin applied"));
            return true;
        }
        for (int i = 0; i < PALETTE.length; i++) {
            int[] sr = swatchRect(i);
            if (Gfx.in(mx, my, sr[0], sr[1], sr[2], sr[3])) {
                selectedColor = PALETTE[i];
                return true;
            }
        }
        int[] bCopy = skinActionBtn(0);
        if (Gfx.in(mx, my, bCopy[0], bCopy[1], bCopy[2], bCopy[3])) {
            editorPixels = TotemSkins.base();
            PvpConfig.I.totemSkinCustom = true;
            skinDirty = true;
            toast.accept(Lang.s("Copied vanilla totem"));
            return true;
        }
        int[] bClear = skinActionBtn(1);
        if (Gfx.in(mx, my, bClear[0], bClear[1], bClear[2], bClear[3])) {
            editorPixels = new int[256];
            skinDirty = true;
            return true;
        }
        int[] fb = fetchBtnRect();
        if (!fetching && Gfx.in(mx, my, fb[0], fb[1], fb[2], fb[3])) {
            String u = skinUser.trim();
            if (u.isEmpty()) {
                toast.accept(Lang.s("Enter a Minecraft username"));
                return true;
            }
            fetching = true;
            TotemSkins.fetchPlayer(u, px -> {
                fetching = false;
                if (px != null) {
                    editorPixels = px;
                    TotemSkins.setCustomPixels(editorPixels);
                    PvpConfig.I.totemSkinCustom = true;
                    PvpConfig.save();
                    TotemSkins.apply(Minecraft.getInstance());
                    skinDirty = false;
                    toast.accept(Lang.s("Loaded skin for") + " " + u);
                } else {
                    toast.accept(Lang.s("Could not load skin for") + " " + u);
                }
            });
            return true;
        }
        return false;
    }

    private void paintAt(double mx, double my) {
        int cs = cellSize(), gx = gridX(), gy = gridY();
        int px = (int) ((mx - gx) / cs);
        int py = (int) ((my - gy) / cs);
        if (px < 0 || px >= 16 || py < 0 || py >= 16) return;
        int col = erasing ? 0 : selectedColor;
        int idx = py * 16 + px;
        if (editorPixels[idx] != col) {
            editorPixels[idx] = col;
            skinDirty = true;
            if (!PvpConfig.I.totemSkinCustom && col != 0) {
                PvpConfig.I.totemSkinCustom = true;
            }
        }
    }

    public boolean drag(double mx, double my) {
        if (painting && sub == SKIN) {
            paintAt(mx, my);
            return true;
        }
        if (pressedRow != null) return pressedRow.drag(mx, my);
        return false;
    }

    public boolean release() {
        boolean used = painting || pressedRow != null;
        painting = false;
        if (pressedRow != null) { pressedRow.release(); pressedRow = null; }
        return used;
    }

    public boolean scroll(double mx, double my, double dy, int step) {
        if (sub == SKIN || sub == STATS) return false;
        List<Row> rows = subRows.get(sub);
        for (Row r : rows) {
            if (r.isOver(mx, my) && r.scroll(mx, my, dy, step)) return true;
        }
        targetScroll = Gfx.clamp(targetScroll - (float) dy * 16f, 0f, maxScroll(rows));
        return true;
    }

    public boolean keyPressed(KeyEvent e) {
        if (editingRow != null) {
            TextRow r = editingRow;
            boolean handled = r.keyPressed(e);
            if (!r.editing()) editingRow = null;
            return handled;
        }
        if (userFocused) {
            if (e.isEscape()) { userFocused = false; return true; }
            if (e.isConfirmation()) { userFocused = false; return true; }
            if (e.key() == 259 && !skinUser.isEmpty()) skinUser = skinUser.substring(0, skinUser.length() - 1);
            return true;
        }
        return false;
    }

    public boolean charTyped(CharacterEvent e) {
        if (editingRow != null) return editingRow.charTyped(e);
        if (userFocused && e.isAllowedChatCharacter() && skinUser.length() < 16) {
            skinUser += e.codepointAsString();
            return true;
        }
        return false;
    }

    public boolean onPngDrop(Path file) {
        int[] px = TotemSkins.importImage(file);
        if (px == null) return false;
        editorPixels = px;
        TotemSkins.setCustomPixels(editorPixels);
        PvpConfig.I.totemSkinCustom = true;
        PvpConfig.save();
        TotemSkins.apply(Minecraft.getInstance());
        skinDirty = false;
        toast.accept(Lang.s("Totem skin applied"));
        return true;
    }
}
