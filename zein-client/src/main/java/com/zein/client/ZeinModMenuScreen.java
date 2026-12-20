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
        int y = 58;
        int col1 = cx - 155;
        int col2 = cx + 5;

        addDrawableChild(ButtonWidget.builder(Text.literal(label("FPS Counter", ZeinConfig.fps)), b -> {
            ZeinConfig.fps = !ZeinConfig.fps; b.setMessage(Text.literal(label("FPS Counter", ZeinConfig.fps)));
        }).dimensions(col1, y, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("Coordinates", ZeinConfig.xyz)), b -> {
            ZeinConfig.xyz = !ZeinConfig.xyz; b.setMessage(Text.literal(label("Coordinates", ZeinConfig.xyz)));
        }).dimensions(col2, y, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("Server & Ping", ZeinConfig.ping)), b -> {
            ZeinConfig.ping = !ZeinConfig.ping; b.setMessage(Text.literal(label("Server & Ping", ZeinConfig.ping)));
        }).dimensions(col1, y + 28, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("ToggleSprint", ZeinConfig.sprint)), b -> {
            ZeinConfig.sprint = !ZeinConfig.sprint; b.setMessage(Text.literal(label("ToggleSprint", ZeinConfig.sprint)));
        }).dimensions(col2, y + 28, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("Keystrokes", ZeinConfig.keystrokes)), b -> {
            ZeinConfig.keystrokes = !ZeinConfig.keystrokes; b.setMessage(Text.literal(label("Keystrokes", ZeinConfig.keystrokes)));
        }).dimensions(col1, y + 56, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal(label("Fullbright", ZeinConfig.fullbright)), b -> {
            ZeinConfig.fullbright = !ZeinConfig.fullbright; b.setMessage(Text.literal(label("Fullbright", ZeinConfig.fullbright)));
        }).dimensions(col2, y + 56, 150, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§bHUD Editor"), b ->
                client.setScreen(new ZeinHudEditorScreen(this))
        ).dimensions(col1, y + 98, 98, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Reset HUD"), b ->
                ZeinConfig.resetLayout()
        ).dimensions(col1 + 104, y + 98, 98, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("§aSave & Close"), b -> {
            ZeinConfig.save();
            client.setScreen(parent);
        }).dimensions(col1 + 208, y + 98, 102, 22).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xCC070B12);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§b§lZEIN MOD MENU"), this.width / 2, 26, 0xFFFFFF);
    }
}
