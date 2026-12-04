package com.example.crystalpvp.module;

import com.example.crystalpvp.CrystalPvpClient;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;

/** Persistent totem pop & offhand refill statistics. */
public final class TotemStats {
    private TotemStats() {}

    public static final String SINGLEPLAYER = "Singleplayer";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("crystalpvp-totem-stats.json");
    private static final int MAX_RECENT = 30;

    public static class ServerStats {
        public String name;
        public long ownPops;
        public long otherPops;
        public long lastSeen;
        public ServerStats() {}
        public ServerStats(String name) { this.name = name; }
        public long total() { return ownPops + otherPops; }
    }

    private static class Store {
        long ownPops, otherPops;
        long refillCount, refillTotal, refillBest, refillLast;
        List<Long> recentRefills = new ArrayList<>();
        Map<String, ServerStats> servers = new LinkedHashMap<>();
        Map<String, long[]> days = new LinkedHashMap<>();
    }

    private static Store S = new Store();
    private static int sessionOwnPops = 0;
    private static int sessionOtherPops = 0;
    private static boolean loaded = false;
    private static String lastServer = null;

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (Files.exists(FILE)) {
                Store st = GSON.fromJson(Files.readString(FILE), Store.class);
                if (st != null) S = st;
            }
        } catch (Exception e) {
            CrystalPvpClient.LOGGER.warn("Could not load totem stats", e);
        }
        if (S.recentRefills == null) S.recentRefills = new ArrayList<>();
        if (S.servers == null) S.servers = new LinkedHashMap<>();
        if (S.days == null) S.days = new LinkedHashMap<>();
    }

    public static synchronized void save() {
        if (!loaded) return;
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(S));
        } catch (Exception ignored) {}
    }

    public static synchronized void recordOwnPop() {
        load();
        S.ownPops++;
        sessionOwnPops++;
        long now = System.currentTimeMillis();
        String srv = currentServer();
        if (srv != null) {
            ServerStats ss = S.servers.computeIfAbsent(srv, ServerStats::new);
            ss.ownPops++;
            ss.lastSeen = now;
        }
        S.days.computeIfAbsent(LocalDate.now().toString(), k -> new long[2])[0]++;
        save();
    }

    public static synchronized void recordOtherPop() {
        load();
        S.otherPops++;
        sessionOtherPops++;
        long now = System.currentTimeMillis();
        String srv = currentServer();
        if (srv != null) {
            ServerStats ss = S.servers.computeIfAbsent(srv, ServerStats::new);
            ss.otherPops++;
            ss.lastSeen = now;
        }
        S.days.computeIfAbsent(LocalDate.now().toString(), k -> new long[2])[1]++;
        save();
    }

    public static synchronized void recordRefill(long ms) {
        load();
        if (ms <= 0 || ms > RefillTracker.GIVE_UP_MS) return;
        S.refillCount++;
        S.refillTotal += ms;
        S.refillBest = S.refillBest <= 0 ? ms : Math.min(S.refillBest, ms);
        S.refillLast = ms;
        S.recentRefills.add(ms);
        while (S.recentRefills.size() > MAX_RECENT) S.recentRefills.remove(0);
        save();
    }

    public static void onClientTick() {
        String srv = currentServer();
        if (srv != null && !srv.equals(lastServer)) {
            synchronized (TotemStats.class) {
                load();
                S.servers.computeIfAbsent(srv, ServerStats::new).lastSeen = System.currentTimeMillis();
                save();
            }
        }
        lastServer = srv;
    }

    public static synchronized void resetAll() {
        S = new Store();
        sessionOwnPops = 0;
        sessionOtherPops = 0;
        loaded = true;
        save();
    }

    public static synchronized long getOwnPops() { load(); return S.ownPops; }
    public static synchronized long getOtherPops() { load(); return S.otherPops; }
    public static int getSessionOwnPops() { return sessionOwnPops; }
    public static int getSessionOtherPops() { return sessionOtherPops; }
    public static synchronized long getRefillCount() { load(); return S.refillCount; }
    public static synchronized long getRefillAverage() { load(); return S.refillCount <= 0 ? 0 : S.refillTotal / S.refillCount; }
    public static synchronized long getRefillBest() { load(); return S.refillBest; }
    public static synchronized long getRefillLast() { load(); return S.refillLast; }

    public static synchronized long[] getRecentRefills() {
        load();
        long[] out = new long[S.recentRefills.size()];
        for (int i = 0; i < out.length; i++) out[i] = S.recentRefills.get(i);
        return out;
    }

    public static synchronized long todayOwnPops() {
        load();
        long[] d = S.days.get(LocalDate.now().toString());
        return d != null && d.length > 0 ? d[0] : 0L;
    }

    public static synchronized long bestDayOwnPops() {
        load();
        long best = 0L;
        for (long[] d : S.days.values()) if (d != null && d.length > 0) best = Math.max(best, d[0]);
        return best;
    }

    public static synchronized List<ServerStats> getServers() {
        load();
        List<ServerStats> list = new ArrayList<>();
        for (ServerStats ss : S.servers.values()) {
            ServerStats c = new ServerStats(ss.name);
            c.ownPops = ss.ownPops;
            c.otherPops = ss.otherPops;
            c.lastSeen = ss.lastSeen;
            list.add(c);
        }
        list.sort((a, b) -> Long.compare(b.total(), a.total()));
        return list;
    }

    public static String currentServer() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null) return null;
            if (mc.isLocalServer()) return SINGLEPLAYER;
            ServerData sd = mc.getCurrentServer();
            if (sd == null) return null;
            return normalize(sd.ip);
        } catch (Exception e) {
            return null;
        }
    }

    private static String normalize(String ip) {
        if (ip == null) return null;
        String s = ip.strip().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return null;
        if (s.endsWith(":25565")) s = s.substring(0, s.length() - 6);
        if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        String[] parts = s.split("\\.");
        boolean numeric = s.chars().allMatch(c -> (c >= '0' && c <= '9') || c == '.' || c == ':');
        if (!numeric && parts.length > 2) {
            int keep = 2;
            String tld = parts[parts.length - 1];
            String sld = parts[parts.length - 2];
            if (tld.length() == 2 && (sld.equals("co") || sld.equals("com") || sld.equals("org") || sld.equals("net"))) keep = 3;
            if (parts.length > keep) {
                StringBuilder sb = new StringBuilder();
                for (int i = parts.length - keep; i < parts.length; i++) {
                    if (sb.length() > 0) sb.append('.');
                    sb.append(parts[i]);
                }
                return sb.toString();
            }
        }
        return s;
    }
}
