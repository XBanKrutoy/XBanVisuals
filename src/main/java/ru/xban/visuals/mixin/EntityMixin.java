package ru.xban.visuals.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.xban.visuals.FreeLook;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true, require = 0)
    private void xvisuals$freeLook(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        if (FreeLook.active && (Object) this == MinecraftClient.getInstance().player) {
            FreeLook.yaw += (float) cursorDeltaX * 0.15f;
            FreeLook.pitch = Math.max(-90f, Math.min(90f, FreeLook.pitch + (float) cursorDeltaY * 0.15f));
            ci.cancel();
        }
    }
}
