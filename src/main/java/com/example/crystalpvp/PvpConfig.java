package com.example.crystalpvp;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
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
        I = d;
        save();
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                PvpConfig c = GSON.fromJson(Files.readString(FILE), PvpConfig.class);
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
        ensurePreset();
        save();
    }

    public static void save() {
        try { Files.writeString(FILE, GSON.toJson(I)); }
        catch (Exception e) { CrystalPvpClient.LOGGER.warn("Could not write config", e); }
    }
}
