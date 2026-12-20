package com.zein.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class ZeinModMenuScreen extends Screen {
    private final Screen parent;

    public ZeinModMenuScreen(Screen parent) {
        super(Text.literal("Zein Mod Menu"));
        this.parent = parent;
    }

    private String label(String name, boolean on) {
        return name + ": " + (on ? "§aON" : "§cOFF");
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = 54;
        int c1 = cx - 155;
        int c2 = cx + 5;

        addDrawableChild(ButtonWidget.builder(Text.literal(label("FPS Counter", ZeinConfig.fps)), b -> {
            ZeinConfig.fps = !ZeinConfig.fps; b.setMessage(Text.literal(label("FPS Counter", ZeinConfig.fps)));
        }).dimensions(c1, y, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("CPS Counter", ZeinConfig.cps)), b -> {
            ZeinConfig.cps = !ZeinConfig.cps; b.setMessage(Text.literal(label("CPS Counter", ZeinConfig.cps)));
        }).dimensions(c2, y, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("Coordinates", ZeinConfig.xyz)), b -> {
            ZeinConfig.xyz = !ZeinConfig.xyz; b.setMessage(Text.literal(label("Coordinates", ZeinConfig.xyz)));
        }).dimensions(c1, y + 26, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("Server & Ping", ZeinConfig.ping)), b -> {
            ZeinConfig.ping = !ZeinConfig.ping; b.setMessage(Text.literal(label("Server & Ping", ZeinConfig.ping)));
        }).dimensions(c2, y + 26, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("Armor Status", ZeinConfig.armor)), b -> {
            ZeinConfig.armor = !ZeinConfig.armor; b.setMessage(Text.literal(label("Armor Status", ZeinConfig.armor)));
        }).dimensions(c1, y + 52, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("ToggleSprint", ZeinConfig.sprint)), b -> {
            ZeinConfig.sprint = !ZeinConfig.sprint; b.setMessage(Text.literal(label("ToggleSprint", ZeinConfig.sprint)));
        }).dimensions(c2, y + 52, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("Keystrokes", ZeinConfig.keystrokes)), b -> {
            ZeinConfig.keystrokes = !ZeinConfig.keystrokes; b.setMessage(Text.literal(label("Keystrokes", ZeinConfig.keystrokes)));
        }).dimensions(c1, y + 78, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("Fullbright", ZeinConfig.fullbright)), b -> {
            ZeinConfig.fullbright = !ZeinConfig.fullbright; b.setMessage(Text.literal(label("Fullbright", ZeinConfig.fullbright)));
        }).dimensions(c2, y + 78, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§bHUD Editor"), b -> client.setScreen(new ZeinHudEditorScreen(this))).dimensions(c1, y + 112, 98, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wardrobe"), b -> client.setScreen(new ZeinWardrobeScreen(this))).dimensions(c1 + 104, y + 112, 98, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("§aSave & Close"), b -> { ZeinConfig.save(); client.setScreen(parent); }).dimensions(c1 + 208, y + 112, 102, 22).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xCC070B12);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§b§lZEIN MOD MENU"), this.width / 2, 24, 0xFFFFFF);
    }
}
