package com.example.crystalpvp.ui;

import com.example.crystalpvp.PvpConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Right side panel: live 3D model of the player with armor (drag to rotate) and armor info on hover.
 * The 3D part is skipped in Performance Mode (or when switched off in Settings); the armor slots still work.
 */
public final class PlayerModelPanel {
    private float yaw = 25f;
    private boolean dragging = false;
    private int bx, by, bw, bh; // model box
    private float slotHover[] = new float[4];

    public boolean uses3d() {
        if (!PvpConfig.I.show3dModel) return false;
        if (PvpConfig.I.performanceMode && PvpConfig.I.hideModelInPerf) return false;
        return true;
    }

    public void render(GuiGraphics g, Font font, int x, int y, int w, int h, int mx, int my, float dt, boolean interactive, float pulse) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Gfx.rrectBordered(g, x, y, w, h, 8, Gfx.CARD, Gfx.BORDER);
        Gfx.text(g, font, "Inspector", x + 8, y + 6, Gfx.TEXT);

        bx = x + 30; by = y + 20; bw = w - 34; bh = h - 44;
        if (player == null) {
            Gfx.textScaled(g, font, "Join a world to inspect", x + 8, y + 40, 0.8f, Gfx.DIM);
            return;
        }

        // armor slot column
        int hoveredSlot = -1;
        for (int i = 0; i < 4; i++) {
            int sx = x + 6, sy = y + 22 + i * 24;
            boolean hov = interactive && Gfx.in(mx, my, sx, sy, 20, 20);
            slotHover[i] = Gfx.approach(slotHover[i], hov ? 1f : 0f, dt, 14f);
            Gfx.glow(g, sx, sy, 20, 20, 4, Gfx.ACCENT, slotHover[i]);
            Gfx.rrectBordered(g, sx, sy, 20, 20, 4, Gfx.mix(Gfx.TRACK, Gfx.CARD_HOVER, slotHover[i]), Gfx.mix(Gfx.BORDER, Gfx.ACCENT, slotHover[i]));
            ItemStack st = player.getItemBySlot(ArmorInfo.SLOTS[i]);
            if (!st.isEmpty()) g.renderItem(st, sx + 2, sy + 2);
            if (hov) hoveredSlot = i;
        }

        if (uses3d()) {
            if (interactive && Gfx.in(mx, my, bx, by, bw, bh)) {
                // map the cursor onto head / chest / legs / feet of the model
                float scale = bh * 0.42f * (PvpConfig.I.modelScale / 100f);
                float cx = bx + bw / 2f, cy = by + bh / 2f;
                float top = cy - 0.9f * scale, height = 1.8f * scale;
                if (Math.abs(mx - cx) < 0.42f * scale && my >= top && my <= top + height) {
                    float f = (my - top) / height;
                    hoveredSlot = f < 0.25f ? 0 : f < 0.625f ? 1 : f < 0.875f ? 2 : 3;
                }
            }
            drawModel(g, player, mx, my);
            Gfx.textScaled(g, font, "Drag to rotate", x + 30, y + h - 14, 0.7f, Gfx.DIM);
        } else {
            Gfx.textScaled(g, font, "3D preview disabled", x + 30, y + 40, 0.8f, Gfx.DIM);
            Gfx.textScaled(g, font, "(Settings > 3D Player Model)", x + 30, y + 52, 0.7f, Gfx.DIM);
        }

        // totals
        int armor = player.getArmorValue();
        int epf = 0;
        for (int i = 0; i < 4; i++) epf += ArmorInfo.of(player.getItemBySlot(ArmorInfo.SLOTS[i]), ArmorInfo.SLOTS[i]).explosionEpf();
        Gfx.textScaled(g, font, "Armor " + armor + "/20   EPF " + Math.min(20, epf) + "/20",
                x + 8, y + h - 24, 0.72f, Gfx.TEXT);

        if (hoveredSlot >= 0) {
            ArmorInfo info = ArmorInfo.of(player.getItemBySlot(ArmorInfo.SLOTS[hoveredSlot]), ArmorInfo.SLOTS[hoveredSlot]);
            drawWindow(g, font, info.lines(ArmorInfo.NAMES[hoveredSlot]), mx, my);
        }
    }

    private void drawModel(GuiGraphics g, LivingEntity entity, int mx, int my) {
        drawModelAt(g, entity, bx, by, bw, bh, PvpConfig.I.modelScale, yaw);
    }

    /** Shared player renderer used by the original in-panel inspector. */
    public static void drawModelAt(GuiGraphics g, LivingEntity entity, int x, int y, int w, int h,
                                   int scalePercent, float yaw) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<? super LivingEntity, ?> renderer = dispatcher.getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, 1.0F);
        state.lightCoords = 15728880;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState ls) {
            ls.bodyRot = 180.0F + yaw;
            ls.yRot = 0.0F;
            ls.xRot = 0.0F;
            ls.boundingBoxWidth = ls.boundingBoxWidth / ls.scale;
            ls.boundingBoxHeight = ls.boundingBoxHeight / ls.scale;
            ls.scale = 1.0F;
        }
        Vector3f translation = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F + 0.0625F, 0.0F);
        Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI);
        g.submitEntityRenderState(state, h * 0.42f * (scalePercent / 100f), translation, rot, null,
                x, y, x + w, y + h);
    }

    /** Custom info window (drawn above the 3D model). */
    private void drawWindow(GuiGraphics g, Font font, List<Object[]> lines, int mx, int my) {
        int w = 0;
        for (Object[] l : lines) w = Math.max(w, font.width((String) l[0]));
        w += 16;
        int h = lines.size() * 11 + 12;
        int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int sh = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        int x = mx - w - 10;                  // open to the left: the panel sits on the right edge
        if (x < 4) x = Math.min(sw - w - 4, mx + 12);
        int y = Math.max(4, Math.min(sh - h - 4, my - 10));
        g.nextStratum();
        Gfx.glow(g, x, y, w, h, 6, Gfx.ACCENT, 0.8f);
        Gfx.rrectBordered(g, x, y, w, h, 6, 0xF0080B0B, Gfx.ACCENT);
        int ty = y + 6;
        for (Object[] l : lines) {
            String s = (String) l[0];
            if (!s.isEmpty()) Gfx.text(g, font, s, x + 8, ty, (Integer) l[1]);
            ty += 11;
        }
    }

    public boolean mouseClicked(double mx, double my) {
        if (uses3d() && Gfx.in(mx, my, bx, by, bw, bh)) { dragging = true; return true; }
        return false;
    }
    public boolean mouseDragged(double dx) { if (dragging) { yaw += (float) dx * 1.6f; return true; } return false; }
    public boolean mouseReleased() { boolean d = dragging; dragging = false; return d; }
}
