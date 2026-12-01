package com.example.crystalpvp.ui;

import com.example.crystalpvp.PvpConfig;
import com.example.crystalpvp.UpdateChecker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Updates tab: checks the GitHub repo set in Settings and installs the newest release jar
 * into the mods folder, so the user never has to leave the game to update.
 */
public final class UpdatesView {
    private final Consumer<String> toast;

    private int x0, y0, w0, h0;

    public UpdatesView(Consumer<String> toast) { this.toast = toast; }

    private int[] checkRect() { return new int[]{x0, y0 + 46, 132, 18}; }
    private int[] installRect() { return new int[]{x0 + 138, y0 + 46, 132, 18}; }

    private void button(GuiGraphics g, Font f, int[] r, String label, boolean hov, int accent, boolean enabled) {
        int tc = enabled ? Gfx.TEXT : Gfx.DIM;
        Gfx.glow(g, r[0], r[1], r[2], r[3], 5, accent, enabled && hov ? 0.8f : 0f);
        Gfx.rrectBordered(g, r[0], r[1], r[2], r[3], 6,
                Gfx.mix(Gfx.CARD, Gfx.CARD_HOVER, enabled && hov ? 1f : 0f),
                enabled ? (hov ? accent : Gfx.BORDER) : Gfx.BORDER);
        Gfx.textCentered(g, f, label, r[0] + r[2] / 2, r[1] + 5, tc);
    }

    private List<String> wrap(Font f, String text, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = line.isEmpty() ? word : line + " " + word;
            if (f.width(test) > maxW && !line.isEmpty()) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (!line.isEmpty()) out.add(line.toString());
        return out;
    }

    public void render(GuiGraphics g, Font f, int x, int y, int w, int h, int mx, int my, float dt, boolean interactive) {
        x0 = x; y0 = y; w0 = w; h0 = h;

        Gfx.text(g, f, "Updates", x + 2, y + 3, Gfx.TEXT);
        String cur = "installed: v" + UpdateChecker.currentVersion();
        Gfx.textScaled(g, f, cur, x + w - 4 - Math.round(f.width(cur) * 0.7f), y + 5, 0.7f, Gfx.DIM);

        boolean configured = UpdateChecker.configured();
        String repoLine = configured ? UpdateChecker.repo() : "no repo set (Settings > Update Repo)";
        Gfx.textScaled(g, f, "GitHub: " + repoLine, x + 2, y + 16, 0.72f, configured ? Gfx.DIM : Gfx.WARN);
        String tokenLine = (PvpConfig.I.updateToken == null || PvpConfig.I.updateToken.isBlank())
                ? "Token: not set (only needed for a private repo)"
                : "Token: ******** set";
        Gfx.textScaled(g, f, tokenLine, x + 2, y + 29, 0.65f, Gfx.DIM);

        boolean busy = UpdateChecker.busy();
        int[] c = checkRect(), i = installRect();
        boolean ch = interactive && Gfx.in(mx, my, c[0], c[1], c[2], c[3]);
        boolean ih = interactive && Gfx.in(mx, my, i[0], i[1], i[2], i[3]);
        button(g, f, c, "checking".equals(UpdateChecker.state) ? "Checking..." : "Check for Updates", ch, Gfx.ACCENT, !busy);
        button(g, f, i, "downloading".equals(UpdateChecker.state) ? "Downloading..." : "Install Update", ih, Gfx.GOOD,
                !busy && UpdateChecker.updateReady());

        // status
        int sy = y + 72;
        int dot = "error".equals(UpdateChecker.state) ? Gfx.BAD
                : "done".equals(UpdateChecker.state) ? Gfx.GOOD
                : "idle".equals(UpdateChecker.state) ? Gfx.DIM : Gfx.WARN;
        Gfx.rrect(g, x + 2, sy + 3, 5, 5, 2, dot);
        int maxW = w - 20;
        List<String> lines = wrap(f, UpdateChecker.message == null ? "" : UpdateChecker.message, maxW);
        for (int k = 0; k < lines.size() && k < 4; k++) {
            Gfx.textScaled(g, f, lines.get(k), x + 13, sy + k * 11, 0.8f, Gfx.TEXT);
        }

        // download progress
        if ("downloading".equals(UpdateChecker.state)) {
            int py = sy + 48;
            Gfx.rrect(g, x + 2, py, w - 8, 6, 3, Gfx.TRACK);
            int fw = Math.round((w - 8) * Gfx.clamp(UpdateChecker.progress, 0f, 1f));
            if (fw > 0) Gfx.rrect(g, x + 2, py, fw, 6, 3, Gfx.ACCENT);
        }

        // help text
        int hy = sy + ("downloading".equals(UpdateChecker.state) ? 62 : 50);
        String[] help = {
                "1. Settings > Update Repo: type owner/repo and press Enter",
                "2. Private repo: paste a GitHub Token there too (repo read access)",
                "3. Publish a release with the built .jar as an asset",
                "Install writes the jar into mods/ and removes the old version.",
                "Restart Minecraft after installing to load the new version."
        };
        for (int k = 0; k < help.length && hy + k * 11 < y + h - 4; k++) {
            Gfx.textScaled(g, f, help[k], x + 2, hy + k * 11, 0.66f, Gfx.DIM);
        }
    }

    public boolean click(double mx, double my, int button) {
        if (button != 0) return false;
        int[] c = checkRect(), i = installRect();
        if (Gfx.in(mx, my, c[0], c[1], c[2], c[3])) {
            UpdateChecker.check();
            toast.accept(UpdateChecker.message);
            return true;
        }
        if (Gfx.in(mx, my, i[0], i[1], i[2], i[3])) {
            UpdateChecker.install();
            toast.accept(UpdateChecker.message);
            return true;
        }
        return false;
    }

    public boolean scroll(double dy) { return false; }

    /** Called when the tab is opened: quietly check once an hour if a repo is set. */
    public void invalidate() {
        if (!UpdateChecker.configured() || UpdateChecker.busy()) return;
        if (PvpConfig.I.lastUpdateCheck == 0L
                || System.currentTimeMillis() - PvpConfig.I.lastUpdateCheck > 3_600_000L) {
            UpdateChecker.check();
        }
    }
}
