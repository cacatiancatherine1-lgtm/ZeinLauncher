package com.zein.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.text.Text;

public class ZeinTitleScreen extends Screen {

    public ZeinTitleScreen() {
        super(Text.literal("Zein Client"));
    }

    @Override
    protected void init() {
        int leftX = 36;
        int startY = this.height / 2 - 74;
        int btnW = 195;

        addDrawableChild(ButtonWidget.builder(Text.literal("Singleplayer"), b ->
                client.setScreen(new SelectWorldScreen(this))
        ).dimensions(leftX, startY, btnW, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Multiplayer"), b ->
                client.setScreen(new MultiplayerScreen(this))
        ).dimensions(leftX, startY + 26, btnW, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§b▶ Join ZeinSMP"), b -> {
            ServerInfo info = new ServerInfo("ZeinSMP", ZeinConfig.serverIp, ServerInfo.ServerType.OTHER);
            ConnectScreen.connect(this, client, ServerAddress.parse(ZeinConfig.serverIp), info, false, null);
        }).dimensions(leftX, startY + 52, btnW, 24).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Zein Mod Menu"), b ->
                client.setScreen(new ZeinModMenuScreen(this))
        ).dimensions(leftX, startY + 82, btnW, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Options..."), b ->
                client.setScreen(new OptionsScreen(this, client.options))
        ).dimensions(leftX, startY + 108, 95, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Quit Game"), b ->
                client.scheduleStop()
        ).dimensions(leftX + 100, startY + 108, 95, 22).build());

        int rightCardX = this.width - 155;
        int rightBtnY = this.height / 2 + 46;
        addDrawableChild(ButtonWidget.builder(Text.literal("HUD Editor"), b ->
                client.setScreen(new ZeinHudEditorScreen(this))
        ).dimensions(rightCardX, rightBtnY, 118, 22).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fillGradient(0, 0, this.width, this.height, 0xFF070B12, 0xFF0F2438);
        ctx.fill(0, 0, this.width, 3, 0xFF06B6D4);
        ctx.fill(0, this.height - 22, this.width, this.height, 0x9905080F);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        // Brand Header
        ctx.drawTextWithShadow(textRenderer, Text.literal("§b§lZEIN §f§lCLIENT"), 36, 28, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.literal("§7Original Custom Edition"), 36, 42, 0x94A3B8);

        // Right Profile Card + Skin Head
        int cardX = this.width - 160;
        int cardY = this.height / 2 - 70;
        ctx.fill(cardX, cardY, cardX + 128, cardY + 144, 0xAA0D131F);
        ctx.drawBorder(cardX, cardY, 128, 144, 0xFF155E75);

        SkinTextures skin = client.getSkinProvider().getSkinTextures(client.getGameProfile());
        PlayerSkinDrawer.draw(ctx, skin, cardX + 40, cardY + 18, 48);

        String user = client.getSession().getUsername();
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§f§l" + user), cardX + 64, cardY + 76, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§a● Online"), cardX + 64, cardY + 90, 0x10B981);

        // Footer
        ctx.drawTextWithShadow(textRenderer, Text.literal("Minecraft 1.21.1 | ZeinClient/Fabric (" + net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().size() + " Mods)"), 12, this.height - 15, 0x94A3B8);
    }
}
