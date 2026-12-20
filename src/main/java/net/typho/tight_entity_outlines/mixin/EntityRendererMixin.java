package net.typho.tight_entity_outlines.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.typho.tight_entity_outlines.TightEntityOutlines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void extractRenderState(T entity, S state, float partialTicks, CallbackInfo ci) {
        var hit = Minecraft.getInstance().hitResult;
        state.setData(
                TightEntityOutlines.ENTITY_SELECTED_STATE,
                hit != null && hit.getType() == HitResult.Type.ENTITY && ((EntityHitResult) hit).getEntity().equals(entity)
        );
    }
}
