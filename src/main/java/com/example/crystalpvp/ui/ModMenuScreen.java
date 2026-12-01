package com.example.crystalpvp.ui;

import com.example.crystalpvp.CrystalPvpClient;
import com.example.crystalpvp.CustomSounds;
import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.SoundCat;
import com.example.crystalpvp.Speed;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Fully custom menu: nothing here uses vanilla buttons or widgets. */
public class ModMenuScreen extends Screen {
    private static final SoundEvent OPEN_SOUND =
            SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Gfx.MOD_ID, "ui_open"));

    private static final String[] TAB_LABEL = {"Speeds", "Sounds", "Inspector", "Presets", "Textures", "Updates", "Settings"};
    private static final String[] TAB_ICON = {"item_switch", "sound", "inspector", "presets", "textures", "reset", "settings"};
    private static final int SPEEDS = 0, SOUNDS = 1, INSPECTOR = 2, PRESETS = 3, TEXTURES = 4, UPDATES = 5, SETTINGS = 6;
    private static final int TABS = 7;

    private final Screen parent;
    private final List<List<Row>> tabRows = new ArrayList<>();
    private final List<Row> searchable = new ArrayList<>();
    private final float[] tabHover = new float[TABS];
    private final float[] tabActive = new float[TABS];
    private final PlayerModelPanel model = new PlayerModelPanel();
    private final InspectorView inspector = new InspectorView();
    private final PresetsView presets = new PresetsView(this::showToast);
    private final PacksView packs = new PacksView(this::showToast);
    private final UpdatesView updates = new UpdatesView(this::showToast);

    private int tab = SPEEDS;
    private String query = "";
    private boolean searchFocused = false;
    private TextRow editingRow = null;
    private float scroll = 0f, targetScroll = 0f;
    private Row pressed = null;
    private boolean soundPlayed = false;
    private long openNs, lastNs, confirmUntilNs = 0L, toastUntilNs = 0L;
    private String toast = "";
    private float searchGlow = 0f, resetHover = 0f, doneHover = 0f;
    private int lastMx, lastMy;

    // layout
    private int px, py, pw, ph, sideW, rightW, contentX, contentW, headerH, footerH, listX, listY, listW, listH;
    private int tabY0 = 0, tabStep = 26;

    public ModMenuScreen(Screen parent) {
        super(Component.literal("Crystal Optimizer"));
        this.parent = parent;
        openNs = lastNs = System.nanoTime();
        for (int i = 0; i < TABS; i++) tabRows.add(new ArrayList<>());
        Gfx.refreshTheme();
        tabActive[tab] = 1f;

        tabRows.get(SPEEDS).add(new ToggleRow("Master Speed Switch", "Turn every speed setting ON or OFF at once (vanilla delays when OFF).",
                "performance", "master all speeds on off disable enable global switch", true,
                () -> PvpConfig.I.masterSpeeds, v -> {
                    PvpConfig.I.masterSpeeds = v;
                    PvpConfig.save();
                    showToast(v ? "All speed settings switched ON" : "All speed settings switched OFF (vanilla delays)");
                }));
        tabRows.get(SPEEDS).add(new ActionRow("Optimize Mode", "One click: maximum cPvP speeds, explosion optimizer and smooth UI.",
                "explosion_opt", "optimize mode best fast auto apply one click boost max", "APPLY", this::applyOptimize));
        for (Speed s : Speed.values()) {
            tabRows.get(SPEEDS).add(new SliderRow(s.label, s.description, s.icon, s.keywords, 0, 100, s.def,
                    () -> PvpConfig.speed(s), v -> PvpConfig.setSpeed(s, v),
                    v -> s.vanillaDelay > 0 ? v + "%  (" + s.delayTicks(v) + "t)" : v + "%"));
        }
        for (SoundCat c : SoundCat.values()) tabRows.get(SOUNDS).add(new SoundRow(c));

        List<Row> st = tabRows.get(SETTINGS);
        st.add(new SliderRow("Theme Color", "Pick one of 30 accent colors for the whole menu.", "textures",
                "theme color accent purple pink red blue green custom", 0, 29, 0,
                () -> Gfx.clamp(PvpConfig.I.themeColor, 0, 29), v -> { PvpConfig.I.themeColor = v; Gfx.refreshTheme(); PvpConfig.save(); },
                v -> (v + 1) + " - " + Gfx.THEME_NAMES[Gfx.clamp(v, 0, 29)]));
        st.add(new SliderRow("Custom Color Hue", "Make your own accent color: turn this slider to any hue.", "textures",
                "custom color own picker hue rainbow make your color", 0, 359, 275,
                () -> Gfx.clamp(PvpConfig.I.customHue, 0, 359),
                v -> { PvpConfig.I.customHue = v; PvpConfig.I.customColor = true; Gfx.refreshTheme(); PvpConfig.save(); },
                v -> v + "\u00B0  #" + String.format("%06X", Gfx.customPreview(v, PvpConfig.I.customSat) & 0xFFFFFF)));
        st.add(new SliderRow("Custom Color Saturation", "How strong your custom color is (0 = grey, 100 = pure).", "textures",
                "custom color saturation strength grey pastel vivid", 0, 100, 85,
                () -> Gfx.clamp(PvpConfig.I.customSat, 0, 100),
                v -> { PvpConfig.I.customSat = v; PvpConfig.I.customColor = true; Gfx.refreshTheme(); PvpConfig.save(); },
                v -> v + "%"));
        st.add(new ToggleRow("Use Custom Color", "Accent color: use your own custom color instead of the palette.", "textures",
                "custom color own switch palette", false,
                () -> PvpConfig.I.customColor, v -> { PvpConfig.I.customColor = v; Gfx.refreshTheme(); PvpConfig.save(); }));
        st.add(new SliderRow("Theme Shade", "Make the accent color lighter or darker.", "textures",
                "theme shade brightness light dark color tone", 40, 160, 100,
                () -> Gfx.clamp(PvpConfig.I.themeShade, 40, 160), v -> { PvpConfig.I.themeShade = v; Gfx.refreshTheme(); PvpConfig.save(); },
                v -> v + "%"));
        st.add(new SliderRow("UI Style", "Default, Liquid Glass (iOS 26), Matte or Metallic.", "settings",
                "ui style iphone liquid glass ios 26 matte metallic theme flat", 0, 3, 0,
                () -> Gfx.clamp(PvpConfig.I.uiStyle, 0, 3), v -> { PvpConfig.I.uiStyle = v; PvpConfig.save(); },
                v -> Gfx.STYLE_NAMES[Gfx.clamp(v, 0, 3)]));
        st.add(new SliderRow("Animation Smoothness", "Normal, Smooth or Ultra Smooth menu motion.", "performance",
                "smooth animation ui motion slow fluid ultra level", 0, 2, 0,
                () -> Gfx.smoothLevel(), v -> { PvpConfig.I.smoothLevel = v; PvpConfig.save(); },
                v -> Gfx.SMOOTH_NAMES[Gfx.clamp(v, 0, 2)]));
        st.add(new ToggleRow("Explosion Optimizer", "Limits explosion particles and sounds per tick.", "explosion_opt",
                "explosion particle sound lag fps", true,
                () -> PvpConfig.I.explosionOptimizer, v -> { PvpConfig.I.explosionOptimizer = v; PvpConfig.save();
                    showToast(v ? "Explosion Optimizer ON" : "Explosion Optimizer OFF"); }));
        st.add(new SliderRow("Explosion Particle Cap", "Max explosion particles shown each tick.", "explosion_opt",
                "particle cap limit", 0, 10, 3,
                () -> PvpConfig.I.explosionParticleCap, v -> { PvpConfig.I.explosionParticleCap = v; PvpConfig.save(); },
                v -> v + " / tick"));
        st.add(new SliderRow("Explosion Sound Cap", "Max explosion sounds played each tick.", "sound",
                "sound cap limit", 0, 10, 2,
                () -> PvpConfig.I.explosionSoundCap, v -> { PvpConfig.I.explosionSoundCap = v; PvpConfig.save(); },
                v -> v + " / tick"));
        st.add(new ToggleRow("Performance Mode", "Reduces glow and heavy UI effects on weaker PCs.", "performance",
                "fps performance lag low end glow animation", false,
                () -> PvpConfig.I.performanceMode, v -> { PvpConfig.I.performanceMode = v; PvpConfig.save();
                    showToast(v ? "Performance Mode ON - effects reduced" : "Performance Mode OFF - full effects"); }));
        st.add(new ToggleRow("Hide Model In Perf Mode", "Hide the 3D player model only when Performance Mode is ON.", "inspector",
                "performance hide 3d model character preview", false,
                () -> PvpConfig.I.hideModelInPerf, v -> { PvpConfig.I.hideModelInPerf = v; PvpConfig.save(); }));
        st.add(new ToggleRow("3D Player Model", "Live 3D preview with armor in the side panel.", "inspector",
                "3d model player armor preview render", true,
                () -> PvpConfig.I.show3dModel, v -> { PvpConfig.I.show3dModel = v; PvpConfig.save(); }));
        st.add(new SliderRow("3D Player Model Size", "How large the player model is drawn in the side panel.", "inspector",
                "3d model player armor size scale preview", 25, 100, 60,
                () -> PvpConfig.I.modelScale, v -> { PvpConfig.I.modelScale = v; PvpConfig.save(); },
                v -> v + "%"));
        st.add(new SliderRow("Menu Opacity", "Lower it to see the game through the menu (transparency).", "settings",
                "menu background transparency opacity see through glass", 10, 100, 92,
                () -> PvpConfig.I.menuOpacity, v -> { PvpConfig.I.menuOpacity = v; PvpConfig.save(); },
                v -> v + "%"));
        st.add(new ToggleRow("Sharp Corners", "Square, angular menu corners instead of rounded ones.", "settings",
                "sharp square corners angular edges", true,
                () -> PvpConfig.I.sharpCorners, v -> { PvpConfig.I.sharpCorners = v; PvpConfig.save(); }));
        st.add(new ToggleRow("Auto Sort Inventory", "Moves newly picked up items to their layout slot.", "presets",
                "auto sort inventory layout pickup", false,
                () -> PvpConfig.I.autoSort, v -> { PvpConfig.I.autoSort = v; PvpConfig.save(); }));
        st.add(new ToggleRow("Drop Items Not In Preset", "Arranging a preset throws away items not in it.", "presets",
                "drop extras throw delete unused items ground inventory", false,
                () -> PvpConfig.I.dropExtras, v -> { PvpConfig.I.dropExtras = v; PvpConfig.save(); }));
        st.add(new SliderRow("Inventory Rearrange Speed", "Container clicks sent per tick when arranging.", "presets",
                "inventory arrange clicks speed sort", 1, 9, 3,
                () -> PvpConfig.I.invOpsPerTick, v -> { PvpConfig.I.invOpsPerTick = v; PvpConfig.save(); },
                v -> v + " / tick"));
        st.add(new TextRow("Update Repo", "Your private GitHub repo: owner/repo (click to type, right click to paste)", "reset",
                "update github repo private owner repository auto update", "owner/repo", 64, false,
                () -> PvpConfig.I.updateRepo, v -> { PvpConfig.I.updateRepo = v; PvpConfig.save(); },
                row -> beginEdit(row)));
        st.add(new TextRow("Update Token", "Optional GitHub token for a private repo (click to type, right click to paste).", "reset",
                "update github token private auth access key", "not set", 128, true,
                () -> PvpConfig.I.updateToken, v -> { PvpConfig.I.updateToken = v; PvpConfig.save(); },
                row -> beginEdit(row)));

        searchable.addAll(tabRows.get(SPEEDS));
        searchable.addAll(tabRows.get(SOUNDS));
        searchable.addAll(tabRows.get(SETTINGS));
    }

    /** One click: the settings that give the fastest, cleanest cPvP experience. */
    private void applyOptimize() {
        for (Speed s : Speed.values()) PvpConfig.setSpeed(s, 100);
        PvpConfig.I.masterSpeeds = true;
        PvpConfig.I.explosionOptimizer = true;
        PvpConfig.I.explosionParticleCap = 3;
        PvpConfig.I.explosionSoundCap = 2;
        PvpConfig.I.performanceMode = false;
        PvpConfig.I.smoothLevel = 1;
        PvpConfig.save();
        showToast("Optimize Mode applied: all speeds 100%, explosion optimizer ON");
    }

    private void beginEdit(TextRow row) {
        if (editingRow != null && editingRow != row) editingRow.stopEdit(true);
        presets.stopTyping();
        searchFocused = false;
        editingRow = row;
    }

    private void stopEditing(boolean save) {
        if (editingRow != null) { editingRow.stopEdit(save); editingRow = null; }
    }

    @Override protected void init() {
        pw = Math.min(this.width - 12, 600);
        ph = Math.min(this.height - 12, 330);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;
        sideW = 92;
        rightW = pw >= 500 ? 150 : 0;
        contentX = px + sideW;
        contentW = pw - sideW - rightW;
        headerH = 44;
        footerH = 26;
        tabY0 = py + 76;
        tabStep = Math.max(17, Math.min(26, (ph - 76 - 34) / TABS));
        listX = contentX + 8;
        listY = py + headerH;
        listW = contentW - 16;
        listH = ph - headerH - footerH;
        if (!soundPlayed) {
            soundPlayed = true;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(OPEN_SOUND, 1.0f, 0.9f));
        }
    }

    @Override public boolean isPauseScreen() { return false; }

    // ---------------------------------------------------------------- helpers

    private boolean rowsTab() { return !query.isEmpty() || tab == SPEEDS || tab == SOUNDS || tab == SETTINGS; }

    private List<Row> visibleRows() {
        if (!query.isEmpty()) {
            List<Row> out = new ArrayList<>();
            for (Row r : searchable) if (r.matches(query)) out.add(r);
            return out;
        }
        return rowsTab() ? tabRows.get(tab) : new ArrayList<>();
    }

    private static int totalHeight(List<Row> rows) { int t = 0; for (Row r : rows) t += r.h; return t; }
    private float maxScroll(List<Row> rows) { return Math.max(0, totalHeight(rows) + 4 - listH); }
    private static float ease(float t) { t = Gfx.clamp(t, 0f, 1f); float u = 1f - t; return 1f - u * u * u; }
    private float elapsed() { return (System.nanoTime() - openNs) / 1e9f; }
    private boolean splashActive() { return splashAlpha(elapsed()) > 0.02f; }

    private float splashAlpha(float t) {
        if (PvpConfig.I.performanceMode) return t < 0.5f ? 1f : 0f;
        return t < 1.0f ? 1f : Math.max(0f, 1f - (t - 1.0f) / 0.45f);
    }

    private void skipSplash() { if (elapsed() < 1.0f) openNs = System.nanoTime() - 1_000_000_000L; }

    private void showToast(String s) { toast = s; toastUntilNs = System.nanoTime() + 3_500_000_000L; }

    private int[] searchRect() {
        int w = Math.min(112, contentW - 150);
        return new int[]{contentX + contentW - w - 10, py + 12, w, 18};
    }
    private int[] resetAllRect() { return new int[]{contentX + 10, py + ph - footerH + 4, 64, 18}; }
    private int[] doneRect() { return new int[]{contentX + contentW - 10 - 48, py + ph - footerH + 4, 48, 18}; }
    private int[] tabRect(int i) {
        int h = Math.max(15, Math.min(22, tabStep - 3));
        return new int[]{px + 6, tabY0 + i * tabStep, sideW - 12, h};
    }
    private int[] modelRect() { return new int[]{contentX + contentW + 2, py + 8, rightW - 10, ph - 16}; }
    private boolean inList(double mx, double my) { return Gfx.in(mx, my, listX, listY, listW, listH); }

    private void button(GuiGraphics g, int[] r, String label, float hover, int accent) {
        Gfx.glow(g, r[0], r[1], r[2], r[3], 5, accent, hover);
        Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 5, Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, hover),
                Gfx.mix(Gfx.BORDER, accent, hover));
        Gfx.textCentered(g, this.font, label, r[0] + r[2] / 2, r[1] + 5, Gfx.TEXT);
    }

    // ---------------------------------------------------------------- render

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        Gfx.refreshTheme();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNs) / 1e9f);
        lastNs = now;
        lastMx = mx; lastMy = my;
        float t = elapsed();
        boolean perf = PvpConfig.I.performanceMode;
        float open = perf ? 1f : ease(t / 0.22f);
        float splash = splashAlpha(t);
        boolean interactive = splash < 0.02f;

        g.fill(0, 0, this.width, this.height, Gfx.alpha(0xFF000000, 0.58f * (PvpConfig.I.menuOpacity / 100f) * open));

        g.pose().pushMatrix();
        if (!perf && open < 1f) {
            float s = 0.94f + 0.06f * open;
            g.pose().translate(this.width / 2f, this.height / 2f);
            g.pose().scale(s, s);
            g.pose().translate(-this.width / 2f, -this.height / 2f);
        }

        float pulse = 0.5f + 0.5f * (float) Math.sin(now / 1e9 * 2.2);
        Gfx.glow(g, px, py, pw, ph, 10, Gfx.ACCENT2, 0.7f + 0.3f * pulse);
        Gfx.rrectBordered(g, px, py, pw, ph, 10, Gfx.PANEL, Gfx.BORDER);

        renderSidebar(g, mx, my, dt, pulse, interactive);
        renderHeader(g, mx, my, dt, interactive);
        renderList(g, mx, my, dt, interactive, pulse);
        renderFooter(g, mx, my, dt, interactive);
        if (rightW > 0) {
            int[] r = modelRect();
            model.render(g, this.font, r[0], r[1], r[2], r[3], mx, my, dt, interactive, pulse);
        }
        if (splash > 0.02f) {
            g.nextStratum(); // above the deferred 3D model
            renderSplash(g, t, splash, pulse);
        }

        g.pose().popMatrix();
    }

    private void renderSidebar(GuiGraphics g, int mx, int my, float dt, float pulse, boolean interactive) {
        boolean glass = Gfx.style() == Gfx.STYLE_IPHONE;
        if (PvpConfig.I.sharpCorners && !glass) {
            Gfx.rrect(g, px + 1, py + 1, sideW - 1, ph - 2, 0, Gfx.SIDEBAR);
        } else {
            g.enableScissor(px + 1, py + 1, px + sideW, py + ph - 1);
            Gfx.rrect(g, px + 1, py + 1, sideW + 10, ph - 2, 9, Gfx.SIDEBAR);
            if (glass) {
                // a soft accent tint makes the sidebar read as a glass pane
                Gfx.rrect(g, px + 1, py + 1, sideW + 10, ph - 2, 9, Gfx.alpha(Gfx.ACCENT, 0.10f));
                g.fill(px + 1, py + 1, px + sideW, py + 2, Gfx.alpha(0xFFFFFFFF, 0.18f));
            }
            g.disableScissor();
        }
        g.fill(px + sideW, py + 8, px + sideW + 1, py + ph - 8, Gfx.panelColor(Gfx.BORDER));

        int ls = 40, lx = px + (sideW - ls) / 2, ly = py + 8;
        Gfx.glow(g, lx + 6, ly + 6, ls - 12, ls - 12, 10, Gfx.ACCENT, 0.5f + 0.5f * pulse);
        Gfx.logo(g, lx, ly, ls, 1f);
        Gfx.textCentered(g, this.font, "CRYSTAL", px + sideW / 2, py + 52, Gfx.TEXT);
        Gfx.textCentered(g, this.font, "OPTIMIZER", px + sideW / 2, py + 62, Gfx.ACCENT);

        for (int i = 0; i < TABS; i++) {
            int[] r = tabRect(i);
            boolean hov = interactive && Gfx.in(mx, my, r[0], r[1], r[2], r[3]);
            tabHover[i] = Gfx.approach(tabHover[i], hov ? 1f : 0f, dt, 14f);
            tabActive[i] = Gfx.approach(tabActive[i], (i == tab && query.isEmpty()) ? 1f : 0f, dt, 14f);
            float a = Math.max(tabActive[i], tabHover[i] * 0.5f);
            Gfx.glow(g, r[0], r[1], r[2], r[3], 5, Gfx.ACCENT, tabActive[i]);
            if (glass) {
                Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 9,
                        Gfx.mix(Gfx.SIDEBAR, Gfx.ACCENT2, a * 0.75f), tabActive[i] > 0.05f ? Gfx.ACCENT : Gfx.BORDER);
            } else {
                Gfx.rrect(g, r[0], r[1], r[2], r[3], 5, Gfx.mix(Gfx.SIDEBAR, Gfx.ACCENT2, a * 0.85f));
            }
            if (tabActive[i] > 0.05f) Gfx.rrect(g, r[0], r[1] + 4, 2, r[3] - 8, 1, Gfx.alpha(Gfx.ACCENT, tabActive[i]));
            int is = Math.min(14, r[3] - 4);
            Gfx.icon(g, TAB_ICON[i], r[0] + 6, r[1] + (r[3] - is) / 2, is, 1f);
            Gfx.text(g, this.font, TAB_LABEL[i], r[0] + 24, r[1] + (r[3] - 8) / 2, Gfx.TEXT);
        }

        Gfx.textScaled(g, this.font, "Made by", px + 12, py + ph - 24, 0.75f, Gfx.DIM);
        Gfx.text(g, this.font, "SONRUHIN", px + 12, py + ph - 15, Gfx.ACCENT);
    }

    private String subtitle() {
        if (!query.isEmpty()) { int n = visibleRows().size(); return n + (n == 1 ? " match" : " matches"); }
        switch (tab) {
            case SOUNDS: return "Per-sound mute, volume and custom files (drop .ogg/.wav here)";
            case INSPECTOR: return "Enchantments and stats of your armor";
            case PRESETS: return "cPvP profiles, inventory layout, import / export, drop extras";
            case TEXTURES: return "Switch cPvP resource packs: obsidian, anchor, crystal, HUD and items";
            case UPDATES: return "Check your GitHub repo and install new versions without leaving the game";
            case SETTINGS: return "Theme, custom color, Liquid Glass UI, smoothing, performance and updates";
            default: return PvpConfig.I.masterSpeeds
                    ? "Master switch ON - hover a slider and use the mouse wheel (Shift x5, Ctrl x10)"
                    : "Master switch OFF - every speed is vanilla until you turn it back on";
        }
    }

    private void renderHeader(GuiGraphics g, int mx, int my, float dt, boolean interactive) {
        String title = query.isEmpty() ? TAB_LABEL[tab] : "Search results";
        Gfx.textScaled(g, this.font, title, contentX + 12, py + 9, 1.3f, Gfx.TEXT);
        String sub = subtitle();
        float subScale = 0.72f;
        int subMax = (int) ((searchRect()[0] - (contentX + 14)) / subScale);
        while (sub.length() > 4 && this.font.width(sub) > subMax) sub = sub.substring(0, sub.length() - 4) + "...";
        Gfx.textScaled(g, this.font, sub, contentX + 12, py + 27, subScale, Gfx.DIM);

        int[] s = searchRect();
        searchGlow = Gfx.approach(searchGlow, searchFocused ? 1f : 0f, dt, 14f);
        Gfx.glow(g, s[0], s[1], s[2], s[3], 5, Gfx.ACCENT, searchGlow);
        Gfx.rrectBordered(g, s[0], s[1], s[2], s[3], 5, Gfx.TRACK, Gfx.mix(Gfx.BORDER, Gfx.ACCENT, searchGlow));
        Gfx.icon(g, "search", s[0] + 4, s[1] + 3, 12, 0.9f);
        String shown = query;
        int maxW = s[2] - 24;
        while (!shown.isEmpty() && this.font.width(shown) > maxW) shown = shown.substring(1);
        if (shown.isEmpty() && !searchFocused) Gfx.text(g, this.font, "Search...", s[0] + 20, s[1] + 5, Gfx.DIM);
        else Gfx.text(g, this.font, shown, s[0] + 20, s[1] + 5, Gfx.TEXT);
        if (searchFocused && (System.nanoTime() / 500_000_000L) % 2 == 0) {
            int cx = s[0] + 20 + this.font.width(shown);
            g.fill(cx, s[1] + 4, cx + 1, s[1] + 14, Gfx.TEXT);
        }
        g.fill(contentX + 8, py + headerH - 2, contentX + contentW - 8, py + headerH - 1, Gfx.panelColor(Gfx.BORDER));
    }

    private void renderList(GuiGraphics g, int mx, int my, float dt, boolean interactive, float pulse) {
        g.enableScissor(listX - 4, listY, listX + listW + 4, listY + listH);
        boolean listHover = interactive && inList(mx, my);

        if (query.isEmpty() && tab == INSPECTOR) {
            if (rightW > 0) inspector.render(g, this.font, listX, listY + 2, listW - 4, listH - 4, mx, my, dt, listHover);
            else model.render(g, this.font, listX, listY + 2, listW - 4, listH - 4, mx, my, dt, listHover, pulse);
        } else if (query.isEmpty() && tab == PRESETS) {
            presets.render(g, this.font, listX, listY + 2, listW - 8, listH - 4, mx, my, dt, listHover);
        } else if (query.isEmpty() && tab == TEXTURES) {
            packs.render(g, this.font, listX, listY + 2, listW - 8, listH - 4, mx, my, dt, listHover);
        } else if (query.isEmpty() && tab == UPDATES) {
            updates.render(g, this.font, listX, listY + 2, listW - 8, listH - 4, mx, my, dt, listHover);
        } else {
            List<Row> rows = visibleRows();
            float ms = maxScroll(rows);
            targetScroll = Gfx.clamp(targetScroll, 0f, ms);
            scroll = Gfx.approach(scroll, targetScroll, dt, 18f);
            if (PvpConfig.I.performanceMode) scroll = targetScroll;

            if (rows.isEmpty()) {
                Gfx.textCentered(g, this.font, "No settings match \"" + query + "\"", listX + listW / 2, listY + 30, Gfx.DIM);
            } else {
                int y = listY + 4 - Math.round(scroll);
                for (Row r : rows) {
                    if (y + r.h >= listY && y <= listY + listH) r.render(g, this.font, listX, y, listW - 6, mx, my, listHover, dt);
                    y += r.h;
                }
                if (ms > 0) {
                    int total = totalHeight(rows) + 4;
                    int th = Math.max(16, Math.round(listH * listH / (float) total));
                    int ty = listY + Math.round((listH - th) * (scroll / ms));
                    Gfx.rrect(g, listX + listW - 3, ty, 3, th, 1, Gfx.alpha(Gfx.ACCENT, 0.6f));
                }
            }
        }
        g.disableScissor();
    }

    private void renderFooter(GuiGraphics g, int mx, int my, float dt, boolean interactive) {
        g.fill(contentX + 8, py + ph - footerH, contentX + contentW - 8, py + ph - footerH + 1, Gfx.panelColor(Gfx.BORDER));
        int[] rr = resetAllRect(), dr = doneRect();
        resetHover = Gfx.approach(resetHover, interactive && Gfx.in(mx, my, rr[0], rr[1], rr[2], rr[3]) ? 1f : 0f, dt, 14f);
        doneHover = Gfx.approach(doneHover, interactive && Gfx.in(mx, my, dr[0], dr[1], dr[2], dr[3]) ? 1f : 0f, dt, 14f);
        boolean confirming = System.nanoTime() < confirmUntilNs;
        button(g, rr, confirming ? "Sure?" : "Reset All", resetHover, confirming ? Gfx.BAD : Gfx.ACCENT);
        button(g, dr, "Done", doneHover, Gfx.ACCENT);

        int dx = rr[0] + rr[2] + 10;
        boolean showToast = System.nanoTime() < toastUntilNs;
        String msg = showToast ? toast : "Saved automatically";
        Gfx.rrect(g, dx, py + ph - footerH + 11, 4, 4, 2, showToast ? Gfx.WARN : Gfx.GOOD);
        float scale = 0.75f;
        int maxW = (int) ((dr[0] - 8 - (dx + 8)) / scale);
        while (msg.length() > 4 && this.font.width(msg) > maxW) msg = msg.substring(0, msg.length() - 4) + "...";
        Gfx.textScaled(g, this.font, msg, dx + 8, py + ph - footerH + 9, scale, showToast ? Gfx.TEXT : Gfx.DIM);
    }

    private void renderSplash(GuiGraphics g, float t, float splash, float pulse) {
        Gfx.rrect(g, px, py, pw, ph, 10, Gfx.alpha(0xFF000000, 0.97f * splash));
        float in = ease((t - 0.05f) / 0.35f) * splash;
        int cx = px + pw / 2, cy = py + ph / 2;
        int ls = Math.min(96, ph - 110);
        Gfx.glow(g, cx - ls / 2 + 14, cy - ls / 2 - 24 + 14, ls - 28, ls - 28, 16, Gfx.ACCENT, in * (0.6f + 0.4f * pulse));
        Gfx.logo(g, cx - ls / 2, cy - ls / 2 - 24, ls, in);
        String a = "Crystal Optimizer", b = "Made by SONRUHIN";
        Gfx.textScaled(g, this.font, a, cx - (int) (this.font.width(a) * 1.6f / 2), cy + ls / 2 - 14, 1.6f, Gfx.alpha(Gfx.TEXT, in));
        Gfx.textScaled(g, this.font, b, cx - (int) (this.font.width(b) * 1.1f / 2), cy + ls / 2 + 8, 1.1f, Gfx.alpha(Gfx.ACCENT, in));
    }

    // ---------------------------------------------------------------- input

    private void stopTyping() { searchFocused = false; presets.stopTyping(); stopEditing(true); }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y();
        if (splashActive()) { skipSplash(); return true; }
        if (editingRow != null && !editingRow.isOver(mx, my)) stopEditing(true);

        int[] s = searchRect();
        boolean onSearch = e.button() == 0 && Gfx.in(mx, my, s[0], s[1], s[2], s[3]);
        if (!onSearch) searchFocused = false;
        if (onSearch) { presets.stopTyping(); stopEditing(true); searchFocused = true; return true; }

        // preset view takes both mouse buttons (right click clears a layout slot)
        if (query.isEmpty() && tab == PRESETS && inList(mx, my)) {
            if (presets.click(mx, my, e.button())) return true;
        }
        if (query.isEmpty() && tab == TEXTURES && inList(mx, my)) {
            if (packs.click(mx, my, e.button())) return true;
        }
        if (query.isEmpty() && tab == UPDATES && inList(mx, my)) {
            if (updates.click(mx, my, e.button())) return true;
        }
        if (e.button() == 1 && rowsTab() && inList(mx, my)) {
            for (Row r : visibleRows()) {
                if (r instanceof TextRow tr && tr.isOver(mx, my)) {
                    tr.pasteFromClipboard();
                    showToast("Pasted into " + r.name);
                    return true;
                }
            }
        }
        if (e.button() != 0) return false;

        if (rightW > 0) {
            int[] m = modelRect();
            if (Gfx.in(mx, my, m[0], m[1], m[2], m[3]) && model.mouseClicked(mx, my)) { presets.stopTyping(); return true; }
        } else if (query.isEmpty() && tab == INSPECTOR && inList(mx, my) && model.mouseClicked(mx, my)) {
            return true;
        }

        for (int i = 0; i < TABS; i++) {
            int[] r = tabRect(i);
            if (Gfx.in(mx, my, r[0], r[1], r[2], r[3])) {
                stopTyping();
                tab = i; query = ""; targetScroll = 0f; scroll = 0f;
                if (i == TEXTURES) packs.invalidate();
                if (i == UPDATES) updates.invalidate();
                return true;
            }
        }
        int[] rr = resetAllRect(), dr = doneRect();
        if (Gfx.in(mx, my, dr[0], dr[1], dr[2], dr[3])) { onClose(); return true; }
        if (Gfx.in(mx, my, rr[0], rr[1], rr[2], rr[3])) {
            long now = System.nanoTime();
            if (now < confirmUntilNs) { PvpConfig.resetAll(); confirmUntilNs = 0L; showToast("Settings reset to defaults (presets kept)"); }
            else confirmUntilNs = now + 3_000_000_000L;
            return true;
        }
        if (rowsTab() && inList(mx, my)) {
            for (Row r : visibleRows()) {
                if (r.isOver(mx, my) && r.click(mx, my)) { pressed = r; return true; }
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (model.mouseDragged(dx)) return true;
        if (pressed != null) return pressed.drag(e.x(), e.y());
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        boolean used = model.mouseReleased();
        if (pressed != null) { pressed.release(); pressed = null; return true; }
        return used;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (splashActive() || !inList(mx, my)) return false;
        if (query.isEmpty() && tab == PRESETS) return presets.scroll(sy, (int) mx);
        if (query.isEmpty() && tab == TEXTURES) return packs.scroll(sy);
        if (query.isEmpty() && tab == UPDATES) return updates.scroll(sy);
        if (!rowsTab()) return false;

        int step = 1;
        var win = this.minecraft.getWindow();
        if (InputConstants.isKeyDown(win, InputConstants.KEY_LCONTROL)) step = 10;
        else if (InputConstants.isKeyDown(win, InputConstants.KEY_LSHIFT)) step = 5;
        List<Row> rows = visibleRows();
        for (Row r : rows) {
            if (r.isOver(mx, my) && r.scroll(mx, my, sy, step)) return true;
        }
        targetScroll = Gfx.clamp(targetScroll - (float) sy * 30f, 0f, maxScroll(rows));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (splashActive()) {
            if (e.isEscape()) onClose(); else skipSplash();
            return true;
        }
        if (presets.typing()) return presets.keyPressed(e);
        if (editingRow != null) {
            TextRow row = editingRow;
            boolean handled = row.keyPressed(e);
            if (!row.editing()) editingRow = null;   // Enter or Escape finished the edit
            return handled;
        }
        if (searchFocused) {
            if (e.isEscape()) {
                if (!query.isEmpty()) query = ""; else searchFocused = false;
                targetScroll = 0f;
            } else if (e.key() == InputConstants.KEY_BACKSPACE && !query.isEmpty()) {
                query = query.substring(0, query.length() - 1);
                targetScroll = 0f;
            }
            return true;
        }
        if (e.isEscape()) { onClose(); return true; }
        // same key as the open key closes the menu (ignore key-repeat right after opening)
        if (CrystalPvpClient.menuKey() != null && CrystalPvpClient.menuKey().matches(e) && elapsed() > 0.35f) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (presets.typing()) return presets.charTyped(e);
        if (editingRow != null) return editingRow.charTyped(e);
        if (searchFocused && e.isAllowedChatCharacter() && query.length() < 30) {
            query += e.codepointAsString();
            targetScroll = 0f;
            return true;
        }
        return false;
    }

    /** Drop a .ogg / .wav on the window: it is copied to config/crystalpvp/sounds and assigned to the hovered sound block. */
    @Override
    public void onFilesDrop(List<Path> files) {
        String last = null;
        for (Path p : files) {
            String n = CustomSounds.importFile(p);
            if (n != null) last = n;
        }
        if (last == null) { showToast("Only .ogg and .wav files are supported"); return; }
        if (rowsTab() && inList(lastMx, lastMy)) {
            for (Row r : visibleRows()) {
                if (r.isOver(lastMx, lastMy) && r.onFileDrop(last)) { showToast("Assigned \"" + last + "\" to " + r.name); return; }
            }
        }
        showToast("Imported \"" + last + "\" - drop it on a sound block or pick it with the File button");
    }

    @Override
    public void onClose() {
        presets.stopTyping();
        stopEditing(true);
        PvpConfig.save();
        this.minecraft.setScreen(parent);
    }
}