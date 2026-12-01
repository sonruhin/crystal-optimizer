package com.example.crystalpvp;

import com.example.crystalpvp.ui.ModMenuScreen;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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

    private static KeyMapping openMenu, kExplosion, kArrange;
    private long lastAutoCheck = 0L;

    public static KeyMapping menuKey() { return openMenu; }

    @Override
    public void onInitializeClient() {
        PvpConfig.load();

        // Own category + normal KeyMappings: both keys are rebindable in Options > Controls > Key Binds.
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("crystalpvp", "main"));
        openMenu   = key("key.crystalpvp.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, cat);
        kExplosion = key("key.crystalpvp.explosion", GLFW.GLFW_KEY_UNKNOWN, cat);
        kArrange   = key("key.crystalpvp.arrange", GLFW.GLFW_KEY_UNKNOWN, cat);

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

    private void onTick(Minecraft mc) {
        explosionParticlesThisTick = 0;
        explosionSoundsThisTick = 0;
        SpeedLogic.clientTicks++;
        InventoryManager.tick(mc);
        while (kArrange.consumeClick()) InventoryManager.arrangeNow(mc);

        while (openMenu.consumeClick()) {
            if (!(mc.screen instanceof ModMenuScreen)) mc.setScreen(new ModMenuScreen(mc.screen));
        }
        while (kExplosion.consumeClick()) {
            PvpConfig.I.explosionOptimizer = !PvpConfig.I.explosionOptimizer;
            PvpConfig.save();
            if (mc.player != null) mc.player.displayClientMessage(
                Component.literal("[Crystal Optimizer] Explosion Optimizer: " + (PvpConfig.I.explosionOptimizer ? "ON" : "OFF")), true);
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
