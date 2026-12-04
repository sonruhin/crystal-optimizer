package com.example.crystalpvp.module;

import com.example.crystalpvp.PvpConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.Optional;
import java.util.function.Consumer;

/** Manages the 16x16 custom Totem of Undying texture, PNG import, and Mojang player skin conversion. */
public final class TotemSkins {
    private TotemSkins() {}

    public static final int SIZE = 16;
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/item/totem_of_undying.png");
    private static final long MAX_UPLOAD_BYTES = 4L * 1024L * 1024L;

    private static volatile boolean initialized = false;
    private static volatile boolean appliedEnabled = true;
    private static volatile boolean appliedCustomMode = false;
    private static volatile int[] appliedPixels = new int[SIZE * SIZE];
    private static int[] basePixels = null;

    public static synchronized void snapshot() {
        appliedEnabled = TotemLogic.enabled();
        appliedCustomMode = PvpConfig.I.totemSkinCustom;
        appliedPixels = getCustomPixels();
        initialized = true;
    }

    public static boolean pending() {
        if (!initialized) snapshot();
        if (TotemLogic.enabled() != appliedEnabled) return true;
        if (PvpConfig.I.totemSkinCustom != appliedCustomMode) return true;
        return PvpConfig.I.totemSkinCustom && !Arrays.equals(getCustomPixels(), appliedPixels);
    }

    public static void apply(Minecraft mc) {
        snapshot();
        basePixels = null;
        if (mc != null) mc.reloadResourcePacks();
    }

    public static void paint(Identifier id, NativeImage img, int frameW, int frameH) {
        if (id == null || img == null) return;
        if (!"minecraft".equals(id.getNamespace()) || !"item/totem_of_undying".equals(id.getPath())) return;
        if (!initialized) snapshot();
        if (!appliedEnabled || !appliedCustomMode || frameW <= 0 || frameH <= 0) return;

        int[] px = appliedPixels;
        if (px == null || px.length != SIZE * SIZE || isEmpty(px)) return;

        for (int fy = 0; fy + frameH <= img.getHeight(); fy += frameH) {
            for (int fx = 0; fx + frameW <= img.getWidth(); fx += frameW) {
                for (int y = 0; y < frameH; y++) {
                    for (int x = 0; x < frameW; x++) {
                        int c = px[(y * SIZE / frameH) * SIZE + (x * SIZE / frameW)];
                        img.setPixel(fx + x, fy + y, ((c >>> 24) >= 128) ? (c | 0xFF000000) : 0);
                    }
                }
            }
        }
    }

    public static int[] getCustomPixels() {
        return decodePixels(PvpConfig.I.totemCustomSkin);
    }

    public static void setCustomPixels(int[] pixels) {
        PvpConfig.I.totemCustomSkin = encodePixels(pixels);
        PvpConfig.save();
    }

    public static boolean isEmpty(int[] pixels) {
        if (pixels == null || pixels.length == 0) return true;
        for (int c : pixels) if (((c >>> 24) & 255) >= 128) return false;
        return true;
    }

    public static int[] decodePixels(String raw) {
        int[] out = new int[SIZE * SIZE];
        if (raw == null || raw.isEmpty()) return out;
        String[] parts = raw.split(",");
        for (int i = 0; i < Math.min(out.length, parts.length); i++) {
            try { out[i] = (int) Long.parseLong(parts[i].trim(), 16); } catch (Exception ignored) {}
        }
        return out;
    }

    public static String encodePixels(int[] pixels) {
        if (pixels == null || pixels.length == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(SIZE * SIZE, pixels.length); i++) {
            if (i > 0) sb.append(',');
            sb.append(Integer.toHexString(pixels[i]));
        }
        return sb.toString();
    }

    public static int[] importImage(Path file) {
        try {
            if (file == null || !Files.isRegularFile(file) || Files.size(file) > MAX_UPLOAD_BYTES) return null;
            try (InputStream in = Files.newInputStream(file); NativeImage img = NativeImage.read(in)) {
                return convert(img);
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static int[] base() {
        if (basePixels != null) return basePixels.clone();
        int[] out = new int[SIZE * SIZE];
        try {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(TEXTURE);
            if (res.isPresent()) {
                try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
                    out = sample(img);
                }
            }
        } catch (Exception ignored) {}
        basePixels = out;
        return out.clone();
    }

    public static void fetchPlayer(String username, Consumer<int[]> callback) {
        Minecraft mc = Minecraft.getInstance();
        Thread t = new Thread(() -> {
            int[] result = null;
            try {
                HttpClient http = HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(5))
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build();
                String profileJson = text(http, "https://api.mojang.com/users/profiles/minecraft/"
                        + URLEncoder.encode(username.trim(), StandardCharsets.UTF_8));
                if (profileJson != null) {
                    String uuid = JsonParser.parseString(profileJson).getAsJsonObject().get("id").getAsString();
                    String sessionJson = text(http, "https://sessionserver.mojang.com/session/minecraft/profile/" + uuid);
                    String url = sessionJson == null ? null : skinUrl(sessionJson);
                    if (url != null && url.startsWith("http")) {
                        if (url.contains("textures.minecraft.net")) url = url.replace("http://", "https://");
                        HttpResponse<byte[]> resp = http.send(
                                HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).GET().build(),
                                HttpResponse.BodyHandlers.ofByteArray());
                        if (resp.statusCode() == 200 && resp.body().length <= MAX_UPLOAD_BYTES) {
                            try (NativeImage img = NativeImage.read(new ByteArrayInputStream(resp.body()))) {
                                result = convert(img);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
            int[] fin = result;
            if (mc != null) mc.execute(() -> callback.accept(fin));
        }, "crystalpvp-totem-skin");
        t.setDaemon(true);
        t.start();
    }

    private static String text(HttpClient http, String url) throws Exception {
        HttpResponse<String> resp = http.send(
                HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        return resp.statusCode() == 200 ? resp.body() : null;
    }

    private static String skinUrl(String sessionJson) {
        JsonArray props = JsonParser.parseString(sessionJson).getAsJsonObject().getAsJsonArray("properties");
        if (props == null) return null;
        for (JsonElement el : props) {
            JsonObject obj = el.getAsJsonObject();
            if ("textures".equals(obj.get("name").getAsString())) {
                String decoded = new String(Base64.getDecoder().decode(obj.get("value").getAsString()), StandardCharsets.UTF_8);
                JsonObject textures = JsonParser.parseString(decoded).getAsJsonObject().getAsJsonObject("textures");
                if (textures != null && textures.has("SKIN")) {
                    return textures.getAsJsonObject("SKIN").get("url").getAsString();
                }
            }
        }
        return null;
    }

    private static int[] convert(NativeImage img) {
        int w = img.getWidth(), h = img.getHeight();
        if (w >= 64 && w % 64 == 0 && (h == w || h == w / 2)) return fromPlayerSkin(img);
        return sample(img);
    }

    /** Turns a standard 64x64 or 64x32 Minecraft player skin into a 16x16 mini-totem sprite. */
    private static int[] fromPlayerSkin(NativeImage img) {
        int s = img.getWidth() / 64;
        boolean old = img.getHeight() == img.getWidth() / 2;
        int[] out = new int[SIZE * SIZE];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                put(out, 4 + x, y, layer(img, s, 8 + x, 8 + y, 40 + x, 8 + y, true));
            }
        }
        int[] torsoRows = {20, 22, 25, 27, 30};
        for (int r = 0; r < torsoRows.length; r++) {
            for (int x = 4; x < 12; x++) {
                int sx = 20 + (x - 4);
                put(out, x, 8 + r, layer(img, s, sx, torsoRows[r], sx, torsoRows[r] + 16, !old));
            }
        }
        int[] armRows = {31, 26, 21};
        for (int r = 0; r < 3; r++) {
            int ox = r == 0 ? 1 : 2;
            int count = r == 2 ? 2 : 1;
            for (int a = 1; a <= 3; a++) {
                int sy = armRows[r];
                put(out, a, 8 + r, layer(img, s, 44 + ox, sy, 44 + ox, sy + 16, !old));
                if (old) put(out, 15 - a, 8 + r, layer(img, s, 47 - ox, sy, 0, 0, false));
                else put(out, 15 - a, 8 + r, layer(img, s, 39 - ox, sy + 32, 55 - ox, sy + 32, true));
            }
            if (count > 2) break;
        }
        int[][] legCoords = {{5, 22}, {5, 27}, {6, 31}};
        for (int r = 0; r < legCoords.length; r++) {
            int lx = legCoords[r][0], ly = legCoords[r][1];
            for (int x = 4; x < 8; x++) {
                int dx = x - 4;
                put(out, x, 13 + r, layer(img, s, 4 + dx, ly, 4 + dx, ly + 16, !old));
                if (old) put(out, 15 - x, 13 + r, layer(img, s, 7 - dx, ly, 0, 0, false));
                else put(out, 15 - x, 13 + r, layer(img, s, 23 - dx, ly + 32, 7 - dx, ly + 32, true));
            }
        }
        return out;
    }

    private static int layer(NativeImage img, int scale, int bx, int by, int ox, int oy, boolean hasOverlay) {
        int base = pixel(img, scale, bx, by);
        if (hasOverlay) {
            int ov = pixel(img, scale, ox, oy);
            if (((ov >>> 24) & 255) >= 128) return ov | 0xFF000000;
        }
        return ((base >>> 24) & 255) == 0 ? 0 : (base | 0xFF000000);
    }

    private static int pixel(NativeImage img, int scale, int x, int y) {
        int px = x * scale, py = y * scale;
        if (px < 0 || py < 0 || px >= img.getWidth() || py >= img.getHeight()) return 0;
        return img.getPixel(px, py);
    }

    private static void put(int[] out, int x, int y, int color) {
        if (x >= 0 && x < SIZE && y >= 0 && y < SIZE) out[y * SIZE + x] = color;
    }

    private static int[] sample(NativeImage img) {
        int[] out = new int[SIZE * SIZE];
        int side = Math.max(1, Math.min(img.getWidth(), img.getHeight()));
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int c = img.getPixel(x * side / SIZE, y * side / SIZE);
                out[y * SIZE + x] = ((c >>> 24) >= 128) ? (c | 0xFF000000) : 0;
            }
        }
        return out;
    }
}
