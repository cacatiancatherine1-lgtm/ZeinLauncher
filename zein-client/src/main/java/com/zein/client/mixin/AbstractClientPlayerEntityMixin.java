package com.zein.client.mixin;

import com.zein.client.ZeinCapes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public class AbstractClientPlayerEntityMixin {
    @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
    private void zein$applyCustomCape(CallbackInfoReturnable<SkinTextures> cir) {
        if ((Object) this == MinecraftClient.getInstance().player) {
            Identifier cape = ZeinCapes.getActiveCapeId();
            if (cape != null) {
                SkinTextures orig = cir.getReturnValue();
                cir.setReturnValue(new SkinTextures(
                        orig.texture(), orig.textureUrl(), cape, orig.elytraTexture(), orig.model(), orig.secure()
                ));
            }
        }
    }
}
