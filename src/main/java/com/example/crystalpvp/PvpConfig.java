package com.example.crystalpvp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Config is written to disk on every change and restored on startup. */
public class PvpConfig {
    /** The GitHub repo the in-game updater checks when the user has not set one. */
    public static final String DEFAULT_UPDATE_REPO = "sonruhin/crystal-optimizer";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("crystalpvp.json");
    private static final Path BACKUP = FabricLoader.getInstance().getConfigDir().resolve("crystalpvp.json.bak");
    public static PvpConfig I = new PvpConfig();

    public boolean explosionOptimizer = true;
    public int explosionParticleCap = 3;   // per tick
    public int explosionSoundCap = 2;      // per tick
    public boolean performanceMode = false; // no glow / heavy animations in the menu
    public int menuOpacity = 92;            // 10..100, lower = more transparent background
    public boolean sharpCorners = true;     // square menu corners
    public int modelScale = 60;             // 3D player model size in percent
    public boolean dropExtras = false;      // throw away items that are not in the active preset
    public int smoothLevel = 0;             // 0 = Normal, 1 = Smooth, 2 = Ultra Smooth
    public boolean smoothAnimations = false; // old on/off flag, migrated to smoothLevel on load
    public boolean masterSpeeds = true;     // master ON/OFF switch for every speed setting
    public boolean hideModelInPerf = false;  // hide 3D model only when performance mode is on

    // --- language (0 = follow the game, 1 = tr, 2 = en, 3 = ru) ---
    public int language = 0;

    // --- HUD: CPS, ping and every armor piece (positions are 0..1 of the free screen space) ---
    public boolean hudEnabled = true;
    public boolean[] hudShow = {true, true, true, true, true, true, true, true, false};
    public float[] hudX = {0.008f, 0.008f, 0.008f, 0.008f, 0.008f, 0.008f, 0.5f, 0.5f, 0.008f};
    public float[] hudY = {0.010f, 0.060f, 0.105f, 0.275f, 0.445f, 0.615f, 0.5f, -1f, 0.780f};
    public int hudScale = 100;              // 50..150 %
    public int hudBackground = 0; // 0=Vanilla, 1=Box, 2=Transparent
    public int[] hudElementScale = {100, 100, 100, 100, 100, 100, 100, 100, 100};
    public int[] hudElementColor = {0, 0, 0, 0, 0, 0, 0, 0, 0}; // 0 = inherit the global/theme color
    public int[] hudElemScale;                // v1.4.4 config migration
    public int[] hudElemColor;                // v1.4.4 ARGB palette migration
    public int hudGlobalColor = 0;           // 0 = theme, otherwise a built-in color palette index
    public boolean hudElementScaleInitialized;
    public boolean hudBottomAnchorFixed; // 1.4.17: restore 1.0 bottom anchors that load() clamped to 0.98
    public boolean crosshairCenterSnapFixed; // 1.4.17: drop the old fixed 2/2 offset for the real window-centre snap
    public boolean crosshairHudCenterFixed; // 1.4.18: store the crosshair exactly at the screen centre on every aspect ratio
    public boolean armorHudBar = true;
    public boolean armorHudPercent = true;
    public int hudArmorStyle = 1;
    public int hudArmorDurability = 0;

    // Crosshair Addons-style indicators, rendered as a symmetric pixel grid around the crosshair.
    public boolean crosshairEnabled = true;
    public int crosshairGap = -2;
    public int crosshairScale = 100;
    public int crosshairOffsetX = 0;        // px extra nudge, on top of the real window-center snap
    public int crosshairOffsetY = 0;        // px extra nudge, on top of the real window-center snap
    public boolean crosshairInvert = true;   // Environment Blend: invert the icon pixels against the background
    public boolean crosshairThirdPerson = false;
    public boolean crosshairEntityEnabled = true;
    public boolean crosshairEntityShowAll = false;
    public String crosshairEntityTypes = "player";
    public boolean crosshairElytraEnabled = true;
    public boolean crosshairRocketEnabled = true;
    public boolean crosshairRocketHideWithoutElytra = true;
    public boolean crosshairHitmarkerEnabled = true;
    public boolean crosshairHitmarkerOnAttack = false;
    public boolean crosshairHitmarkerStopOnAnimationEnd = true;
    public int crosshairHitmarkerDuration = 15;
    public boolean crosshairShieldEnabled = false;
    public boolean crosshairShieldBreakEnabled = false;
    public boolean crosshairShieldBreakStopOnAnimationEnd = true;
    public int crosshairShieldBreakDuration = 15;
    public int[] crosshairColor = {8, 8, 8, 8, 8, 8}; // 8 = white, independent of the menu theme
    public int crosshairIconOpacity = 85;   // 30..100, how solid the indicator icons are drawn
    public boolean crosshairReferenceDefaultsApplied;
    public boolean crosshairEnvironmentBlendApplied; // one-time switch to the real Color Inversion Blending

    // --- modules ---
    public boolean zoomEnabled = true;
    public int zoomAmount = 4;              // 2..10x
    public int zoomSpeed = 5;               // 1..10
    public boolean zoomSensitivity = true;  // mouse speed scales with zoom, like Zoomify
    public boolean zoomCinematic = false;   // cinematic (smooth) camera while zoomed
    public boolean zoomToggle = false;      // press the key to toggle zoom instead of holding it
    public boolean fullbrightEnabled = false;
    public double savedGamma = -1.0;        // brightness before Fullbright was switched on
    public boolean totemAlarm = true;
    public boolean totemAlarmAll = true;    // also warn for other players nearby
    public boolean totemWarnMissing = true; // warning while the offhand has no totem
    public int totemAlarmMs = 1800;
    public int totemWarningScale = 100;
    public int totemWarningColor = 0;       // 0 = theme/global color

    // --- Integrated totem features ---
    public boolean totemPlusEnabled = true;
    public boolean totemInventoryOptimizer = true;
    public int totemPopScale = 45;          // 10..100 %
    public int totemPopPosition = 0;        // 0=Center, 1=Left, 2=Right, 3=Top, 4=Bottom, 5=Custom
    public int totemPopXOffset = 0;         // -500..500
    public int totemPopYOffset = 0;         // -300..300
    public int totemPopDuration = 2;        // 0=Very Fast, 1=Fast, 2=Vanilla, 3=Slow, 4=Custom
    public int totemPopDurationMs = 2000;   // 100..3000 ms
    public boolean totemRotate = true;
    public boolean totemFlyIn = true;
    public int heldTotemSize = 2;           // 0=Tiny, 1=Small, 2=Vanilla, 3=Large, 4=Custom
    public int customHeldTotemScale = 100;  // 10..200 %
    public boolean thirdPersonTotem = false;
    public boolean otherPlayersTotem = false;
    public boolean hideTotemParticles = false;
    public int totemParticleAmount = 100;   // 0..100 %
    public int totemParticleColor = 0;      // 0=Vanilla,1=Red,2=Gold,3=Aqua,4=Blue,5=Purple,6=Pink,7=White,8=Rainbow,9=Custom
    public int totemParticleHue = 275;      // 0..360
    public int totemParticleSat = 82;       // 0..100
    public int totemParticleBri = 100;      // 0..100
    public boolean lastTotemWarning = true;
    public int totemWarningStyle = 0;       // 0=Icon + text, 1=Icon, 2=Text
    public int totemWarningTextMode = 0;    // 0=Default, 1=Custom
    public String customWarningText = "";
    public boolean nameTagPops = true;
    public boolean highlightTotems = true;
    public boolean totemSkinCustom = false;
    public String totemCustomSkin = "";     // 256 hex-encoded ARGB pixels (16x16)

    // --- keybind profiles ---
    public List<KbProfile> keybindProfiles = new ArrayList<>();
    public int activeKbProfile = 0;
    public boolean kbInitialized = false;

    /** A saved keybind setup: every entry maps a KeyMapping name ("key.jump") to saveString(). */
    public static class KbProfile {
        public String name = "Profile";
        public Map<String, String> keys = new LinkedHashMap<>();
        public KbProfile copy() {
            KbProfile c = new KbProfile();
            c.name = name;
            if (keys != null) c.keys.putAll(keys);
            return c;
        }
    }

    // --- theme ---
    public int themeColor = 1;              // index into Gfx.THEME_COLORS (default Purple)
    public int themeShade = 100;            // 40..160, color brightness/shade
    public boolean customColor = false;     // use the custom hue/saturation below instead of the palette
    public int customHue = 275;             // 0..359
    public int customSat = 85;              // 0..100
    public int uiStyle = 0;                 // 0=Default, 1=Liquid Glass (iPhone), 2=Matte, 3=Metallic

    // --- updates (private GitHub repo) ---
    public String updateRepo = DEFAULT_UPDATE_REPO;   // "owner/repo" (created for this mod)
    public String updateToken = "";         // optional GitHub token, needed for a private repo
    public String latestVersion = "";       // last version the checker saw
    public long lastUpdateCheck = 0L;       // epoch millis

    public Map<String, Integer> speeds = new LinkedHashMap<>();

    // --- sounds ---
    public Map<String, SoundSetting> sounds = new LinkedHashMap<>();

    public static class SoundSetting {
        public boolean enabled = true;
        public int volume = 100;      // 0..200 %
        public String file = "";      // name inside config/crystalpvp/sounds, empty = vanilla sound
        public SoundSetting copy() { SoundSetting c = new SoundSetting(); c.enabled = enabled; c.volume = volume; c.file = file; return c; }
    }

    public static SoundSetting sound(SoundCat c) {
        return I.sounds.computeIfAbsent(c.name(), k -> new SoundSetting());
    }

    // --- 3D inspector / inventory ---
    public boolean show3dModel = true;
    public boolean autoSort = false;
    public int invOpsPerTick = 3;
    public List<Preset> presets = new ArrayList<>();
    public int activePreset = 0;

    /** A cPvP profile: speeds + sounds + explosion settings + inventory layout. Exportable as JSON. */
    public static class Preset {
        public String name = "Preset";
        public Map<String, Integer> speeds = new LinkedHashMap<>();
        public Map<String, SoundSetting> sounds = new LinkedHashMap<>();
        public boolean explosionOptimizer = true;
        public int explosionParticleCap = 3, explosionSoundCap = 2;
        public boolean dropExtras = false;
        /** 0..35 = player inventory slots (0..8 hotbar), 36 = offhand. Values are ItemPalette keys, null = free. */
        public String[] layout = new String[37];
    }

    public static Preset capture(String name, String[] layout) {
        Preset p = new Preset();
        p.name = name;
        for (Speed s : Speed.values()) p.speeds.put(s.name(), speed(s));
        for (SoundCat c : SoundCat.values()) p.sounds.put(c.name(), sound(c).copy());
        p.explosionOptimizer = I.explosionOptimizer;
        p.explosionParticleCap = I.explosionParticleCap;
        p.explosionSoundCap = I.explosionSoundCap;
        p.dropExtras = I.dropExtras;
        if (layout != null) p.layout = layout.clone();
        return p;
    }

    /** Copies speeds/sounds/explosion settings of a preset into the live config. */
    public static void applyPreset(Preset p) {
        for (Speed s : Speed.values()) {
            Integer v = p.speeds.get(s.name());
            I.speeds.put(s.name(), v == null ? s.def : Math.max(0, Math.min(100, v)));
        }
        for (SoundCat c : SoundCat.values()) {
            SoundSetting ss = p.sounds.get(c.name());
            I.sounds.put(c.name(), ss == null ? new SoundSetting() : ss.copy());
        }
        I.explosionOptimizer = p.explosionOptimizer;
        I.explosionParticleCap = p.explosionParticleCap;
        I.explosionSoundCap = p.explosionSoundCap;
        save();
    }

    // ---- keybind profiles ----
    /** Creates a first profile from the current keys once the game is fully started. */
    public static void ensureKbProfiles() {
        if (I.keybindProfiles == null) I.keybindProfiles = new ArrayList<>();
        if (!I.kbInitialized) {
            I.kbInitialized = true;
            if (I.keybindProfiles.isEmpty()) I.keybindProfiles.add(captureKb("Default"));
            save();
        }
        if (I.keybindProfiles.isEmpty()) I.keybindProfiles.add(captureKb("Default"));
        I.activeKbProfile = Math.max(0, Math.min(I.keybindProfiles.size() - 1, I.activeKbProfile));
    }

    /** Snapshot of every key mapping (vanilla + every mod) as it is right now. */
    public static KbProfile captureKb(String name) {
        KbProfile p = new KbProfile();
        p.name = name == null || name.isBlank() ? "Profile" : name;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.options != null && mc.options.keyMappings != null) {
                for (KeyMapping km : mc.options.keyMappings) {
                    p.keys.put(km.getName(), km.saveString());
                }
            }
        } catch (Exception ignored) {}
        return p;
    }

    /** Applies the stored keys of a profile. @return how many bindings were changed */
    public static int applyKb(KbProfile p) {
        if (p == null || p.keys == null) return 0;
        int n = 0;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.options == null || mc.options.keyMappings == null) return 0;
            for (KeyMapping km : mc.options.keyMappings) {
                String s = p.keys.get(km.getName());
                if (s == null) continue;
                try {
                    km.setKey(InputConstants.getKey(s));
                    n++;
                } catch (Exception ignored) {}
            }
            KeyMapping.resetMapping();
            mc.options.save();
        } catch (Exception ignored) {}
        return n;
    }

    public static String kbToJson(KbProfile p) { return GSON.toJson(p); }

    /** @return null when the text is not a valid keybind profile */
    public static KbProfile kbFromJson(String json) {
        try {
            KbProfile p = GSON.fromJson(json == null ? "" : json.trim(), KbProfile.class);
            if (p == null) return null;
            if (p.name == null || p.name.isBlank()) p.name = "Imported";
            if (p.name.length() > 24) p.name = p.name.substring(0, 24);
            if (p.keys == null) p.keys = new LinkedHashMap<>();
            p.keys.entrySet().removeIf(e -> e.getKey() == null || e.getValue() == null);
            return p;
        } catch (Exception e) {
            return null;
        }
    }

    /** Copies crystalpvp.json.bak back over the config. @return true when a backup was there */
    public static boolean restoreBackup() {
        try {
            if (!Files.exists(BACKUP)) return false;
            Files.copy(BACKUP, FILE, StandardCopyOption.REPLACE_EXISTING);
            load();
            GfxRefresh.theme();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Tiny indirection so this class does not need to import the UI package directly. */
    private static final class GfxRefresh {
        static void theme() {
            try { com.example.crystalpvp.ui.Gfx.refreshTheme(); } catch (Exception ignored) {}
        }
    }

    // ---- preset import / export (JSON) ----
    public static String presetToJson(Preset p) { return GSON.toJson(p); }

    /** Parses and sanitises a preset from JSON. @return null if the text is not a valid preset */
    public static Preset presetFromJson(String json) {
        try {
            Preset p = GSON.fromJson(json == null ? "" : json.trim(), Preset.class);
            if (p == null) return null;
            if (p.name == null || p.name.isBlank()) p.name = "Imported";
            if (p.name.length() > 24) p.name = p.name.substring(0, 24);
            if (p.speeds == null) p.speeds = new LinkedHashMap<>();
            p.speeds.replaceAll((k, v) -> v == null ? 100 : Math.max(0, Math.min(100, v)));
            if (p.sounds == null) p.sounds = new LinkedHashMap<>();
            for (SoundSetting ss : p.sounds.values()) {
                if (ss == null) continue;
                ss.volume = Math.max(0, Math.min(200, ss.volume));
                if (ss.file == null || ss.file.contains("/") || ss.file.contains("\\") || ss.file.contains("..")) ss.file = "";
            }
            p.sounds.values().removeIf(java.util.Objects::isNull);
            p.explosionParticleCap = Math.max(0, Math.min(10, p.explosionParticleCap));
            p.explosionSoundCap = Math.max(0, Math.min(10, p.explosionSoundCap));
            String[] lay = new String[37];
            if (p.layout != null)
                for (int i = 0; i < Math.min(37, p.layout.length); i++)
                    lay[i] = ItemPalette.get(p.layout[i]) != null ? p.layout[i] : null;
            p.layout = lay;
            return p;
        } catch (Exception e) {
            return null;
        }
    }

    public static Preset active() {
        ensurePreset();
        if (I.activePreset < 0 || I.activePreset >= I.presets.size()) I.activePreset = 0;
        return I.presets.get(I.activePreset);
    }

    public static void ensurePreset() {
        if (I.presets == null) I.presets = new ArrayList<>();
        if (I.presets.isEmpty()) I.presets.add(capture("Default", null));
    }

    /** The value shown in the menu (not affected by the master switch). */
    public static int speed(Speed s) {
        Integer v = I.speeds.get(s.name());
        return v == null ? s.def : Math.max(0, Math.min(100, v));
    }

    /** The value actually applied in game: 0 (vanilla) while the master speed switch is OFF. */
    public static int effectiveSpeed(Speed s) {
        return I.masterSpeeds ? speed(s) : 0;
    }

    public static void setSpeed(Speed s, int v) {
        I.speeds.put(s.name(), Math.max(0, Math.min(100, v)));
        save();
    }

    public static void resetAll() {
        PvpConfig d = new PvpConfig();
        d.presets = I.presets;           // keep the user's presets
        d.activePreset = I.activePreset;
        d.keybindProfiles = I.keybindProfiles;   // keep the keybind profiles
        d.activeKbProfile = I.activeKbProfile;
        d.kbInitialized = I.kbInitialized;
        d.language = I.language;                 // a reset should not change the UI language
        if (I.fullbrightEnabled && I.savedGamma >= 0) d.savedGamma = I.savedGamma; // puts the old brightness back
        I = d;
        save();
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                String raw = Files.readString(FILE);
                // old configs store hudBackground as a boolean; rewrite it to the new
                // int (true→1 Box, false→2 Clean) before GSON would fail on the type
                try {
                    com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString(raw).getAsJsonObject();
                    if (obj.has("hudBackground") && obj.get("hudBackground").isJsonPrimitive()
                            && obj.get("hudBackground").getAsJsonPrimitive().isBoolean()) {
                        obj.addProperty("hudBackground", obj.get("hudBackground").getAsBoolean() ? 1 : 2);
                        raw = obj.toString();
                    }
                } catch (Exception ignored) {}
                PvpConfig c = GSON.fromJson(raw, PvpConfig.class);
                if (c != null) I = c;
            }
        } catch (Exception e) {
            CrystalPvpClient.LOGGER.warn("Could not read config, using defaults", e);
        }
        if (I.speeds == null) I.speeds = new LinkedHashMap<>();
        if (I.sounds == null) I.sounds = new LinkedHashMap<>();
        if (I.smoothAnimations && I.smoothLevel == 0) I.smoothLevel = 1; // old config migration
        I.smoothLevel = Math.max(0, Math.min(2, I.smoothLevel));
        I.themeColor = Math.max(0, Math.min(29, I.themeColor));
        I.themeShade = Math.max(40, Math.min(160, I.themeShade));
        I.customHue = Math.max(0, Math.min(359, I.customHue));
        I.customSat = Math.max(0, Math.min(100, I.customSat));
        if (I.updateRepo == null || I.updateRepo.isBlank()) I.updateRepo = DEFAULT_UPDATE_REPO;
        if (I.updateToken == null) I.updateToken = "";
        if (I.latestVersion == null) I.latestVersion = "";
        I.uiStyle = Math.max(0, Math.min(3, I.uiStyle));
        I.menuOpacity = Math.max(10, Math.min(100, I.menuOpacity));
        // --- 1.4.0: language, HUD, modules, keybind profiles ---
        I.language = Math.max(0, Math.min(3, I.language));
        fixHudArrays();
        if (!I.hudBottomAnchorFixed) {
            // Older builds rewrote a bottom-placed 1.0 to 0.98 on every load, which lifted the
            // armor HUD off the bottom edge. Put those elements back exactly where they were.
            for (int i = 0; i < I.hudY.length; i++) {
                if (i != 7 && Math.abs(I.hudY[i] - 0.98f) < 0.001f) I.hudY[i] = 1f;
            }
            I.hudBottomAnchorFixed = true;
        }
        I.hudScale = Math.max(50, Math.min(150, I.hudScale));
        I.hudElementScale = fixIntArray(I.hudElementScale, 9, I.hudScale);
        if (!I.hudElementScaleInitialized) {
            if (I.hudElemScale != null) {
                System.arraycopy(I.hudElemScale, 0, I.hudElementScale, 0,
                        Math.min(I.hudElemScale.length, I.hudElementScale.length));
            } else {
                java.util.Arrays.fill(I.hudElementScale, I.hudScale);
            }
            I.hudElementScaleInitialized = true;
        }
        I.hudElementColor = fixIntArray(I.hudElementColor, 9, 0);
        if (I.hudElemColor != null) {
            for (int i = 0; i < Math.min(I.hudElemColor.length, I.hudElementColor.length); i++) {
                I.hudElementColor[i] = legacyHudColor(I.hudElemColor[i]);
            }
        }
        I.hudElemScale = null;
        I.hudElemColor = null;
        I.hudGlobalColor = Math.max(0, Math.min(16, I.hudGlobalColor));
        for (int i = 0; i < I.hudElementScale.length; i++) {
            I.hudElementScale[i] = Math.max(50, Math.min(200, I.hudElementScale[i]));
            I.hudElementColor[i] = Math.max(0, Math.min(16, I.hudElementColor[i]));
        }
        I.hudArmorStyle = Math.max(0, Math.min(1, I.hudArmorStyle));
        I.hudArmorDurability = Math.max(0, Math.min(3, I.hudArmorDurability));
        // Migrate old hudBackground boolean to new int: true→1(Box), false→2(Transparent)
        // (the JSON value is rewritten before GSON parses it, see load())
        I.hudBackground = Math.max(0, Math.min(2, I.hudBackground));
        if (!I.crosshairReferenceDefaultsApplied) {
            I.crosshairGap = -2;
            I.crosshairScale = 100;
            I.crosshairOffsetX = 2;
            I.crosshairOffsetY = 2;
            I.crosshairInvert = true;
            I.crosshairThirdPerson = false;
            I.crosshairEntityEnabled = true;
            I.crosshairEntityShowAll = false;
            I.crosshairEntityTypes = "player";
            I.crosshairElytraEnabled = true;
            I.crosshairRocketEnabled = true;
            I.crosshairRocketHideWithoutElytra = true;
            I.crosshairHitmarkerEnabled = true;
            I.crosshairHitmarkerOnAttack = false;
            I.crosshairHitmarkerStopOnAnimationEnd = true;
            I.crosshairHitmarkerDuration = 15;
            I.crosshairShieldEnabled = false;
            I.crosshairShieldBreakEnabled = false;
            I.crosshairShieldBreakStopOnAnimationEnd = true;
            I.crosshairShieldBreakDuration = 15;
            I.crosshairColor = new int[]{8, 8, 8, 8, 8, 8};
            I.crosshairReferenceDefaultsApplied = true;
        }
        if (!I.crosshairEnvironmentBlendApplied) {
            // 1.4.16: Environment Blend is now a real inversion, so switch old configs to it once.
            I.crosshairInvert = true;
            I.crosshairEnvironmentBlendApplied = true;
        }
        if (!I.crosshairCenterSnapFixed) {
            // 1.4.17: the old build added a fixed +2/+2 to every indicator, which pushed the whole
            // grid off the real crosshair by two GUI pixels. The reference mod snaps to the window
            // centre instead, so clear the old nudge once and keep only a deliberate user offset.
            if (I.crosshairOffsetX == 2 && I.crosshairOffsetY == 2) {
                I.crosshairOffsetX = 0;
                I.crosshairOffsetY = 0;
            }
            I.crosshairCenterSnapFixed = true;
        }
        if (!I.crosshairHudCenterFixed) {
            // 1.4.18: ensure the crosshair HUD element is stored at the true screen centre on any
            // aspect ratio (old 10px auto-snap could leave it slightly off after resizing/layout).
            float[] c = com.example.crystalpvp.module.HudOverlay.defaultPos(6); // CROSSHAIR
            if (I.hudX != null && I.hudX.length > 6) { I.hudX[6] = c[0]; I.hudY[6] = c[1]; }
            I.crosshairHudCenterFixed = true;
        }
        I.crosshairGap = Math.max(-5, Math.min(10, I.crosshairGap));
        I.crosshairScale = Math.max(50, Math.min(200, I.crosshairScale));
        I.crosshairOffsetX = Math.max(-10, Math.min(10, I.crosshairOffsetX));
        I.crosshairOffsetY = Math.max(-10, Math.min(10, I.crosshairOffsetY));
        I.crosshairIconOpacity = Math.max(30, Math.min(100, I.crosshairIconOpacity));
        I.crosshairHitmarkerDuration = Math.max(1, Math.min(40, I.crosshairHitmarkerDuration));
        I.crosshairShieldBreakDuration = Math.max(1, Math.min(40, I.crosshairShieldBreakDuration));
        I.crosshairColor = fixIntArray(I.crosshairColor, 6, 8);
        for (int i = 0; i < I.crosshairColor.length; i++) I.crosshairColor[i] = Math.max(0, Math.min(16, I.crosshairColor[i]));
        if (I.crosshairEntityTypes == null) I.crosshairEntityTypes = "player";
        I.crosshairEntityTypes = I.crosshairEntityTypes.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_:, ]", "");
        I.totemWarningScale = Math.max(50, Math.min(200, I.totemWarningScale));
        I.totemWarningColor = Math.max(0, Math.min(16, I.totemWarningColor));
        I.zoomAmount = Math.max(1, Math.min(50, I.zoomAmount));
        I.zoomSpeed = Math.max(1, Math.min(10, I.zoomSpeed));
        I.totemAlarmMs = Math.max(300, Math.min(5000, I.totemAlarmMs));
        I.totemPopScale = Math.max(10, Math.min(100, I.totemPopScale));
        I.totemPopPosition = Math.max(0, Math.min(5, I.totemPopPosition));
        I.totemPopXOffset = Math.max(-500, Math.min(500, I.totemPopXOffset));
        I.totemPopYOffset = Math.max(-300, Math.min(300, I.totemPopYOffset));
        I.totemPopDuration = Math.max(0, Math.min(4, I.totemPopDuration));
        I.totemPopDurationMs = Math.max(100, Math.min(3000, I.totemPopDurationMs));
        I.heldTotemSize = Math.max(0, Math.min(4, I.heldTotemSize));
        I.customHeldTotemScale = Math.max(10, Math.min(200, I.customHeldTotemScale));
        I.totemParticleAmount = I.hideTotemParticles ? 0 : Math.max(0, Math.min(100, I.totemParticleAmount));
        I.totemParticleColor = Math.max(0, Math.min(9, I.totemParticleColor));
        I.totemParticleHue = Math.max(0, Math.min(360, I.totemParticleHue));
        I.totemParticleSat = Math.max(0, Math.min(100, I.totemParticleSat));
        I.totemParticleBri = Math.max(0, Math.min(100, I.totemParticleBri));
        I.totemWarningStyle = Math.max(0, Math.min(2, I.totemWarningStyle));
        I.totemWarningTextMode = Math.max(0, Math.min(1, I.totemWarningTextMode));
        if (I.customWarningText == null) I.customWarningText = "";
        I.customWarningText = I.customWarningText.strip();
        if (I.customWarningText.length() > 32) I.customWarningText = I.customWarningText.substring(0, 32);
        if (I.totemCustomSkin == null) I.totemCustomSkin = "";
        if (I.keybindProfiles == null) I.keybindProfiles = new ArrayList<>();
        I.keybindProfiles.removeIf(java.util.Objects::isNull);
        for (KbProfile p : I.keybindProfiles) {
            if (p.name == null || p.name.isBlank()) p.name = "Profile";
            if (p.keys == null) p.keys = new LinkedHashMap<>();
        }
        I.activeKbProfile = Math.max(0, Math.min(Math.max(0, I.keybindProfiles.size() - 1), I.activeKbProfile));
        ensurePreset();
        save();
    }

    /** Preserve existing HUD positions while extending older six-element configs to v1.4.4 layout. */
    private static void fixHudArrays() {
        float[] defX = {0.008f, 0.008f, 0.008f, 0.008f, 0.008f, 0.008f, 0.5f, 0.5f, 0.008f};
        float[] defY = {0.010f, 0.060f, 0.105f, 0.275f, 0.445f, 0.615f, 0.5f, -1f, 0.780f};

        boolean[] oldShow = I.hudShow == null ? new boolean[0] : I.hudShow;
        boolean[] show = new boolean[9];
        java.util.Arrays.fill(show, true);
        show[8] = false;
        for (int i = 0; i < 9; i++) {
            if (i < oldShow.length) show[i] = oldShow[i];
            else if (oldShow.length == 3 && i >= 3 && i <= 5) show[i] = oldShow[2];
        }
        I.hudShow = show;

        float[] ox = I.hudX == null ? new float[0] : I.hudX;
        float[] oy = I.hudY == null ? new float[0] : I.hudY;
        int m = Math.min(ox.length, oy.length);
        float[] x = new float[9], y = new float[9];
        for (int i = 0; i < 9; i++) {
            if (m == 9) {                                  // already the full layout: keep it
                x[i] = ox[i];
                y[i] = oy[i];
            } else if (m == 6 && i < 6) {
                x[i] = ox[i];
                y[i] = oy[i];
            } else if (m >= 3) {
                if (i < m && i < 6) { x[i] = ox[i]; y[i] = oy[i]; }
                else if (m == 3 && i < 6) {                 // old single armor box becomes the helmet
                    x[i] = ox[2];
                    y[i] = oy[2] + (i - 2) * 0.165f;
                } else {
                    x[i] = defX[i];
                    y[i] = defY[i];
                }
            } else if (i < m) {
                x[i] = ox[i];
                y[i] = oy[i];
            } else {
                x[i] = defX[i];
                y[i] = defY[i];
            }
            // 1.0 is a real anchor (bottom/right edge), matching the HUD editor's drag clamp.
            // Clamping it to 0.98 here moved every bottom-placed element up on the next launch.
            x[i] = Math.max(0f, Math.min(1f, x[i]));
            if (i == 7 && y[i] < 0f) {
                // totem warning keeps its "below the crosshair" anchor (-1 = auto)
                y[i] = -1f;
            } else {
                y[i] = Math.max(0f, Math.min(1f, y[i]));
            }
        }
        // old configs pinned the totem warning at 72% height; move it back under the crosshair
        if (Math.abs(y[7] - 0.720f) < 0.002f) y[7] = -1f;
        I.hudX = x;
        I.hudY = y;
    }

    private static int[] fixIntArray(int[] source, int length, int fallback) {
        int[] fixed = new int[length];
        java.util.Arrays.fill(fixed, fallback);
        if (source != null) System.arraycopy(source, 0, fixed, 0, Math.min(source.length, length));
        return fixed;
    }

    private static int legacyHudColor(int color) {
        if (color == -1) return 0;
        return switch (color) {
            case 0xFFFFFFFF -> 8;
            case 0xFFFF5B5B -> 2;
            case 0xFFFFB02E -> 3;
            case 0xFFFFD93D -> 10;
            case 0xFF52E08A -> 4;
            case 0xFF35D6C7 -> 1;
            case 0xFF4D96FF -> 5;
            case 0xFF9B59FF -> 6;
            case 0xFFFF5FA2 -> 7;
            default -> 0;
        };
    }

    public static void save() {
        try {
            String json = GSON.toJson(I);
            if (Files.exists(FILE)) {
                try { Files.copy(FILE, BACKUP, StandardCopyOption.REPLACE_EXISTING); } catch (Exception ignored) {}
            }
            Files.writeString(FILE, json);
        } catch (Exception e) {
            CrystalPvpClient.LOGGER.warn("Could not write config", e);
        }
    }
}
