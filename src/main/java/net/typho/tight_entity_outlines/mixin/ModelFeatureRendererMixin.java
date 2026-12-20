package net.typho.tight_entity_outlines.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.util.ARGB;
import net.typho.tight_entity_outlines.TransformedCube;
import net.typho.tight_entity_outlines.ext.ModelSubmitExt;
import net.typho.tight_entity_outlines.ext.ReloadableTextureExt;
import org.joml.*;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

@Mixin(ModelFeatureRenderer.class)
public class ModelFeatureRendererMixin {
    @Shadow
    @Final
    private PoseStack poseStack;

    @Unique
    private Vector3f tight_entity_outlines$interpolate(ModelPart.Polygon polygon, float x, float y) {
        ModelPart.Vertex topLeft = polygon.vertices()[1];
        ModelPart.Vertex topRight = polygon.vertices()[0];
        ModelPart.Vertex bottomLeft = polygon.vertices()[2];
        ModelPart.Vertex bottomRight = polygon.vertices()[3];

        float topX = topLeft.x() + (topRight.x() - topLeft.x()) * x;
        float topY = topLeft.y() + (topRight.y() - topLeft.y()) * x;
        float topZ = topLeft.z() + (topRight.z() - topLeft.z()) * x;

        float botX = bottomLeft.x() + (bottomRight.x() - bottomLeft.x()) * x;
        float botY = bottomLeft.y() + (bottomRight.y() - bottomLeft.y()) * x;
        float botZ = bottomLeft.z() + (bottomRight.z() - bottomLeft.z()) * x;

        return new Vector3f(
                topX + (botX - topX) * y,
                topY + (botY - topY) * y,
                topZ + (botZ - topZ) * y
        );
    }

    @Unique
    private void tight_entity_outlines$line(
            VertexConsumer buffer,
            ModelPart.Polygon polygon,
            float x0,
            float y0,
            float x1,
            float y1,
            int color,
            float width
    ) {
        buffer.addVertex(tight_entity_outlines$interpolate(polygon, x0, y0))
                .setColor(color)
                .setNormal(polygon.normal().x(), polygon.normal().y(), polygon.normal().z())
                .setLineWidth(width);
        buffer.addVertex(tight_entity_outlines$interpolate(polygon, x1, y1))
                .setColor(color)
                .setNormal(polygon.normal().x(), polygon.normal().y(), polygon.normal().z())
                .setLineWidth(width);
    }

    @Unique
    private int tight_entity_outlines$getPixelAlpha(NativeImage texture, int minU, int maxU, int minV, int maxV, int u, int v) {
        if (u < minU || u >= maxU || v < minV || v >= maxV) {
            return 0;
        }

        return MemoryUtil.memGetInt(texture.getPointer() + (u + (long) v * texture.getWidth()) * 4) >>> 24;
    }

    @Unique
    private void tight_entity_outlines$collectFaces(ModelPart part, PoseStack poseStack, NativeImage texture, Consumer<List<TransformedCube.Polygon>> out) {
        var accessor = (ModelPartAccessor) (Object) part;

        if (part.visible) {
            poseStack.pushPose();
            part.translateAndRotate(poseStack);

            if (!part.skipDraw) {
                accessor.tight_entity_outlines$cubes().forEach(cube -> {
                    out.accept(Arrays.stream(cube.polygons).map(polygon -> {
                        var transformed = new ModelPart.Polygon(
                                Arrays.stream(polygon.vertices())
                                        .map(vertex -> {
                                            var pos = poseStack.last().pose().transform(new Vector4f(vertex.worldX(), vertex.worldY(), vertex.worldZ(), 1));
                                            return new ModelPart.Vertex(pos.x, pos.y, pos.z, vertex.u(), vertex.v());
                                        })
                                        .toArray(ModelPart.Vertex[]::new),
                                poseStack.last().transformNormal(polygon.normal(), new Vector3f())
                        );
                        return new TransformedCube.Polygon(texture, transformed);
                    }).toList());
                });
            }

            accessor.tight_entity_outlines$children().values().forEach(child -> tight_entity_outlines$collectFaces(child, poseStack, texture, out));
            poseStack.popPose();
        }
    }

    @Unique
    private void tight_entity_outlines$renderPartOutline(List<TransformedCube> cubes, VertexConsumer buffer, int color, float width) {
        for (TransformedCube cube : cubes) {
            for (TransformedCube.Polygon face : cube.faces()) {
                float x = 0f;
                float xInc = 1f / face.width;
                float yInc = 1f / face.height;

                for (int u = 1; u <= face.width; u++, x += xInc) {
                    float y = 0f;

                    for (int v = 1; v <= face.height; v++, y += yInc) {
                        if (face.getAlpha(u, v) > 0) {
                            if (face.getAlpha(u, v - 1) == 0) {
                                tight_entity_outlines$line(buffer, face.polygon, x, y, x + xInc, y, color, width);
                            }

                            if (face.getAlpha(u, v + 1) == 0) {
                                tight_entity_outlines$line(buffer, face.polygon, x, y + yInc, x + xInc, y + yInc, color, width);
                            }

                            if (face.getAlpha(u - 1, v) == 0) {
                                tight_entity_outlines$line(buffer, face.polygon, x, y, x, y + yInc, color, width);
                            }

                            if (face.getAlpha(u + 1, v) == 0) {
                                tight_entity_outlines$line(buffer, face.polygon, x + xInc, y, x + xInc, y + yInc, color, width);
                            }
                        }
                    }
                }
            }
        }
    }

    @Unique
    private <S> void tight_entity_outlines$renderOutline(SubmitNodeStorage.ModelSubmit<S> submit, RenderType renderType, MultiBufferSource.BufferSource bufferSource) {
        var textures = ((RenderSetupAccessor) (Object) ((RenderTypeAccessor) renderType).tight_entity_outlines$state()).tight_entity_outlines$textures();
        AbstractTexture texture = null;

        if (textures.size() == 1) {
            texture = Minecraft.getInstance().getTextureManager().getTexture(textures.values().iterator().next().location());
        } else if (textures.containsKey("Sampler0")) {
            texture = Minecraft.getInstance().getTextureManager().getTexture(textures.get("Sampler0").location());
        }

        NativeImage contents = null;

        if (texture instanceof ReloadableTextureExt reloadable) {
            contents = reloadable.tight_entity_outlines$contents();
        }

        if (contents == null) {
            return;
        }

        boolean highContrast = Minecraft.getInstance().options.highContrastBlockOutline().get();
        poseStack.pushPose();
        poseStack.last().set(submit.pose());
        Model<? super S> model = submit.model();
        model.setupAnim(submit.state());

        List<TransformedCube> cubes = new ArrayList<>();
        tight_entity_outlines$collectFaces(model.root(), poseStack, contents, polygons -> cubes.add(new TransformedCube(polygons)));

        for (TransformedCube cube : cubes) {
            for (TransformedCube.Polygon face : cube.faces()) {
                float xInc = 1f / face.width;
                float halfXInc = xInc * 0.5f;
                float yInc = 1f / face.height;
                float halfYInc = yInc * 0.5f;

                float x = -halfXInc;

                for (int u = 0; u < face.alphaWidth; u++, x += xInc) {
                    float y = -halfYInc;

                    for (int v = 0; v < face.alphaHeight; v++, y += yInc) {
                        face.setAlpha(u, v, (byte) tight_entity_outlines$getPixelAlpha(contents, face.minU, face.maxU, face.minV, face.maxV, u - 1 + face.minU, v - 1 + face.minV));
                    }
                }
            }
        }

        if (highContrast) {
            VertexConsumer buffer = bufferSource.getBuffer(RenderTypes.secondaryBlockOutline());
            tight_entity_outlines$renderPartOutline(cubes, buffer, 0xFF000000, 7);
            bufferSource.endLastBatch();
        }

        VertexConsumer buffer = bufferSource.getBuffer(RenderTypes.lines());
        int outlineColor = highContrast ? -11010079 : ARGB.black(102);
        tight_entity_outlines$renderPartOutline(cubes, buffer, outlineColor, Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth);
        bufferSource.endLastBatch();

        poseStack.popPose();
    }

    @Inject(
            method = "renderTranslucent",
            at = @At("HEAD")
    )
    private void renderSolidOutline(
            SubmitNodeCollection nodeCollection,
            MultiBufferSource.BufferSource bufferSource,
            OutlineBufferSource outlineBufferSource,
            MultiBufferSource.BufferSource crumblingBufferSource,
            CallbackInfo ci
    ) {
        ((ModelFeatureRendererStorageAccessor) nodeCollection.getModelSubmits()).tight_entity_shadows$solidModelSubmits().forEach((renderType, submits) -> submits.forEach(submit -> {
            if (((ModelSubmitExt) (Object) submit).tight_entity_outlines$selected()) {
                tight_entity_outlines$renderOutline(submit, renderType, bufferSource);
            }
        }));
    }

    @Inject(
            method = "renderTranslucents",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer;renderModel(Lnet/minecraft/client/renderer/SubmitNodeStorage$ModelSubmit;Lnet/minecraft/client/renderer/rendertype/RenderType;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/renderer/OutlineBufferSource;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void renderTranslucentOutline(
            MultiBufferSource.BufferSource bufferSource,
            OutlineBufferSource outlineBufferSource,
            List<SubmitNodeStorage.TranslucentModelSubmit<?>> submits,
            MultiBufferSource.BufferSource crumblingBufferSource,
            CallbackInfo ci,
            @Local SubmitNodeStorage.TranslucentModelSubmit<?> submit
    ) {
        if (((ModelSubmitExt) (Object) submit.modelSubmit()).tight_entity_outlines$selected()) {
            tight_entity_outlines$renderOutline(submit.modelSubmit(), submit.renderType(), bufferSource);
        }
    }
}
