package net.typho.tight_entity_outlines.mixin;

import net.minecraft.client.renderer.SubmitNodeStorage;
import net.typho.tight_entity_outlines.ext.ModelSubmitExt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SubmitNodeStorage.ModelSubmit.class)
public class ModelSubmitMixin implements ModelSubmitExt {
    @Unique
    private boolean tight_entity_outlines$selected = false;

    @Override
    public boolean tight_entity_outlines$selected() {
        return tight_entity_outlines$selected;
    }

    @Override
    public void tight_entity_outlines$selected(boolean selected) {
        tight_entity_outlines$selected = selected;
    }
}
