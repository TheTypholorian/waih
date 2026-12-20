package net.typho.waih.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.typho.waih.ext.ReloadableTextureExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReloadableTexture.class)
public class ReloadableTextureMixin implements ReloadableTextureExt {
    @Unique
    private NativeImage waih$contents;

    @Override
    public NativeImage waih$contents() {
        return waih$contents;
    }

    @Inject(
            method = "apply",
            at = @At("HEAD")
    )
    private void apply(TextureContents contents, CallbackInfo ci) {
        waih$contents = new NativeImage(contents.image().format(), contents.image().getWidth(), contents.image().getHeight(), false);
        waih$contents.copyFrom(contents.image());
    }
}
