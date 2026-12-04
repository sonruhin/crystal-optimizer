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
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * In-game updater. Tries the public GitHub Releases API first; when that is blocked or
 * rate-limited (HTTP 403) it falls back to the public release pages:
 *   1. /releases/latest redirect  -> latest tag
 *   2. /releases/expanded_assets/<tag> -> exact .jar asset link
 *   3. a guessed /releases/download/<tag>/crystalpvp-<tag>.jar URL
 * Downloads the .jar into the mods folder and asks for a restart.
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
    private static volatile HttpClient HTTP_NO_REDIRECT = null;

    private static final Pattern TAG_IN_PATH = Pattern.compile("/tag/([^/?#]+)");
    private static final Pattern TAG_IN_BODY = Pattern.compile("/releases/tag/([^/?\"#]+)");
    private static final Pattern JAR_IN_BODY = Pattern.compile("href=\"([^\"]*/releases/download/[^\"]+\\.jar)\"");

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

    private static HttpClient httpNoRedirect() {
        HttpClient c = HTTP_NO_REDIRECT;
        if (c == null) {
            c = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();
            HTTP_NO_REDIRECT = c;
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

    private static HttpRequest.Builder apiRequest(String url) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "CrystalOptimizer-Updater");
        String tok = token();
        if (!tok.isEmpty()) b.header("Authorization", "Bearer " + tok);
        return b;
    }

    /** Plain browser-like request for github.com HTML pages (no JSON accept header). */
    private static HttpRequest.Builder webRequest(String url) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "en-US,en;q=0.8")
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) CrystalOptimizer-Updater");
        String tok = token();
        if (!tok.isEmpty()) b.header("Authorization", "Bearer " + tok);
        return b;
    }

    private static String token() {
        String t = PvpConfig.I.updateToken == null ? "" : PvpConfig.I.updateToken.trim();
        return t.isEmpty() ? "" : t;
    }

    /** Starts an update check on a background thread (safe to call again later). */
    public static synchronized void check() {
        if (busy()) return;
        if (!configured()) {
            state = "error";
            message = "Update repo is not set";
            return;
        }
        state = "checking";
        message = "Checking " + repo() + "...";
        progress = 0f;
        Thread t = new Thread(UpdateChecker::doCheck, "crystalpvp-update-check");
        t.setDaemon(true);
        t.start();
    }

    // ---------------------------------------------------------------- fallbacks

    /** Reads the latest tag from the /releases/latest redirect (works without the API). */
    private static String tagFromLatestRedirect() {
        try {
            HttpResponse<String> res = httpNoRedirect().send(
                    webRequest("https://github.com/" + repo() + "/releases/latest").GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            int code = res.statusCode();
            if (code >= 300 && code < 400) {
                String loc = res.headers().firstValue("location").orElse("");
                Matcher m = TAG_IN_PATH.matcher(loc);
                if (m.find()) return m.group(1);
            }
            if (code == 200) {
                Matcher m = TAG_IN_BODY.matcher(res.body());
                if (m.find()) return m.group(1);
            }
        } catch (Throwable ignored) {}
        return "";
    }

    /** Finds the exact .jar link on the release page (asset list is loaded separately by GitHub). */
    private static boolean assetFromExpandedAssets(String tag) {
        try {
            HttpResponse<String> res = http().send(
                    webRequest("https://github.com/" + repo() + "/releases/expanded_assets/" + tag).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) return false;
            Matcher jm = JAR_IN_BODY.matcher(res.body());
            String best = "", bestName = "";
            while (jm.find()) {
                String href = jm.group(1).replace("&amp;", "&");
                String name = href.substring(href.lastIndexOf('/') + 1);
                if (!name.toLowerCase(Locale.ROOT).endsWith(".jar")) continue;
                String lower = name.toLowerCase(Locale.ROOT);
                if (lower.contains("sources") || lower.contains("javadoc")) continue;
                boolean preferred = lower.contains("crystal");
                if (best.isEmpty() || preferred) {
                    best = href;
                    bestName = name;
                    if (preferred) break;
                }
            }
            if (best.isEmpty()) return false;
            assetUrl = best.startsWith("http") ? best : "https://github.com" + best;
            assetName = bestName;
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Last resort: the asset name this project always uses. */
    private static boolean guessAsset(String tag) {
        if (tag == null || tag.isEmpty()) return false;
        String plain = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
        for (String candidate : new String[]{"crystalpvp-" + plain + ".jar", "crystalpvp-" + tag + ".jar"}) {
            assetUrl = "https://github.com/" + repo() + "/releases/download/" + tag + "/" + candidate;
            assetName = candidate;
            return true;
        }
        return false;
    }

    /** Public HTML fallback used when the unauthenticated GitHub API is blocked or rate-limited. */
    private static boolean fetchLatestFromHtml() {
        String tag = tagFromLatestRedirect();
        if (tag.isEmpty()) {
            // Follow the redirect and parse the release page body as a second try.
            try {
                HttpResponse<String> res = http().send(
                        webRequest("https://github.com/" + repo() + "/releases/latest").GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    Matcher m = TAG_IN_BODY.matcher(res.body());
                    if (m.find()) tag = m.group(1);
                }
            } catch (Throwable ignored) {}
        }
        if (tag.isEmpty()) return false;
        latestTag = tag;
        assetUrl = "";
        assetName = "";
        if (assetFromExpandedAssets(tag)) return true;
        return guessAsset(tag);
    }

    // ---------------------------------------------------------------- check

    private static void doCheck() {
        Integer apiCode = null;
        // Never trust a previous result here: a stale tag would hide a failed check.
        latestTag = "";
        assetUrl = "";
        assetName = "";
        try {
            HttpResponse<String> res = http().send(apiRequest("https://api.github.com/repos/" + repo() + "/releases/latest").GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            apiCode = res.statusCode();
            String tag = "";
            if (apiCode == 200) {
                JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
                tag = o.has("tag_name") && !o.get("tag_name").isJsonNull() ? o.get("tag_name").getAsString() : "";
                latestTag = tag;
                assetUrl = "";
                assetName = "";
                if (o.has("assets") && o.get("assets").isJsonArray()) {
                    JsonArray assets = o.getAsJsonArray("assets");
                    for (var a : assets) {
                        if (!a.isJsonObject()) continue;
                        JsonObject ao = a.getAsJsonObject();
                        String n = ao.has("name") ? ao.get("name").getAsString() : "";
                        String url = ao.has("browser_download_url") ? ao.get("browser_download_url").getAsString() : "";
                        String lower = n.toLowerCase(Locale.ROOT);
                        if (!lower.endsWith(".jar") || url.isEmpty()) continue;
                        if (lower.contains("sources") || lower.contains("javadoc")) continue;
                        boolean preferred = lower.contains("crystal");
                        if (assetUrl.isEmpty() || preferred) {
                            assetName = n;
                            assetUrl = url;
                            if (preferred) break;
                        }
                    }
                }
                // API worked but had no usable asset: resolve the link from the public pages.
                if (!tag.isEmpty() && assetUrl.isEmpty() && !assetFromExpandedAssets(tag)) {
                    guessAsset(tag);
                }
            }
        } catch (Throwable ignored) {
            apiCode = null;
        }

        boolean ok = latestTag != null && !latestTag.isEmpty() && !assetUrl.isEmpty();
        if (!ok) {
            // API blocked, rate-limited, offline for JSON, or no asset: use the public pages.
            if (fetchLatestFromHtml()) {
                ok = true;
            }
        }

        try {
            if (!ok) {
                state = "error";
                if (apiCode == null) {
                    message = "Could not reach GitHub - check your connection";
                } else if (apiCode == 401 || apiCode == 403) {
                    message = "GitHub API limit (HTTP " + apiCode + "); could not read the public release page";
                } else if (apiCode == 404) {
                    message = "Repo or release not found";
                } else {
                    message = "GitHub answered " + apiCode;
                }
                return;
            }

            String tag = latestTag;
            PvpConfig.I.latestVersion = tag;
            PvpConfig.I.lastUpdateCheck = System.currentTimeMillis();
            PvpConfig.save();
            if (tag == null || tag.isEmpty()) {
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

    // ---------------------------------------------------------------- install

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

    /** Every URL worth trying for this release, best first. */
    private static List<String> downloadCandidates() {
        Set<String> urls = new LinkedHashSet<>();
        if (!assetUrl.isEmpty()) urls.add(assetUrl);
        String tag = latestTag;
        String plain = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
        String base = "https://github.com/" + repo() + "/releases/download/" + tag + "/";
        urls.add(base + "crystalpvp-" + plain + ".jar");
        urls.add(base + "crystalpvp-" + tag + ".jar");
        urls.add(base + "crystalpvp-" + plain + "-sources.jar");
        return new ArrayList<>(urls);
    }

    private static void doInstall() {
        Path tmp = null;
        try {
            Path mods = FabricLoader.getInstance().getGameDir().resolve("mods");
            Files.createDirectories(mods);
            String name = assetName.toLowerCase(Locale.ROOT).endsWith(".jar") ? assetName : "crystalpvp-" + latestTag + ".jar";
            if (name.toLowerCase(Locale.ROOT).contains("sources")) name = "crystalpvp-" + latestTag + ".jar";
            if (!name.toLowerCase(Locale.ROOT).startsWith("crystalpvp")) name = "crystalpvp-" + name;
            Path target = mods.resolve(name);
            tmp = mods.resolve(name + ".part");

            int lastCode = -1;
            boolean got = false;
            for (String url : downloadCandidates()) {
                HttpResponse<InputStream> res = http().send(
                        HttpRequest.newBuilder(URI.create(url))
                                .timeout(Duration.ofSeconds(60))
                                .header("Accept", "application/octet-stream")
                                .header("User-Agent", "CrystalOptimizer-Updater")
                                .GET().build(),
                        HttpResponse.BodyHandlers.ofInputStream());
                lastCode = res.statusCode();
                if (lastCode != 200) {
                    try { res.body().close(); } catch (Exception ignored) {}
                    continue;
                }
                long total = res.headers().firstValueAsLong("content-length").orElse(-1L);
                long done = 0L;
                Files.createDirectories(mods);
                try (InputStream in = res.body(); var out = Files.newOutputStream(tmp)) {
                    byte[] buf = new byte[16384];
                    int r;
                    while ((r = in.read(buf)) > 0) {
                        out.write(buf, 0, r);
                        done += r;
                        if (total > 0) progress = Math.min(0.99f, done / (float) total);
                    }
                }
                if (done < 1024) { // definitely not a jar
                    Files.deleteIfExists(tmp);
                    continue;
                }
                got = true;
                break;
            }
            if (!got) {
                state = "error";
                message = (lastCode == 401 || lastCode == 403)
                        ? "Download refused (HTTP " + lastCode + ") - add a GitHub token in Config if the repo is private"
                        : "Download failed (GitHub " + lastCode + ")";
                if (tmp != null) {
                    try { Files.deleteIfExists(tmp); } catch (Exception ignored) {}
                }
                return;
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
