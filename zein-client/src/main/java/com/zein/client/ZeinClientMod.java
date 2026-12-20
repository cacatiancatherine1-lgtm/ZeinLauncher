package com.zein.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

public class ZeinClientMod implements ClientModInitializer {
    private static KeyBinding menuKey;
    private static KeyBinding zoomKey;
    private static int savedFov = 70;
    private static boolean zooming = false;

    private static final Deque<Long> leftClicks = new ArrayDeque<>();
    private static final Deque<Long> rightClicks = new ArrayDeque<>();

    public static void recordLeftClick() { leftClicks.addLast(System.currentTimeMillis()); }
    public static void recordRightClick() { rightClicks.addLast(System.currentTimeMillis()); }

    private static int countRecent(Deque<Long> q) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 1000L) q.removeFirst();
        return q.size();
    }

    @Override
    public void onInitializeClient() {
        ZeinConfig.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Zein Mod Menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Zein Client"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Zein Zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "Zein Client"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) client.setScreen(new ZeinModMenuScreen(client.currentScreen));
            if (client.player != null && ZeinConfig.sprint && client.options.forwardKey.isPressed() && !client.player.isSneaking()) {
                client.player.setSprinting(true);
            }
            if (ZeinConfig.fullbright) client.options.getGamma().setValue(1.0);
            if (zoomKey.isPressed() && !zooming) {
                savedFov = client.options.getFov().getValue();
                client.options.getFov().setValue(30);
                zooming = true;
            } else if (!zoomKey.isPressed() && zooming) {
                client.options.getFov().setValue(savedFov);
                zooming = false;
            }
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> renderHud(ctx));
    }

    private static void pill(DrawContext ctx, MinecraftClient mc, String text, float xp, float yp) {
        int x = (int) (xp * mc.getWindow().getScaledWidth());
        int y = (int) (yp * mc.getWindow().getScaledHeight());
        int tw = mc.textRenderer.getWidth(text) + 10;
        ctx.fill(x, y, x + tw, y + 14, 0x880B111C);
        ctx.drawTextWithShadow(mc.textRenderer, Text.literal(text), x + 5, y + 3, 0xFFFFFF);
    }

    private static void renderHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        if (ZeinConfig.fps) pill(ctx, mc, "§bFPS §f" + mc.getCurrentFps(), ZeinConfig.fpsX, ZeinConfig.fpsY);
        if (ZeinConfig.cps) pill(ctx, mc, "§bCPS §f" + countRecent(leftClicks) + " | " + countRecent(rightClicks), ZeinConfig.cpsX, ZeinConfig.cpsY);
        if (ZeinConfig.xyz) pill(ctx, mc, String.format("§bXYZ §f%d %d %d", (int) mc.player.getX(), (int) mc.player.getY(), (int) mc.player.getZ()), ZeinConfig.xyzX, ZeinConfig.xyzY);
        if (ZeinConfig.ping) {
            String srv = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "Singleplayer";
            pill(ctx, mc, "§a● §f" + srv, ZeinConfig.pingX, ZeinConfig.pingY);
        }
        if (ZeinConfig.sprint) pill(ctx, mc, "§bSPRINT " + (mc.player.isSprinting() ? "§aON" : "§7OFF"), ZeinConfig.sprintX, ZeinConfig.sprintY);

        if (ZeinConfig.armor) {
            int ax = (int) (ZeinConfig.armorX * mc.getWindow().getScaledWidth());
            int ay = (int) (ZeinConfig.armorY * mc.getWindow().getScaledHeight());
            int offset = 0;
            for (int i = 3; i >= 0; i--) {
                ItemStack st = mc.player.getInventory().armor.get(i);
                if (!st.isEmpty()) {
                    ctx.drawItem(st, ax + offset, ay);
                    offset += 18;
                }
            }
        }

        if (ZeinConfig.keystrokes) {
            int kx = (int) (ZeinConfig.keysX * mc.getWindow().getScaledWidth());
            int ky = (int) (ZeinConfig.keysY * mc.getWindow().getScaledHeight());
            drawKey(ctx, mc, "W", kx + 18, ky, mc.options.forwardKey.isPressed());
            drawKey(ctx, mc, "A", kx, ky + 18, mc.options.leftKey.isPressed());
            drawKey(ctx, mc, "S", kx + 18, ky + 18, mc.options.backKey.isPressed());
            drawKey(ctx, mc, "D", kx + 36, ky + 18, mc.options.rightKey.isPressed());
        }
    }

    private static void drawKey(DrawContext ctx, MinecraftClient mc, String k, int x, int y, boolean pressed) {
        ctx.fill(x, y, x + 16, y + 16, pressed ? 0xCC06B6D4 : 0x880B111C);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, Text.literal(k), x + 8, y + 4, 0xFFFFFF);
    }
}
