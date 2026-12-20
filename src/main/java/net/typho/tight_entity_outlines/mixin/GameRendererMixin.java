package net.typho.tight_entity_outlines.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.typho.tight_entity_outlines.TightEntityOutlines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;bobHurt(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V"
            )
    )
    private void renderLevel1(
            DeltaTracker deltaTracker,
            CallbackInfo ci,
            @Local boolean renderOutline
    ) {
        TightEntityOutlines.SELECT_SHOWN_THREAD_LOCAL.set(renderOutline);
    }

    @Inject(
            method = "renderLevel",
            at = @At("TAIL")
    )
    private void renderLevel2(
            DeltaTracker deltaTracker,
            CallbackInfo ci
    ) {
        TightEntityOutlines.SELECT_SHOWN_THREAD_LOCAL.remove();
    }
}
