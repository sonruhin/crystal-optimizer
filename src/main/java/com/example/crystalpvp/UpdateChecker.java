package com.example.crystalpvp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Locale;

/**
 * In-game updater: asks the GitHub Releases API of the user's (private) repo for the newest
 * release, downloads the .jar asset into the mods folder and asks for a restart.
 * Everything runs on a background thread; the menu only reads the volatile fields.
 */
public final class UpdateChecker {
    private UpdateChecker() {}

    public static final String MOD_ID = "crystalpvp";

    public static volatile String state = "idle";     // idle | checking | downloading | done | error
    public static volatile String message = "Press Check for Updates";
    public static volatile String latestTag = "";
    public static volatile String assetName = "";
    public static volatile String installedPath = "";
    public static volatile float progress = 0f;
    /** Set once when a check finds a newer release, so the client can mention it in chat. */
    public static volatile boolean freshUpdate = false;
    private static volatile String assetUrl = "";

    private static volatile HttpClient HTTP = null;

    private static HttpClient http() {
        HttpClient c = HTTP;
        if (c == null) {
            c = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .followRedirects(HttpClient.Redirect.ALWAYS)
                    .build();
            HTTP = c;
        }
        return c;
    }

    public static String currentVersion() {
        try {
            return FabricLoader.getInstance().getModContainer(MOD_ID)
                    .map(c -> c.getMetadata().getVersion().getFriendlyString())
                    .orElse("1.0.0");
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    /** "owner/repo" cleaned up from whatever the user typed (full URLs work too). */
    public static String repo() {
        String r = PvpConfig.I.updateRepo == null ? "" : PvpConfig.I.updateRepo.trim();
        if (r.startsWith("https://github.com/")) r = r.substring("https://github.com/".length());
        if (r.startsWith("http://github.com/")) r = r.substring("http://github.com/".length());
        if (r.startsWith("github.com/")) r = r.substring("github.com/".length());
        if (r.endsWith(".git")) r = r.substring(0, r.length() - 4);
        while (r.endsWith("/")) r = r.substring(0, r.length() - 1);
        return r;
    }

    public static boolean configured() {
        return repo().matches("[A-Za-z0-9._-]+/[A-Za-z0-9._-]+");
    }

    public static boolean busy() {
        return "checking".equals(state) || "downloading".equals(state);
    }

    public static boolean updateReady() {
        return !assetUrl.isEmpty() && latestTag != null && !latestTag.isEmpty();
    }

    private static HttpRequest.Builder request(String url) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "CrystalOptimizer-Updater");
        String tok = PvpConfig.I.updateToken == null ? "" : PvpConfig.I.updateToken.trim();
        if (!tok.isEmpty()) b.header("Authorization", "Bearer " + tok);
        return b;
    }

    /** Starts an update check on a background thread (safe to call again later). */
    public static synchronized void check() {
        if (busy()) return;
        if (!configured()) {
            state = "error";
            message = "Set your repo first: Settings > Update Repo (owner/repo)";
            return;
        }
        state = "checking";
        message = "Checking " + repo() + "...";
        progress = 0f;
        Thread t = new Thread(UpdateChecker::doCheck, "crystalpvp-update-check");
        t.setDaemon(true);
        t.start();
    }

    private static void doCheck() {
        try {
            HttpResponse<String> res = http().send(request("https://api.github.com/repos/" + repo() + "/releases/latest").GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            int code = res.statusCode();
            if (code == 401 || code == 403) {
                state = "error";
                message = "Private repo: add a GitHub Token in Settings (needs repo read access)";
                return;
            }
            if (code == 404) {
                state = "error";
                message = "Repo or release not found (private repo needs a Token)";
                return;
            }
            if (code != 200) {
                state = "error";
                message = "GitHub answered " + code;
                return;
            }
            JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
            String tag = o.has("tag_name") && !o.get("tag_name").isJsonNull() ? o.get("tag_name").getAsString() : "";
            latestTag = tag;
            assetUrl = "";
            assetName = "";
            if (o.has("assets") && o.get("assets").isJsonArray()) {
                JsonArray assets = o.getAsJsonArray("assets");
                // Prefer the newest crystalpvp jar, then any jar.
                for (var a : assets) {
                    if (!a.isJsonObject()) continue;
                    JsonObject ao = a.getAsJsonObject();
                    String n = ao.has("name") ? ao.get("name").getAsString() : "";
                    String url = ao.has("browser_download_url") ? ao.get("browser_download_url").getAsString() : "";
                    if (!n.toLowerCase(Locale.ROOT).endsWith(".jar") || url.isEmpty()) continue;
                    boolean preferred = n.toLowerCase(Locale.ROOT).contains("crystal");
                    if (assetUrl.isEmpty() || preferred) {
                        assetName = n;
                        assetUrl = url;
                        if (preferred) break;
                    }
                }
            }
            PvpConfig.I.latestVersion = tag;
            PvpConfig.I.lastUpdateCheck = System.currentTimeMillis();
            PvpConfig.save();
            if (tag.isEmpty()) {
                state = "error";
                message = "Latest release has no tag name";
            } else if (isNewer(tag, currentVersion())) {
                state = "done";
                freshUpdate = true;
                message = assetUrl.isEmpty()
                        ? "New release " + tag + " found, but it has no .jar asset"
                        : "Update available: " + tag + "  (installed: " + currentVersion() + ")";
            } else {
                state = "done";
                freshUpdate = false;
                message = "You are up to date (" + currentVersion() + ")";
            }
        } catch (Throwable e) {
            state = "error";
            message = "Check failed: " + e.getClass().getSimpleName();
        }
    }

    /** Downloads the found jar into mods/ and replaces the old Crystal Optimizer jar. */
    public static synchronized void install() {
        if (busy()) return;
        if (!updateReady()) {
            state = "error";
            message = "Press Check for Updates first";
            return;
        }
        state = "downloading";
        message = "Downloading " + assetName + "...";
        progress = 0f;
        Thread t = new Thread(UpdateChecker::doInstall, "crystalpvp-update-install");
        t.setDaemon(true);
        t.start();
    }

    private static void doInstall() {
        Path tmp = null;
        try {
            Path mods = FabricLoader.getInstance().getGameDir().resolve("mods");
            Files.createDirectories(mods);
            String name = assetName.toLowerCase(Locale.ROOT).endsWith(".jar") ? assetName : "crystalpvp-" + latestTag + ".jar";
            if (!name.toLowerCase(Locale.ROOT).startsWith("crystalpvp")) name = "crystalpvp-" + name;
            Path target = mods.resolve(name);
            tmp = mods.resolve(name + ".part");

            HttpResponse<InputStream> res = http().send(request(assetUrl).GET().build(), HttpResponse.BodyHandlers.ofInputStream());
            if (res.statusCode() != 200) {
                state = "error";
                message = res.statusCode() == 401 || res.statusCode() == 403
                        ? "Download refused - the Token needs repo read access"
                        : "Download failed (GitHub " + res.statusCode() + ")";
                return;
            }
            long total = res.headers().firstValueAsLong("content-length").orElse(-1L);
            long done = 0L;
            try (InputStream in = res.body()) {
                Files.createDirectories(mods);
                try (var out = Files.newOutputStream(tmp)) {
                    byte[] buf = new byte[16384];
                    int r;
                    while ((r = in.read(buf)) > 0) {
                        out.write(buf, 0, r);
                        done += r;
                        if (total > 0) progress = Math.min(0.99f, done / (float) total);
                    }
                }
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            tmp = null;
            installedPath = target.toString();
            progress = 1f;

            // Remove the older Crystal Optimizer jars so Fabric does not load two versions.
            try (var stream = Files.list(mods)) {
                for (Path p : stream.toList()) {
                    String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                    if (n.endsWith(".jar") && n.contains("crystalpvp") && !p.equals(target)) {
                        try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                    }
                }
            } catch (Exception ignored) {}

            state = "done";
            message = "Installed " + target.getFileName() + " - restart Minecraft to use it";
        } catch (Throwable e) {
            state = "error";
            message = "Install failed: " + e.getClass().getSimpleName();
            if (tmp != null) {
                try { Files.deleteIfExists(tmp); } catch (Exception ignored) {}
            }
        }
    }

    /** Simple version compare: "1.2.0" vs "v1.3.0", ignoring extra text after the numbers. */
    public static boolean isNewer(String candidate, String current) {
        int[] a = parts(candidate), b = parts(current);
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0, y = i < b.length ? b[i] : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    private static int[] parts(String v) {
        if (v == null) return new int[0];
        String s = v.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("v")) s = s.substring(1);
        String[] bits = s.split("[^0-9]+");
        int n = 0;
        for (String b : bits) if (!b.isEmpty() && n < 4) n++;
        int[] out = new int[n];
        int i = 0;
        for (String b : bits) if (!b.isEmpty() && i < n) {
            try { out[i] = Math.min(9999, Integer.parseInt(b)); } catch (Exception ignored) { out[i] = 0; }
            i++;
        }
        return out;
    }
}
