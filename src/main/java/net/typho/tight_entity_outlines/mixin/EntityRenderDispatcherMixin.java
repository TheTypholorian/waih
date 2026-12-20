package net.typho.tight_entity_outlines.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.typho.tight_entity_outlines.TightEntityOutlines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @WrapOperation(
            method = "submit",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"
            )
    )
    private <S extends EntityRenderState> void submit(
            EntityRenderer<?, ? super S> instance,
            S state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera,
            Operation<Void> original
    ) {
        if (TightEntityOutlines.SELECT_SHOWN_THREAD_LOCAL.get() && state.getDataOrDefault(TightEntityOutlines.ENTITY_SELECTED_STATE, false)) {
            TightEntityOutlines.ENTITY_SELECTED_THREAD_LOCAL.set(true);
            original.call(instance, state, poseStack, submitNodeCollector, camera);
            TightEntityOutlines.ENTITY_SELECTED_THREAD_LOCAL.remove();
        } else {
            original.call(instance, state, poseStack, submitNodeCollector, camera);
        }
    }
}
