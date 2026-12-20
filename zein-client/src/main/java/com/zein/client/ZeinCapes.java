package com.zein.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

public class ZeinCapes {
    private static final Map<String, Identifier> REGISTERED = new HashMap<>();

    public static Identifier getActiveCapeId() {
        if ("none".equalsIgnoreCase(ZeinConfig.capeStyle)) return null;
        return REGISTERED.computeIfAbsent(ZeinConfig.capeStyle, ZeinCapes::createCapeTexture);
    }

    private static int abgr(int a, int r, int g, int b) {
        return (a << 24) | (b << 16) | (g << 8) | r;
    }

    private static Identifier createCapeTexture(String style) {
        NativeImage img = new NativeImage(64, 32, false);
        int bg = abgr(255, 11, 18, 30);
        int border = switch (style) {
            case "emerald" -> abgr(255, 16, 185, 129);
            case "obsidian" -> abgr(255, 148, 163, 184);
            default -> abgr(255, 6, 182, 212);
        };
        int accent = switch (style) {
            case "emerald" -> abgr(255, 52, 211, 153);
            case "obsidian" -> abgr(255, 56, 189, 248);
            default -> abgr(255, 16, 185, 129);
        };

        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) img.setColor(x, y, bg);
        }
        // Cape front face (1..10, 1..16)
        for (int y = 1; y <= 16; y++) {
            img.setColor(1, y, border); img.setColor(10, y, border);
        }
        for (int x = 1; x <= 10; x++) {
            img.setColor(x, 1, border); img.setColor(x, 16, border);
        }
        // Pixel "Z" emblem on cape
        for (int x = 3; x <= 8; x++) {
            img.setColor(x, 5, accent);
            img.setColor(x, 12, accent);
        }
        for (int i = 0; i <= 5; i++) {
            img.setColor(8 - i, 6 + i, accent);
        }

        Identifier id = Identifier.of("zein-client", "cape_" + style);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
        return id;
    }
}
