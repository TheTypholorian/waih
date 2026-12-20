package net.typho.waih.mixin;

import net.minecraft.client.renderer.SubmitNodeStorage;
import net.typho.waih.ext.ModelSubmitExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SubmitNodeStorage.ModelSubmit.class)
public class ModelSubmitMixin implements ModelSubmitExt {
    @Unique
    private boolean waih$selected = false;

    @Override
    public boolean waih$selected() {
        return waih$selected;
    }

    @Override
    public void waih$selected(boolean selected) {
        waih$selected = selected;
    }
}
