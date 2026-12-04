package com.example.crystalpvp;

import com.example.crystalpvp.module.Fullbright;
import com.example.crystalpvp.module.CrosshairOverlay;
import com.example.crystalpvp.module.HudOverlay;
import com.example.crystalpvp.module.NameTagPops;
import com.example.crystalpvp.module.RefillTracker;
import com.example.crystalpvp.module.TotemAlarm;
import com.example.crystalpvp.module.TotemInspect;
import com.example.crystalpvp.module.TotemInventoryOptimizer;
import com.example.crystalpvp.module.TotemOptimizerOptOutPayload;
import com.example.crystalpvp.module.TotemStats;
import com.example.crystalpvp.module.ZoomModule;
import com.example.crystalpvp.ui.ModMenuScreen;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CrystalPvpClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("crystalpvp");

    /** Per-tick explosion budget (read by the ParticleEngine/SoundManager mixins). */
    public static int explosionParticlesThisTick = 0;
    public static int explosionSoundsThisTick = 0;

    /** Set while the menu plays a preview of a vanilla sound, so the sound hooks leave it alone. */
    public static boolean bypassSoundHooks = false;

    private static KeyMapping openMenu, kExplosion, kArrange, kZoom, kFullbright, kTotem, kHud, kInspect;
    private long lastAutoCheck = 0L;
    private boolean kbReady = false;

    public static KeyMapping menuKey() { return openMenu; }

    @Override
    public void onInitializeClient() {
        PvpConfig.load();

        // Own category + normal KeyMappings: every key is rebindable in Options > Controls > Key Binds.
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("crystalpvp", "main"));
        openMenu   = key("key.crystalpvp.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
        kExplosion = key("key.crystalpvp.explosion", GLFW.GLFW_KEY_UNKNOWN, cat);
        kArrange   = key("key.crystalpvp.arrange", GLFW.GLFW_KEY_UNKNOWN, cat);
        // --- 1.4.0 modules ---
        kZoom       = key("key.crystalpvp.zoom", GLFW.GLFW_KEY_C, cat);
        kFullbright = key("key.crystalpvp.fullbright", GLFW.GLFW_KEY_B, cat);
        kTotem      = key("key.crystalpvp.totem", GLFW.GLFW_KEY_V, cat);
        kHud        = key("key.crystalpvp.hud", GLFW.GLFW_KEY_H, cat);
        kInspect    = key("key.crystalpvp.inspect", GLFW.GLFW_KEY_I, cat);
        ZoomModule.setKey(kZoom);

        if (FabricLoader.getInstance().isModLoaded("totemoptimizer")) {
            TotemInventoryOptimizer.setExternalOptimizerPresent(true);
        } else {
            PayloadTypeRegistry.playS2C().register(TotemOptimizerOptOutPayload.TYPE, TotemOptimizerOptOutPayload.CODEC);
            ClientPlayNetworking.registerGlobalReceiver(TotemOptimizerOptOutPayload.TYPE, (payload, context) ->
                    context.client().execute(() -> TotemInventoryOptimizer.setServerOptedOut(payload.disabled())));
        }

        // HUD layer: drawn after the vanilla HUD, on top of the hotbar etc.
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("crystalpvp", "hud"), HudOverlay::render);

        ClientTickEvents.START_CLIENT_TICK.register(this::onTick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, ctx) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal("pvpopt")
                .executes(c -> { Minecraft mc = Minecraft.getInstance();
                    mc.execute(() -> mc.setScreen(new ModMenuScreen(mc.screen))); return Command.SINGLE_SUCCESS; });
            root.then(ClientCommandManager.literal("explosion").executes(c -> {
                PvpConfig.I.explosionOptimizer = !PvpConfig.I.explosionOptimizer;
                PvpConfig.save();
                c.getSource().sendFeedback(Component.literal("Explosion Optimizer: " + (PvpConfig.I.explosionOptimizer ? "ON" : "OFF")));
                return Command.SINGLE_SUCCESS;
            }));
            root.then(ClientCommandManager.literal("optimize").executes(c -> {
                for (Speed s : Speed.values()) PvpConfig.setSpeed(s, 100);
                PvpConfig.I.masterSpeeds = true;
                PvpConfig.I.explosionOptimizer = true;
                PvpConfig.save();
                c.getSource().sendFeedback(Component.literal("Optimize Mode applied: all speeds 100%, explosion optimizer ON"));
                return Command.SINGLE_SUCCESS;
            }));
            root.then(ClientCommandManager.literal("hud").executes(c -> {
                PvpConfig.I.hudEnabled = !PvpConfig.I.hudEnabled;
                PvpConfig.save();
                c.getSource().sendFeedback(Component.literal("HUD: " + (PvpConfig.I.hudEnabled ? "ON" : "OFF")));
                return Command.SINGLE_SUCCESS;
            }));
            root.then(ClientCommandManager.literal("zoom").executes(c -> {
                PvpConfig.I.zoomEnabled = !PvpConfig.I.zoomEnabled;
                PvpConfig.save();
                c.getSource().sendFeedback(Component.literal("Smooth Zoom: " + (PvpConfig.I.zoomEnabled ? "ON" : "OFF")));
                return Command.SINGLE_SUCCESS;
            }));
            root.then(ClientCommandManager.literal("fullbright").executes(c -> {
                toggleFullbright(c.getSource());
                return Command.SINGLE_SUCCESS;
            }));
            root.then(ClientCommandManager.literal("totem").executes(c -> {
                PvpConfig.I.totemAlarm = !PvpConfig.I.totemAlarm;
                PvpConfig.save();
                c.getSource().sendFeedback(Component.literal("Totem Alarm: " + (PvpConfig.I.totemAlarm ? "ON" : "OFF")));
                return Command.SINGLE_SUCCESS;
            }));
            root.then(ClientCommandManager.literal("update").executes(c -> {
                UpdateChecker.check();
                c.getSource().sendFeedback(Component.literal("[Crystal Optimizer] " + UpdateChecker.message));
                return Command.SINGLE_SUCCESS;
            }));
            dispatcher.register(root);
        });
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category cat) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, InputConstants.Type.KEYSYM, code, cat));
    }

    private static void toggleFullbright(FabricClientCommandSource src) {
        PvpConfig.I.fullbrightEnabled = !PvpConfig.I.fullbrightEnabled;
        PvpConfig.save();
        src.sendFeedback(Component.literal(Lang.s(PvpConfig.I.fullbrightEnabled ? "Fullbright ON" : "Fullbright OFF")));
    }

    private static void actionBar(Minecraft mc, String text) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("[Crystal Optimizer] " + text), true);
    }

    private void onTick(Minecraft mc) {
        explosionParticlesThisTick = 0;
        explosionSoundsThisTick = 0;
        SpeedLogic.clientTicks++;
        InventoryManager.tick(mc);
        TotemAlarm.tick(mc);
        TotemInventoryOptimizer.tick(mc);
        CrosshairOverlay.tick(mc);
        ZoomModule.tick();
        TotemStats.onClientTick();
        RefillTracker.update();
        NameTagPops.tick(mc);
        while (kArrange.consumeClick()) InventoryManager.arrangeNow(mc);
        while (kInspect.consumeClick()) {
            if (mc.player != null && (mc.player.getMainHandItem().getItem() == Items.TOTEM_OF_UNDYING
                    || mc.player.getOffhandItem().getItem() == Items.TOTEM_OF_UNDYING)) {
                TotemInspect.start(mc.player);
            }
        }

        // the keybind profile list needs the options, so it is created once the game ticks
        if (!kbReady && mc.options != null) {
            kbReady = true;
            PvpConfig.ensureKbProfiles();
        }
        Fullbright.tick(mc);

        while (openMenu.consumeClick()) {
            if (!(mc.screen instanceof ModMenuScreen)) mc.setScreen(new ModMenuScreen(mc.screen));
        }
        while (kExplosion.consumeClick()) {
            PvpConfig.I.explosionOptimizer = !PvpConfig.I.explosionOptimizer;
            PvpConfig.save();
            actionBar(mc, "Explosion Optimizer: " + (PvpConfig.I.explosionOptimizer ? "ON" : "OFF"));
        }
        while (kFullbright.consumeClick()) {
            PvpConfig.I.fullbrightEnabled = !PvpConfig.I.fullbrightEnabled;
            PvpConfig.save();
            actionBar(mc, Lang.s(PvpConfig.I.fullbrightEnabled ? "Fullbright ON" : "Fullbright OFF"));
        }
        while (kTotem.consumeClick()) {
            PvpConfig.I.totemAlarm = !PvpConfig.I.totemAlarm;
            PvpConfig.save();
            actionBar(mc, Lang.s(PvpConfig.I.totemAlarm ? "Totem Alarm ON" : "Totem Alarm OFF"));
        }
        while (kHud.consumeClick()) {
            PvpConfig.I.hudEnabled = !PvpConfig.I.hudEnabled;
            PvpConfig.save();
            actionBar(mc, Lang.s(PvpConfig.I.hudEnabled ? "HUD ON" : "HUD OFF"));
        }

        // quiet update check: at most every 6 hours, only when a repo is set
        if (UpdateChecker.configured() && !UpdateChecker.busy() && (SpeedLogic.clientTicks % 600 == 0)) {
            long now = System.currentTimeMillis();
            long last = Math.max(lastAutoCheck, PvpConfig.I.lastUpdateCheck);
            if (now - last > 6L * 60L * 60L * 1000L) {
                lastAutoCheck = now;
                UpdateChecker.check();
            }
        }
        if (UpdateChecker.freshUpdate) {
            UpdateChecker.freshUpdate = false;
            if (mc.player != null) mc.player.displayClientMessage(Component.literal(
                    "[Crystal Optimizer] Update " + UpdateChecker.latestTag + " available - menu > Updates"), false);
        }
    }
}
