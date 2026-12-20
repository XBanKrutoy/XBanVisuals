package ru.xban.visuals.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.xban.visuals.Config;

@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
    @Inject(method = "renderNauseaOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void xvisuals$noNausea(DrawContext context, float nauseaStrength, CallbackInfo ci) {
        if (Config.on("Render Tweaks") && Config.flag("Render Tweaks", "Тошнота и портал")) ci.cancel();
    }

    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void xvisuals$noPortal(DrawContext context, float nauseaStrength, CallbackInfo ci) {
        if (Config.on("Render Tweaks") && Config.flag("Render Tweaks", "Тошнота и портал")) ci.cancel();
    }

    @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void xvisuals$noVignette(DrawContext context, Entity entity, CallbackInfo ci) {
        if (Config.on("Render Tweaks") && Config.flag("Render Tweaks", "Виньетка границы мира")) ci.cancel();
    }

    @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true, require = 0)
    private void xvisuals$noOverlays(DrawContext context, Identifier texture, float opacity, CallbackInfo ci) {
        if (Config.on("Render Tweaks") && Config.flag("Render Tweaks", "Тыква и ледяной снег")) {
            String path = texture.getPath();
            if (path.contains("pumpkinblur") || path.contains("powder_snow")) ci.cancel();
        }
    }
}
