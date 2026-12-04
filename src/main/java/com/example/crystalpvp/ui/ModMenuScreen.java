package com.example.crystalpvp.ui;

import com.example.crystalpvp.CrystalPvpClient;
import com.example.crystalpvp.CustomSounds;
import com.example.crystalpvp.Lang;
import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.SoundCat;
import com.example.crystalpvp.Speed;
import com.example.crystalpvp.module.HudOverlay;
import com.example.crystalpvp.module.WarningHud;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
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

    private static final String[] TAB_LABEL = {"Speeds", "Sounds", "HUD", "Modules", "Totem", "Keybinds", "Inspector", "Presets", "Textures", "Updates", "Settings"};
    private static final String[] TAB_ICON = {"item_switch", "sound", "hud", "performance", "totem", "keys", "inspector", "presets", "textures", "reset", "settings"};
    private static final int SPEEDS = 0, SOUNDS = 1, HUD = 2, MODULES = 3, TOTEM = 4, KEYBINDS = 5, INSPECTOR = 6,
            PRESETS = 7, TEXTURES = 8, UPDATES = 9, SETTINGS = 10;
    private static final int TABS = 11;
    private static final int HUD_GENERAL = 0, HUD_ARMOR = 1, HUD_CROSSHAIR = 2, HUD_TOTEM = 3;
    private static final int HUD_CATEGORY_COUNT = 4;

    private final Screen parent;
    private final List<List<Row>> tabRows = new ArrayList<>();
    private final List<List<Row>> hudCategories = new ArrayList<>();
    private final List<Row> searchable = new ArrayList<>();
    private final float[] tabHover = new float[TABS];
    private final float[] tabActive = new float[TABS];
    private final PlayerModelPanel model = new PlayerModelPanel();
    private final InspectorView inspector = new InspectorView();
    private final TotemView totemView = new TotemView(this::showToast);
    private final PresetsView presets = new PresetsView(this::showToast);
    private final KeybindsView keybinds = new KeybindsView(this::showToast);
    private final PacksView packs = new PacksView(this::showToast);
    private final UpdatesView updates = new UpdatesView(this::showToast);

    private int tab = SPEEDS;
    private int hudCategory = HUD_GENERAL;
    private String query = "";
    private boolean searchFocused = false;
    private TextRow editingRow = null;
    private float scroll = 0f, targetScroll = 0f;
    private Row pressed = null;
    private boolean soundPlayed = false;
    private long openNs, lastNs, confirmUntilNs = 0L, toastUntilNs = 0L;
    private String toast = "";
    private float searchGlow = 0f, resetHover = 0f, doneHover = 0f, inspectHover = 0f;
    private int lastMx, lastMy;

    // layout
    private int px, py, pw, ph, sideW, rightW, contentX, contentW, headerH, footerH, listX, listY, listW, listH;
    private int tabY0 = 0, tabStep = 26;
    private float tabScroll = 0f, tabTargetScroll = 0f;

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

        // ---------------------------------------------------------------- HUD tab (the original flat layout/settings view)
        List<Row> hud = tabRows.get(HUD);
        hud.add(new ToggleRow("HUD Master Switch", "Turn the whole HUD on or off.", "hud",
                "hud master switch on off cps ping armor show", true,
                () -> PvpConfig.I.hudEnabled, v -> { PvpConfig.I.hudEnabled = v; PvpConfig.save(); }));
        hud.add(new CycleRow("HUD Background", "Background behind HUD elements: Vanilla, Box or Clean.", "hud",
                "background panel box transparent none vanilla clean hud", 1,
                new String[]{"Vanilla", "Box", "Clean"},
                () -> PvpConfig.I.hudBackground, v -> { PvpConfig.I.hudBackground = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("CPS Counter", "Shows your clicks per second in the top left corner.", "item_switch",
                "cps clicks per second counter left click right", true,
                () -> PvpConfig.I.hudShow[HudOverlay.CPS], v -> { PvpConfig.I.hudShow[HudOverlay.CPS] = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Ping Display", "Shows your current server ping in milliseconds.", "performance",
                "ping latency network server ms", true,
                () -> PvpConfig.I.hudShow[HudOverlay.PING], v -> { PvpConfig.I.hudShow[HudOverlay.PING] = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Helmet", "Show the helmet and its durability inside a square slot.", "inspector",
                "helmet armor head durability bar", true,
                () -> PvpConfig.I.hudShow[HudOverlay.HELMET], v -> { PvpConfig.I.hudShow[HudOverlay.HELMET] = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Chestplate", "Show the chestplate and its durability inside a square slot.", "inspector",
                "chestplate armor chest durability bar", true,
                () -> PvpConfig.I.hudShow[HudOverlay.CHEST], v -> { PvpConfig.I.hudShow[HudOverlay.CHEST] = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Leggings", "Show the leggings and their durability inside a square slot.", "inspector",
                "leggings armor legs durability bar", true,
                () -> PvpConfig.I.hudShow[HudOverlay.LEGS], v -> { PvpConfig.I.hudShow[HudOverlay.LEGS] = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Boots", "Show the boots and their durability inside a square slot.", "inspector",
                "boots armor feet durability bar", true,
                () -> PvpConfig.I.hudShow[HudOverlay.FEET], v -> { PvpConfig.I.hudShow[HudOverlay.FEET] = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Crosshair Indicators", "Crosshair Addons pixel indicators around the vanilla crosshair.", "hud",
                "crosshair addons entity elytra rocket hitmarker shield", true,
                () -> PvpConfig.I.crosshairEnabled, v -> { PvpConfig.I.crosshairEnabled = v; PvpConfig.save(); }));
        hud.add(new SliderRow("Crosshair Accent Color", "Set one color for all crosshair indicators.", "textures",
                "crosshair color accent theme", 0, 16, 8,
                () -> PvpConfig.I.crosshairColor[0],
                v -> {
                    for (int i = 0; i < PvpConfig.I.crosshairColor.length; i++) PvpConfig.I.crosshairColor[i] = v;
                    PvpConfig.save();
                },
                v -> v == 0 ? Lang.s("Theme") : v + "  #" + String.format("%06X", HudOverlay.colorFromIndex(v) & 0xFFFFFF)));
        hud.add(new ToggleRow("Totem Warning", "Show the warning and icon directly below the crosshair.", "totem",
                "totem warning no totems left offhand crosshair icon", true,
                () -> PvpConfig.I.hudShow[HudOverlay.TOTEM], v -> { PvpConfig.I.hudShow[HudOverlay.TOTEM] = v; PvpConfig.save(); }));
        hud.add(new SliderRow("Totem Warning Size", "Size of the warning icon and message under the crosshair.",
                "totem", "totem warning size scale", 50, 200, 100,
                () -> PvpConfig.I.totemWarningScale, v -> {
                    PvpConfig.I.totemWarningScale = v;
                    PvpConfig.save();
                }, v -> v + "%"));
        hud.add(new SliderRow("Totem Warning Color", "Set the warning color independently from the rest of the HUD.",
                "textures", "totem warning color theme", 0, 16, 0,
                () -> PvpConfig.I.totemWarningColor, v -> {
                    PvpConfig.I.totemWarningColor = v;
                    PvpConfig.save();
                }, HudOverlay::colorName));
        hud.add(new ToggleRow("Last Totem Warning", "Show \"No totems left!\" below crosshair when your last totem pops.",
                "totem", "last totem warning no totems left alert", true,
                () -> PvpConfig.I.lastTotemWarning, v -> { PvpConfig.I.lastTotemWarning = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Warn When Offhand Empty", "Show \"Totem not in offhand\" while you have totems in inventory.",
                "totem", "offhand empty warning missing totem", true,
                () -> PvpConfig.I.totemWarnMissing, v -> { PvpConfig.I.totemWarnMissing = v; PvpConfig.save(); }));
        hud.add(new SliderRow("Warning Style", "How the warning below the crosshair is drawn.",
                "totem", "totem warning style icon text", 0, 2, 0,
                () -> PvpConfig.I.totemWarningStyle, v -> { PvpConfig.I.totemWarningStyle = v; PvpConfig.save(); },
                v -> Lang.s(WarningHud.STYLE_NAMES[Gfx.clamp(v, 0, 2)])));
        hud.add(new SliderRow("Warning Text Mode", "Use default warning message or your own custom text.",
                "totem", "totem warning text default custom", 0, 1, 0,
                () -> PvpConfig.I.totemWarningTextMode, v -> { PvpConfig.I.totemWarningTextMode = v; PvpConfig.save(); },
                v -> Lang.s(WarningHud.TEXT_MODE_NAMES[Gfx.clamp(v, 0, 1)])));
        hud.add(new TextRow("Custom Warning Text", "Text shown when Warning Text Mode is Custom (max 32 chars).",
                "totem", "custom warning text message", Lang.s("No totems left!"), 32, false,
                () -> PvpConfig.I.customWarningText, v -> { PvpConfig.I.customWarningText = v; PvpConfig.save(); },
                this::beginEdit));
        hud.add(new ToggleRow("Hand Durability", "Show the durability of the item in your main hand.", "inspector",
                "hand durability item tool damage percent", false,
                () -> PvpConfig.I.hudShow[HudOverlay.HAND], v -> { PvpConfig.I.hudShow[HudOverlay.HAND] = v; PvpConfig.save(); }));
        hud.add(new SliderRow("Armor Style", "Use the original square Armor HUD slot or a plain card.", "inspector",
                "armor style card hotbar slot look", 0, 1, 1,
                () -> PvpConfig.I.hudArmorStyle, v -> { PvpConfig.I.hudArmorStyle = v; PvpConfig.save(); },
                v -> v == 0 ? Lang.s("Card") : Lang.s("Hotbar Slot")));
        hud.add(new SliderRow("Durability Display", "How remaining armor durability is displayed.", "inspector",
                "durability display percent number both bar only", 0, 3, 0,
                () -> PvpConfig.I.hudArmorDurability, v -> { PvpConfig.I.hudArmorDurability = v; PvpConfig.save(); },
                v -> Lang.s(new String[]{"Percent", "Number", "Both", "Bar only"}[Gfx.clamp(v, 0, 3)])));
        hud.add(new ToggleRow("Durability Bar", "Draw the durability bar inside each armor slot.", "inspector",
                "durability bar color green red", true,
                () -> PvpConfig.I.armorHudBar, v -> { PvpConfig.I.armorHudBar = v; PvpConfig.save(); }));
        hud.add(new SliderRow("Crosshair Icon Scale", "Resize the reference pixel-grid indicators.", "hud",
                "crosshair icon scale size", 50, 200, 100,
                () -> PvpConfig.I.crosshairScale, v -> { PvpConfig.I.crosshairScale = v; PvpConfig.save(); },
                v -> v + "%"));
        hud.add(new SliderRow("Crosshair Icon Opacity", "How solid the indicator icons and totem warning are drawn.", "hud",
                "crosshair icon opacity transparency solid", 30, 100, 85,
                () -> PvpConfig.I.crosshairIconOpacity, v -> { PvpConfig.I.crosshairIconOpacity = v; PvpConfig.save(); },
                v -> v + "%"));
        hud.add(new SliderRow("Attack Indicator Gap", "Move the vanilla attack indicator only when it overlaps an add-on icon.", "hud",
                "crosshair attack indicator gap", -5, 10, -2,
                () -> PvpConfig.I.crosshairGap, v -> { PvpConfig.I.crosshairGap = v; PvpConfig.save(); },
                v -> v + Lang.s("px")));
        hud.add(new ToggleRow("Show In Third Person", "Keep indicators visible in third-person camera.", "hud",
                "crosshair third person camera", false,
                () -> PvpConfig.I.crosshairThirdPerson, v -> { PvpConfig.I.crosshairThirdPerson = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Environment Blend", "Invert the icons against the background like the crosshair.", "hud",
                "crosshair environment blend invert", true,
                () -> PvpConfig.I.crosshairInvert, v -> { PvpConfig.I.crosshairInvert = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Entity Indicator", "Show the selected entity pixel icon when targeted.", "inspector",
                "crosshair entity target indicator", true,
                () -> PvpConfig.I.crosshairEntityEnabled, v -> { PvpConfig.I.crosshairEntityEnabled = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Show All Entities", "Disable the entity type filter.", "inspector",
                "crosshair entity all filter", false,
                () -> PvpConfig.I.crosshairEntityShowAll, v -> { PvpConfig.I.crosshairEntityShowAll = v; PvpConfig.save(); }));
        hud.add(new TextRow("Entity Types", "Comma-separated entity IDs, used while Show All is off.", "inspector",
                "crosshair entity list filter ids", "player", 160, false,
                () -> PvpConfig.I.crosshairEntityTypes,
                v -> { PvpConfig.I.crosshairEntityTypes = v.toLowerCase(java.util.Locale.ROOT); PvpConfig.save(); },
                this::beginEdit));
        hud.add(new ToggleRow("Elytra Indicator", "Show whenever an elytra is equipped in the chest slot.", "textures",
                "crosshair elytra equipped", true,
                () -> PvpConfig.I.crosshairElytraEnabled, v -> { PvpConfig.I.crosshairElytraEnabled = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Rocket Indicator", "Show real firework-boost progress while flying with an elytra.", "textures",
                "crosshair rocket firework boost", true,
                () -> PvpConfig.I.crosshairRocketEnabled, v -> { PvpConfig.I.crosshairRocketEnabled = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Hide Rocket Without Elytra", "Match the reference mod's elytra-only rocket indicator.", "textures",
                "crosshair rocket hide without elytra", true,
                () -> PvpConfig.I.crosshairRocketHideWithoutElytra,
                v -> { PvpConfig.I.crosshairRocketHideWithoutElytra = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Hitmarker", "Show the reference hitmarker on server arrow-hit events.", "item_switch",
                "crosshair hitmarker arrow hit", true,
                () -> PvpConfig.I.crosshairHitmarkerEnabled, v -> { PvpConfig.I.crosshairHitmarkerEnabled = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Hitmarker On Attack", "Also trigger the hitmarker on your attack input.", "item_switch",
                "crosshair hitmarker attack input", false,
                () -> PvpConfig.I.crosshairHitmarkerOnAttack, v -> { PvpConfig.I.crosshairHitmarkerOnAttack = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Hitmarker Stop On Animation End", "Stop the hitmarker after its icon animation completes.", "item_switch",
                "crosshair hitmarker animation end stop", true,
                () -> PvpConfig.I.crosshairHitmarkerStopOnAnimationEnd,
                v -> { PvpConfig.I.crosshairHitmarkerStopOnAnimationEnd = v; PvpConfig.save(); }));
        hud.add(new SliderRow("Hitmarker Duration", "Duration when animation-end stopping is disabled.", "item_switch",
                "crosshair hitmarker duration ticks", 1, 40, 15,
                () -> PvpConfig.I.crosshairHitmarkerDuration,
                v -> { PvpConfig.I.crosshairHitmarkerDuration = v; PvpConfig.save(); },
                v -> v + " " + Lang.s("ticks")));
        hud.add(new ToggleRow("Shield Indicator", "Show the shield pixel icon while the targeted player blocks.", "inspector",
                "crosshair shield blocking", false,
                () -> PvpConfig.I.crosshairShieldEnabled, v -> { PvpConfig.I.crosshairShieldEnabled = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Shield Break Indicator", "Show the reference animation after an opponent's shield breaks.", "inspector",
                "crosshair shield break disable", false,
                () -> PvpConfig.I.crosshairShieldBreakEnabled, v -> { PvpConfig.I.crosshairShieldBreakEnabled = v; PvpConfig.save(); }));
        hud.add(new ToggleRow("Shield Break Stop On Animation End", "Stop the shield animation after its frames complete.", "inspector",
                "crosshair shield break animation end stop", true,
                () -> PvpConfig.I.crosshairShieldBreakStopOnAnimationEnd,
                v -> { PvpConfig.I.crosshairShieldBreakStopOnAnimationEnd = v; PvpConfig.save(); }));
        hud.add(new SliderRow("Shield Break Duration", "Duration when animation-end stopping is disabled.", "inspector",
                "crosshair shield break duration ticks", 1, 40, 15,
                () -> PvpConfig.I.crosshairShieldBreakDuration,
                v -> { PvpConfig.I.crosshairShieldBreakDuration = v; PvpConfig.save(); },
                v -> v + " " + Lang.s("ticks")));
        String[] crosshairColorNames = {"Entity", "Elytra", "Rocket", "Hitmarker", "Shield", "Shield Break"};
        for (int i = 0; i < crosshairColorNames.length; i++) {
            final int idx = i;
            hud.add(new SliderRow(Lang.s(crosshairColorNames[i]) + " " + Lang.s("Icon Color"), "Select an icon color independent of the menu theme.", "textures",
                    "crosshair icon color white theme", 0, 16, 8,
                    () -> PvpConfig.I.crosshairColor[idx],
                    v -> { PvpConfig.I.crosshairColor[idx] = v; PvpConfig.save(); },
                    v -> v == 0 ? Lang.s("Theme")
                            : v + "  #" + String.format("%06X", HudOverlay.colorFromIndex(v) & 0xFFFFFF)));
        }
        hud.add(new SliderRow("HUD Scale", "Global size of HUD labels and indicators.", "hud",
                "hud scale size bigger smaller zoom global", 50, 150, 100,
                () -> PvpConfig.I.hudScale, v -> { PvpConfig.I.hudScale = v; PvpConfig.save(); }, v -> v + "%"));
        hud.add(new ActionRow("Edit HUD Position", "Open the drag editor for movable HUD elements.", "hud",
                "edit hud position move drag layout place size color colour per element", "OPEN",
                () -> Minecraft.getInstance().setScreen(new HudLayoutScreen(this))));
        hud.add(new ActionRow("Reset HUD Positions", "Put every HUD element back in its original position, size and colour.", "reset",
                "reset hud position default corner size color", "RESET", () -> {
                    float[] x = new float[HudOverlay.COUNT], y = new float[HudOverlay.COUNT];
                    for (int i = 0; i < HudOverlay.COUNT; i++) {
                        float[] d = HudOverlay.defaultPos(i);
                        x[i] = d[0];
                        y[i] = d[1];
                        PvpConfig.I.hudElementScale[i] = 100;
                        PvpConfig.I.hudElementColor[i] = 0;
                    }
                    PvpConfig.I.hudX = x;
                    PvpConfig.I.hudY = y;
                    PvpConfig.save();
                    showToast("HUD positions, sizes and colours reset");
                }));

        for (int i = 0; i < HUD_CATEGORY_COUNT; i++) hudCategories.add(new ArrayList<>());
        for (Row row : hud) hudCategories.get(hudCategoryFor(row)).add(row);

        // ------------------------------------------------------------ Modules tab
        List<Row> mod = tabRows.get(MODULES);
        mod.add(new ToggleRow("Smooth Zoom", "Hold the zoom key for a smooth, adjustable zoom.", "performance",
                "zoom smooth camera zoom in key c", true,
                () -> PvpConfig.I.zoomEnabled, v -> { PvpConfig.I.zoomEnabled = v; PvpConfig.save(); }));
        mod.add(new SliderRow("Zoom Amount", "How far the camera zooms in (1x - 50x).", "performance",
                "zoom amount strength level x", 1, 50, 4,
                () -> PvpConfig.I.zoomAmount, v -> { PvpConfig.I.zoomAmount = v; PvpConfig.save(); },
                v -> v + "x"));
        mod.add(new SliderRow("Zoom Speed", "How quickly the zoom starts and stops.", "performance",
                "zoom speed smooth fast slow", 1, 10, 5,
                () -> PvpConfig.I.zoomSpeed, v -> { PvpConfig.I.zoomSpeed = v; PvpConfig.save(); },
                v -> v + " / 10"));
        mod.add(new ToggleRow("Zoom Mouse Sensitivity", "While zoomed the mouse moves proportionally slower, exactly like Zoomify.", "performance",
                "zoom mouse sensitivity speed slow scale", true,
                () -> PvpConfig.I.zoomSensitivity, v -> { PvpConfig.I.zoomSensitivity = v; PvpConfig.save(); }));
        mod.add(new ToggleRow("Zoom Cinematic Camera", "Use the cinematic (smooth) camera while zoomed.", "performance",
                "zoom cinematic smooth camera", false,
                () -> PvpConfig.I.zoomCinematic, v -> { PvpConfig.I.zoomCinematic = v; PvpConfig.save(); }));
        mod.add(new ToggleRow("Zoom Toggle Mode", "Press the zoom key once to toggle zoom, instead of holding it.", "performance",
                "zoom toggle press hold switch", false,
                () -> PvpConfig.I.zoomToggle, v -> { PvpConfig.I.zoomToggle = v; PvpConfig.save(); }));
        mod.add(new ToggleRow("Fullbright", "See in the dark without night vision potions.", "textures",
                "fullbright gamma bright night dark see", false,
                () -> PvpConfig.I.fullbrightEnabled,
                v -> { PvpConfig.I.fullbrightEnabled = v; PvpConfig.save(); }));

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
        st.add(new SliderRow("Language", "Auto follows the game language. Pick Turkish, English or Russian.", "settings",
                "language tr turkish english russian translation", 0, 3, 0,
                () -> PvpConfig.I.language, v -> { PvpConfig.I.language = v; PvpConfig.save();
                    showToast(Lang.s("Reopen the menu to apply the language")); },
                v -> v == 0 ? Lang.s("Auto") : v == 1 ? "Türkçe" : v == 2 ? Lang.s("English") : Lang.s("Russian")));
        st.add(new ActionRow("Restore Config Backup", "Put back the last saved crystalpvp.json backup.", "reset",
                "restore config backup bak revert undo", "RESTORE", () -> {
                    if (PvpConfig.restoreBackup()) showToast(Lang.s("Backup restored"));
                    else showToast(Lang.s("No backup found yet"));
                }));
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
        searchable.addAll(tabRows.get(SPEEDS));
        searchable.addAll(tabRows.get(SOUNDS));
        searchable.addAll(tabRows.get(HUD));
        searchable.addAll(tabRows.get(MODULES));
        searchable.addAll(totemView.allRows());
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
        totemView.stopTyping();
        presets.stopTyping();
        keybinds.stopTyping();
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
        tabY0 = py + (ph < 262 ? 34 : 62);
        tabStep = 26;
        tabScroll = tabTargetScroll = 0f;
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

    private boolean rowsTab() {
        return !query.isEmpty() || tab == SPEEDS || tab == SOUNDS || tab == HUD || tab == MODULES || tab == SETTINGS;
    }

    private static int hudCategoryFor(Row row) {
        return switch (row.name) {
            case "HUD Master Switch", "HUD Background", "CPS Counter", "Ping Display",
                    "HUD Scale", "Edit HUD Position", "Reset HUD Positions" -> HUD_GENERAL;
            case "Helmet", "Chestplate", "Leggings", "Boots", "Hand Durability",
                    "Armor Style", "Durability Display", "Durability Bar" -> HUD_ARMOR;
            case "Totem Warning", "Totem Warning Size", "Totem Warning Color", "Last Totem Warning",
                    "Warn When Offhand Empty", "Warning Style", "Warning Text Mode", "Custom Warning Text" -> HUD_TOTEM;
            default -> HUD_CROSSHAIR;
        };
    }

    private List<Row> visibleRows() {
        if (!query.isEmpty()) {
            List<Row> out = new ArrayList<>();
            for (Row r : searchable) if (r.matches(query)) out.add(r);
            return out;
        }
        if (tab == HUD) return hudCategories.get(hudCategory);
        return rowsTab() ? tabRows.get(tab) : new ArrayList<>();
    }

    private static int totalHeight(List<Row> rows) { int t = 0; for (Row r : rows) t += r.h; return t; }
    private int rowsTop() { return listY + (query.isEmpty() && tab == HUD ? 26 : 0); }
    private int rowsViewportHeight() { return listH - (rowsTop() - listY); }
    private float maxScroll(List<Row> rows) { return Math.max(0, totalHeight(rows) + 4 - rowsViewportHeight()); }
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
    private int[] hudCategoryRect(int index) {
        int gap = 4;
        int w = (listW - gap * (HUD_CATEGORY_COUNT - 1)) / HUD_CATEGORY_COUNT;
        return new int[]{listX + index * (w + gap), listY + 2, w, 20};
    }
    private int[] resetAllRect() {
        return new int[]{contentX + (contentW - 122) / 2, py + ph - footerH + 4, 64, 18};
    }
    private int[] doneRect() {
        int[] reset = resetAllRect();
        return new int[]{reset[0] + 74, py + ph - footerH + 4, 48, 18};
    }
    private int[] tabRect(int i) {
        int h = Math.max(11, Math.min(22, tabStep - 1));
        return new int[]{px + 6, Math.round(tabY0 + i * tabStep - tabScroll), sideW - 12, h};
    }
    private float maxTabScroll() {
        int visibleBottom = py + ph - 20;
        int firstTop = tabY0;
        int contentBottom = tabY0 + TABS * tabStep;
        return Math.max(0f, contentBottom - visibleBottom);
    }
    private int[] modelRect() { return new int[]{contentX + contentW + 2, py + 8, rightW - 10, ph - 16}; }
    private int[] inspectIconRect() {
        int[] m = modelRect();
        int size = 18;
        return new int[]{m[0] + m[2] - size - 4, m[1] + 4, size, size};
    }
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
            int[] ir = inspectIconRect();
            boolean hovered = interactive && Gfx.in(mx, my, ir[0], ir[1], ir[2], ir[3]);
            inspectHover = Gfx.approach(inspectHover, hovered ? 1f : 0f, dt, 14f);
            Gfx.glow(g, ir[0], ir[1], ir[2], ir[3], 4, Gfx.ACCENT, 0.35f + inspectHover * 0.65f);
            Gfx.rrectBordered(g, ir[0], ir[1], ir[2], ir[3], 5,
                    Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, inspectHover),
                    Gfx.mix(Gfx.BORDER, Gfx.ACCENT, inspectHover));
            Gfx.icon(g, "inspector", ir[0] + 3, ir[1] + 3, 12, 1f);
        }
        if (splash > 0.02f) {
            g.nextStratum(); // above the deferred 3D model
            renderSplash(g, t, splash, pulse);
        }

        g.pose().popMatrix();
    }

    private void renderSidebar(GuiGraphics g, int mx, int my, float dt, float pulse, boolean interactive) {
        tabTargetScroll = Gfx.clamp(tabTargetScroll, 0f, maxTabScroll());
        tabScroll = PvpConfig.I.performanceMode
                ? tabTargetScroll
                : Gfx.approach(tabScroll, tabTargetScroll, dt, 18f);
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

        boolean compact = ph < 262;
        int ls = compact ? 26 : 32, lx = px + (sideW - ls) / 2, ly = py + (compact ? 3 : 4);
        Gfx.glow(g, lx + 6, ly + 6, ls - 12, ls - 12, 8, Gfx.ACCENT, 0.5f + 0.5f * pulse);
        Gfx.logo(g, lx, ly, ls, 1f);
        if (!compact) {
            Gfx.textCentered(g, this.font, "CRYSTAL", px + sideW / 2, py + 39, Gfx.TEXT);
            Gfx.textCentered(g, this.font, "OPTIMIZER", px + sideW / 2, py + 49, Gfx.ACCENT);
        }

        g.enableScissor(px + 1, tabY0 - 2, px + sideW - 1, py + ph - 20);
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
            String tl = Lang.s(TAB_LABEL[i]);
            int avail = r[2] - 28;
            float tscale = this.font.width(tl) > avail ? Math.max(0.68f, avail / (float) this.font.width(tl)) : 1f;
            Gfx.textScaled(g, this.font, tl, r[0] + 23, r[1] + (r[3] - 8) / 2, tscale, Gfx.TEXT);
        }
        g.disableScissor();

        Gfx.textScaled(g, this.font, Lang.s("Made by"), px + 12, py + ph - 24, 0.75f, Gfx.DIM);
        Gfx.text(g, this.font, "SONRUHIN", px + 12, py + ph - 15, Gfx.ACCENT);
    }

    private String subtitle() {
        if (!query.isEmpty()) { int n = visibleRows().size(); return Lang.s("Search results") + " (" + n + ")"; }
        switch (tab) {
            case SOUNDS: return Lang.s("Per-sound mute, volume and custom files (drop .ogg/.wav here)");
            case HUD: return Lang.s("CPS, ping and every armor piece on screen, each one placed where you want it");
            case MODULES: return Lang.s("Smooth zoom, fullbright and totem alarm");
            case TOTEM: return Lang.s("Totem pop animation, held size, particles, warnings, skin & stats");
            case KEYBINDS: return Lang.s("Save, load, rename, export and import your whole keybind setup");
            case INSPECTOR: return Lang.s("Enchantments and stats of your armor");
            case PRESETS: return Lang.s("cPvP profiles, inventory layout, import / export, drop extras");
            case TEXTURES: return Lang.s("Switch cPvP resource packs: obsidian, anchor, crystal, HUD and items");
            case UPDATES: return Lang.s("Check your GitHub repo and install new versions without leaving the game");
            case SETTINGS: return Lang.s("Theme, custom color, Liquid Glass UI, smoothing, performance and updates");
            default: return Lang.s(PvpConfig.I.masterSpeeds
                    ? "Master switch ON - click or drag a slider to change a speed"
                    : "Master switch OFF - every speed is vanilla until you turn it back on");
        }
    }

    private void renderHeader(GuiGraphics g, int mx, int my, float dt, boolean interactive) {
        String title = query.isEmpty() ? Lang.s(TAB_LABEL[tab]) : Lang.s("Search results");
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
        if (shown.isEmpty() && !searchFocused) Gfx.text(g, this.font, Lang.s("Search..."), s[0] + 20, s[1] + 5, Gfx.DIM);
        else Gfx.text(g, this.font, shown, s[0] + 20, s[1] + 5, Gfx.TEXT);
        if (searchFocused && (System.nanoTime() / 500_000_000L) % 2 == 0) {
            int cx = s[0] + 20 + this.font.width(shown);
            g.fill(cx, s[1] + 4, cx + 1, s[1] + 14, Gfx.TEXT);
        }
        g.fill(contentX + 8, py + headerH - 2, contentX + contentW - 8, py + headerH - 1, Gfx.panelColor(Gfx.BORDER));
    }

    private void renderList(GuiGraphics g, int mx, int my, float dt, boolean interactive, float pulse) {
        // HUD category header is fixed (outside the scissored row list) so it never "bugs" when
        // scrolling, matching Totem's fixed sub-tab behaviour.
        if (query.isEmpty() && tab == HUD) {
            String[] categories = {"General", "Armor", "Crosshair", "Totem"};
            for (int i = 0; i < HUD_CATEGORY_COUNT; i++) {
                int[] r = hudCategoryRect(i);
                boolean hov = interactive && Gfx.in(mx, my, r[0], r[1], r[2], r[3]);
                int fill = i == hudCategory ? Gfx.ACCENT2 : Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, hov ? 1f : 0f);
                Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 4, fill,
                        i == hudCategory ? Gfx.ACCENT : Gfx.BORDER);
                Gfx.textScaled(g, this.font, Lang.s(categories[i]), r[0] + 3, r[1] + 6,
                        Math.min(0.72f, (r[2] - 6) / (float) Math.max(1, this.font.width(Lang.s(categories[i])))),
                        i == hudCategory ? Gfx.TEXT : Gfx.DIM);
            }
        }
        g.enableScissor(listX - 4, rowsTop() - 2, listX + listW + 4, listY + listH);
        boolean listHover = interactive && inList(mx, my) && my >= rowsTop();

        if (query.isEmpty() && tab == INSPECTOR) {
            if (rightW > 0) inspector.render(g, this.font, listX, listY + 2, listW - 4, listH - 4, mx, my, dt, listHover);
            else model.render(g, this.font, listX, listY + 2, listW - 4, listH - 4, mx, my, dt, listHover, pulse);
        } else if (query.isEmpty() && tab == TOTEM) {
            totemView.render(g, this.font, listX, listY + 2, listW - 8, listH - 4, mx, my, dt, listHover);
        } else if (query.isEmpty() && tab == KEYBINDS) {
            keybinds.render(g, this.font, listX, listY + 2, listW - 8, listH - 4, mx, my, dt, listHover);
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
                Gfx.textCentered(g, this.font, Lang.s("No settings match") + " \"" + query + "\"", listX + listW / 2, rowsTop() + 30, Gfx.DIM);
            } else {
                int y = rowsTop() + 4 - Math.round(scroll);
                for (Row r : rows) {
                    if (y + r.h >= rowsTop() && y <= listY + listH) r.render(g, this.font, listX, y, listW - 6, mx, my, listHover, dt);
                    y += r.h;
                }
                if (ms > 0) {
                    int total = totalHeight(rows) + 4;
                    int viewport = rowsViewportHeight();
                    int th = Math.max(16, Math.round(viewport * viewport / (float) total));
                    int ty = rowsTop() + Math.round((viewport - th) * (scroll / ms));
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
        button(g, rr, confirming ? Lang.s("Sure?") : Lang.s("Reset All"), resetHover, confirming ? Gfx.BAD : Gfx.ACCENT);
        button(g, dr, Lang.s("Done"), doneHover, Gfx.ACCENT);

        int dx = contentX + 10;
        boolean showToast = System.nanoTime() < toastUntilNs;
        String msg = showToast ? toast : Lang.s("Saved automatically");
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

    private void stopTyping() { searchFocused = false; totemView.stopTyping(); presets.stopTyping(); keybinds.stopTyping(); stopEditing(true); }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y();
        if (splashActive()) { skipSplash(); return true; }
        if (editingRow != null && !editingRow.isOver(mx, my)) stopEditing(true);
        totemView.stopEditIfOutside(mx, my);

        int[] s = searchRect();
        boolean onSearch = e.button() == 0 && Gfx.in(mx, my, s[0], s[1], s[2], s[3]);
        if (!onSearch) searchFocused = false;
        if (onSearch) { totemView.stopTyping(); presets.stopTyping(); stopEditing(true); searchFocused = true; return true; }

        // preset view takes both mouse buttons (right click clears a layout slot)
        if (query.isEmpty() && tab == TOTEM && inList(mx, my)) {
            if (totemView.click(mx, my, e.button())) return true;
        }
        if (query.isEmpty() && tab == PRESETS && inList(mx, my)) {
            if (presets.click(mx, my, e.button())) return true;
        }
        if (query.isEmpty() && tab == KEYBINDS && inList(mx, my)) {
            if (keybinds.click(mx, my, e.button())) return true;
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
            int[] ir = inspectIconRect();
            if (Gfx.in(mx, my, ir[0], ir[1], ir[2], ir[3])) {
                int[] m = modelRect();
                Minecraft.getInstance().setScreen(new InspectScreen(this, m[0], m[1], m[2], m[3]));
                return true;
            }
        }

        if (rightW > 0) {
            int[] m = modelRect();
            if (Gfx.in(mx, my, m[0], m[1], m[2], m[3]) && model.mouseClicked(mx, my)) { presets.stopTyping(); return true; }
        } else if (query.isEmpty() && tab == INSPECTOR && inList(mx, my)) {
            if (model.mouseClicked(mx, my)) return true;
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
        if (query.isEmpty() && tab == HUD) {
            for (int i = 0; i < HUD_CATEGORY_COUNT; i++) {
                int[] r = hudCategoryRect(i);
                if (Gfx.in(mx, my, r[0], r[1], r[2], r[3])) {
                    hudCategory = i;
                    scroll = targetScroll = 0f;
                    return true;
                }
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
            int y = rowsTop() + 4 - Math.round(scroll);
            for (Row r : visibleRows()) {
                // Never let a scrolled-away row (or one hidden under the fixed HUD tabs) be clicked.
                boolean visuallyShown = y + r.h >= rowsTop() && y <= listY + listH;
                if (visuallyShown && r.isOver(mx, my) && r.click(mx, my)) { pressed = r; return true; }
                y += r.h;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (model.mouseDragged(dx)) return true;
        if (query.isEmpty() && tab == TOTEM && totemView.drag(e.x(), e.y())) return true;
        if (pressed != null) return pressed.drag(e.x(), e.y());
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        boolean used = model.mouseReleased();
        if (totemView.release()) used = true;
        if (pressed != null) { pressed.release(); pressed = null; return true; }
        return used;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (splashActive()) return false;
        // HUD category header stays fixed; don't let wheel change values while over it.
        if (query.isEmpty() && tab == HUD && Gfx.in(mx, my, listX, listY, listW, 26)) {
            targetScroll = Gfx.clamp(targetScroll - (float) sy * 16f, 0f, maxScroll(visibleRows()));
            return true;
        }
        int tabTop = tabY0 - 2;
        int tabBottom = py + ph - 20;
        if (Gfx.in(mx, my, px + 1, tabTop, sideW - 2, tabBottom - tabTop)) {
            tabTargetScroll = Gfx.clamp(tabTargetScroll - (float) sy * tabStep, 0f, maxTabScroll());
            return true;
        }
        if (!inList(mx, my)) return false;
        if (query.isEmpty() && tab == TOTEM) return totemView.scroll(mx, my, sy, 1);
        if (query.isEmpty() && tab == PRESETS) return presets.scroll(sy, (int) mx);
        if (query.isEmpty() && tab == KEYBINDS) return keybinds.scroll(sy, (int) mx);
        if (query.isEmpty() && tab == TEXTURES) return packs.scroll(sy);
        if (query.isEmpty() && tab == UPDATES) return updates.scroll(sy);
        if (!rowsTab()) return false;

        int step = 1;
        var win = this.minecraft.getWindow();
        if (InputConstants.isKeyDown(win, InputConstants.KEY_LCONTROL)) step = 10;
        else if (InputConstants.isKeyDown(win, InputConstants.KEY_LSHIFT)) step = 5;
        List<Row> rows = visibleRows();
        int y = rowsTop() + 4 - Math.round(scroll);
        for (Row r : rows) {
            boolean visuallyShown = y + r.h >= rowsTop() && y <= listY + listH;
            if (visuallyShown && r.isOver(mx, my) && r.scroll(mx, my, sy, step)) return true;
            y += r.h;
        }
        targetScroll = Gfx.clamp(targetScroll - (float) sy * 16f, 0f, maxScroll(rows));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (splashActive()) {
            if (e.isEscape()) onClose(); else skipSplash();
            return true;
        }
        if (keybinds.capturing() || keybinds.typing()) return keybinds.keyPressed(e);
        if (totemView.typing()) return totemView.keyPressed(e);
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
        if (keybinds.typing()) return keybinds.charTyped(e);
        if (totemView.typing()) return totemView.charTyped(e);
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
        if (query.isEmpty() && tab == TOTEM) {
            for (Path p : files) {
                if (p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".png") && totemView.onPngDrop(p)) {
                    return;
                }
            }
        }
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
        totemView.stopTyping();
        presets.stopTyping();
        keybinds.stopTyping();
        stopEditing(true);
        PvpConfig.save();
        this.minecraft.setScreen(parent);
    }
}