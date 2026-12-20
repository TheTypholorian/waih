package net.typho.tight_entity_outlines.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.typho.tight_entity_outlines.ext.ReloadableTextureExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReloadableTexture.class)
public class ReloadableTextureMixin implements ReloadableTextureExt {
    @Unique
    private NativeImage tight_entity_outlines$contents;

    @Override
    public NativeImage tight_entity_outlines$contents() {
        return tight_entity_outlines$contents;
    }

    @Inject(
            method = "apply",
            at = @At("HEAD")
    )
    private void apply(TextureContents contents, CallbackInfo ci) {
        tight_entity_outlines$contents = new NativeImage(contents.image().format(), contents.image().getWidth(), contents.image().getHeight(), false);
        tight_entity_outlines$contents.copyFrom(contents.image());
    }
}
