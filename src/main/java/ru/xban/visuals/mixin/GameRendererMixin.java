package ru.xban.visuals.mixin;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.xban.visuals.Config;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void xvisuals$noHurtCam(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (Config.on("Render Tweaks") && Config.flag("Render Tweaks", "Тряска камеры")) ci.cancel();
    }

    @Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void xvisuals$noTotemAnimation(ItemStack floatingItem, CallbackInfo ci) {
        if (Config.on("Render Tweaks") && Config.flag("Render Tweaks", "Анимация тотема") && floatingItem.isOf(Items.TOTEM_OF_UNDYING)) {
            ci.cancel();
        }
    }
}
