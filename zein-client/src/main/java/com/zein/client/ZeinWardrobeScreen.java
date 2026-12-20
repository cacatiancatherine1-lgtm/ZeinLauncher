package com.zein.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.text.Text;

public class ZeinWardrobeScreen extends Screen {
    private final Screen parent;

    public ZeinWardrobeScreen(Screen parent) {
        super(Text.literal("Zein Wardrobe"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int lx = 44;
        int y = 64;
        addDrawableChild(ButtonWidget.builder(Text.literal("Cape: Cyan Horizon"), b -> { ZeinConfig.capeStyle = "cyan"; ZeinConfig.save(); }).dimensions(lx, y, 160, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cape: Emerald Pulse"), b -> { ZeinConfig.capeStyle = "emerald"; ZeinConfig.save(); }).dimensions(lx, y + 26, 160, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cape: Obsidian Zein"), b -> { ZeinConfig.capeStyle = "obsidian"; ZeinConfig.save(); }).dimensions(lx, y + 52, 160, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cape: None"), b -> { ZeinConfig.capeStyle = "none"; ZeinConfig.save(); }).dimensions(lx, y + 78, 160, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Badge: [ZEIN]"), b -> { ZeinConfig.badgeTag = "[ZEIN]"; ZeinConfig.save(); }).dimensions(lx + 174, y, 120, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Badge: [MVP]"), b -> { ZeinConfig.badgeTag = "[MVP]"; ZeinConfig.save(); }).dimensions(lx + 174, y + 26, 120, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Badge: [PRO]"), b -> { ZeinConfig.badgeTag = "[PRO]"; ZeinConfig.save(); }).dimensions(lx + 174, y + 52, 120, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Badge: None"), b -> { ZeinConfig.badgeTag = ""; ZeinConfig.save(); }).dimensions(lx + 174, y + 78, 120, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§aDone"), b -> {
            ZeinConfig.save();
            client.setScreen(parent);
        }).dimensions(this.width / 2 - 55, this.height - 36, 110, 22).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, this.width, this.height, 0xFF070B12, 0xFF0F2438);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§b§lZEIN WARDROBE"), this.width / 2, 22, 0xFFFFFF);

        int px = this.width - 135;
        int py = 62;
        ctx.fill(px, py, px + 100, py + 112, 0xAA0D131F);
        ctx.drawBorder(px, py, 100, 112, 0xFF06B6D4);
        SkinTextures skin = client.getSkinProvider().getSkinTextures(client.getGameProfile());
        PlayerSkinDrawer.draw(ctx, skin, px + 34, py + 14, 32);

        String tag = ZeinConfig.badgeTag.isEmpty() ? "" : "§b" + ZeinConfig.badgeTag + " §f";
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(tag + client.getSession().getUsername()), px + 50, py + 56, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§7Cape: §a" + ZeinConfig.capeStyle.toUpperCase()), px + 50, py + 72, 0x10B981);
    }
}
