package com.zein.client.mixin;

import com.zein.client.ZeinClientMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void zein$trackCps(long window, int button, int action, int modifiers, CallbackInfo ci) {
        if (action == GLFW.GLFW_PRESS && MinecraftClient.getInstance().currentScreen == null) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) ZeinClientMod.recordLeftClick();
            else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) ZeinClientMod.recordRightClick();
        }
    }
}
