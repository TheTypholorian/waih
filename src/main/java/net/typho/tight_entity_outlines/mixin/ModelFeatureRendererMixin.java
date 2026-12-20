package net.typho.tight_entity_outlines.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.datafixers.util.Pair;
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
import net.typho.tight_entity_outlines.ext.ModelSubmitExt;
import net.typho.tight_entity_outlines.ext.ReloadableTextureExt;
import org.joml.*;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.Math;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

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

        float topX = topLeft.worldX() + (topRight.worldX() - topLeft.worldX()) * x;
        float topY = topLeft.worldY() + (topRight.worldY() - topLeft.worldY()) * x;
        float topZ = topLeft.worldZ() + (topRight.worldZ() - topLeft.worldZ()) * x;

        float botX = bottomLeft.worldX() + (bottomRight.worldX() - bottomLeft.worldX()) * x;
        float botY = bottomLeft.worldY() + (bottomRight.worldY() - bottomLeft.worldY()) * x;
        float botZ = bottomLeft.worldZ() + (bottomRight.worldZ() - bottomLeft.worldZ()) * x;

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
    private int tight_entity_outlines$getPixelAlpha(NativeImage texture, int u, int v) {
        if (u < 0 || u >= texture.getWidth() || v < 0 || v >= texture.getHeight()) {
            return 0;
        }

        return ARGB.alpha(texture.getPixel(u, v));
    }

    @Unique
    private int tight_entity_outlines$getPixelAlpha(NativeImage texture, int minU, int maxU, int minV, int maxV, int u, int v) {
        if (u < minU || u >= maxU || v < minV || v >= maxV) {
            return 0;
        }

        return ARGB.alpha(texture.getPixel(u, v));
    }

    @Unique
    private static Vector2f tight_entity_outlines$samplePolygon(ModelPart.Polygon polygon, Vector3fc point) {
        Vector3f pos = new Vector3f(point);
        Vector3f origin = new Vector3f(
                polygon.vertices()[0].worldX(),
                polygon.vertices()[0].worldY(),
                polygon.vertices()[0].worldZ()
        );

        Vector3f normal = new Vector3f(polygon.normal()).normalize();
        float dist = new Vector3f(pos).sub(origin).dot(normal);

        if (Math.abs(dist) > 1e-3) {
            return null;
        }

        pos.fma(-dist, normal);

        Vector3f[] points = new Vector3f[4];

        for (int i = 0; i < 4; i++) {
            points[i] = new Vector3f(
                    polygon.vertices()[i].worldX(),
                    polygon.vertices()[i].worldY(),
                    polygon.vertices()[i].worldZ()
            );
        }

        Vector2f result = tight_entity_outlines$barycentricUV(pos, points[0], points[1], points[2], polygon.vertices()[0], polygon.vertices()[1], polygon.vertices()[2]);

        if (result != null) {
            return result;
        }

        return tight_entity_outlines$barycentricUV(pos, points[0], points[2], points[3], polygon.vertices()[0], polygon.vertices()[2], polygon.vertices()[3]);
    }

    @Unique
    private static Vector2f tight_entity_outlines$barycentricUV(
            Vector3fc point,
            Vector3fc a,
            Vector3fc b,
            Vector3fc c,
            ModelPart.Vertex uvA,
            ModelPart.Vertex uvB,
            ModelPart.Vertex uvC
    ) {
        Vector3f v0 = new Vector3f(b).sub(a);
        Vector3f v1 = new Vector3f(c).sub(a);
        Vector3f v2 = new Vector3f(point).sub(a);

        float d00 = v0.dot(v0);
        float d01 = v0.dot(v1);
        float d11 = v1.dot(v1);
        float d20 = v2.dot(v0);
        float d21 = v2.dot(v1);

        float denom = d00 * d11 - d01 * d01;

        if (Math.abs(denom) < 1e-8) {
            return null;
        }

        float v = (d11 * d20 - d01 * d21) / denom;
        float w = (d00 * d21 - d01 * d20) / denom;
        float u = 1 - v - w;

        float margin = 1e-3f;

        if (u < -margin || v < -margin || w < -margin) {
            return null;
        }

        u = Math.max(0, u);
        v = Math.max(0, v);
        w = Math.max(0, w);

        float sum = u + v + w;
        u /= sum;
        v /= sum;
        w /= sum;

        return new Vector2f(
                u * uvA.u() + v * uvB.u() + w * uvC.u(),
                u * uvA.v() + v * uvB.v() + w * uvC.v()
        );
    }

    @Unique
    private int tight_entity_outlines$checkPixelOccluded(NativeImage texture, float x, float y, Pair<ModelPart.Cube, ModelPart.Polygon> face, List<Pair<ModelPart.Cube, ModelPart.Polygon>> faces) {
        Vector3fc worldPos = tight_entity_outlines$interpolate(face.getSecond(), x, y);

        for (Pair<ModelPart.Cube, ModelPart.Polygon> face1 : faces) {
            if (face.getFirst() != face1.getFirst()) {
                var uv = tight_entity_outlines$samplePolygon(face1.getSecond(), worldPos);

                if (uv != null) {
                    return tight_entity_outlines$getPixelAlpha(texture, (int) (uv.x() * texture.getWidth()), (int) (uv.y() * texture.getHeight()));
                }
            }
        }

        return 0;
    }

    @Unique
    private int tight_entity_outlines$getPixelAlpha(NativeImage texture, int minU, int maxU, int minV, int maxV, int u, int v, float x, float y, Pair<ModelPart.Cube, ModelPart.Polygon> face, List<Pair<ModelPart.Cube, ModelPart.Polygon>> faces) {
        if (u < minU || u >= maxU || v < minV || v >= maxV) {
            return tight_entity_outlines$checkPixelOccluded(texture, x, y, face, faces);
        }

        return ARGB.alpha(texture.getPixel(u, v));
    }

    @Unique
    private void tight_entity_outlines$collectFaces(ModelPart part, PoseStack poseStack, BiConsumer<ModelPart.Cube, ModelPart.Polygon> out) {
        var accessor = (ModelPartAccessor) (Object) part;

        if (part.visible) {
            poseStack.pushPose();
            part.translateAndRotate(poseStack);

            if (!part.skipDraw) {
                accessor.tight_entity_outlines$cubes().forEach(cube -> {
                    for (ModelPart.Polygon polygon : cube.polygons) {
                        out.accept(cube, new ModelPart.Polygon(
                                Arrays.stream(polygon.vertices()).map(vertex -> {
                                    var pos = poseStack.last().pose().transform(new Vector4f(vertex.worldX(), vertex.worldY(), vertex.worldZ(), 1));
                                    return new ModelPart.Vertex(pos.x * 16f, pos.y * 16f, pos.z * 16f, vertex.u(), vertex.v());
                                }).toArray(ModelPart.Vertex[]::new),
                                poseStack.last().transformNormal(polygon.normal(), new Vector3f())
                        ));
                    }
                });
            }

            accessor.tight_entity_outlines$children().values().forEach(child -> tight_entity_outlines$collectFaces(child, poseStack, out));
            poseStack.popPose();
        }
    }

    @Unique
    private void tight_entity_outlines$renderPartOutline(List<Pair<ModelPart.Cube, ModelPart.Polygon>> faces, NativeImage texture, VertexConsumer buffer, int color, float width) {
        for (Pair<ModelPart.Cube, ModelPart.Polygon> pair : faces) {
            int minU = (int) (pair.getSecond().vertices()[1].u() * texture.getWidth());
            int maxU = (int) (pair.getSecond().vertices()[0].u() * texture.getWidth());
            int minV = (int) (pair.getSecond().vertices()[0].v() * texture.getHeight());
            int maxV = (int) (pair.getSecond().vertices()[2].v() * texture.getHeight());

            float x = 0f;
            float xInc = 1f / (maxU - minU);
            float yInc = 1f / (maxV - minV);

            for (int u = minU; u < maxU; u++, x += xInc) {
                float y = 0f;

                for (int v = minV; v < maxV; v++, y += yInc) {
                    int pixel = tight_entity_outlines$getPixelAlpha(texture, minU, maxU, minV, maxV, u, v);

                    if (pixel == 255) {
                        if (tight_entity_outlines$checkPixelOccluded(texture, x + xInc * 0.5f, y + yInc * 0.5f, pair, faces) < 255) {
                            if (tight_entity_outlines$getPixelAlpha(texture, minU, maxU, minV, maxV, u, v - 1, x + xInc * 0.5f, y + yInc * -0.5f, pair, faces) < 255) {
                                tight_entity_outlines$line(buffer, pair.getSecond(), x, y, x + xInc, y, color, width);
                            }

                            if (tight_entity_outlines$getPixelAlpha(texture, minU, maxU, minV, maxV, u, v + 1, x + xInc * 0.5f, y + yInc * 1.5f, pair, faces) < 255) {
                                tight_entity_outlines$line(buffer, pair.getSecond(), x, y + yInc, x + xInc, y + yInc, color, width);
                            }

                            if (tight_entity_outlines$getPixelAlpha(texture, minU, maxU, minV, maxV, u - 1, v, x + xInc * -0.5f, y + yInc * 0.5f, pair, faces) < 255) {
                                tight_entity_outlines$line(buffer, pair.getSecond(), x, y, x, y + yInc, color, width);
                            }

                            if (tight_entity_outlines$getPixelAlpha(texture, minU, maxU, minV, maxV, u + 1, v, x + xInc * 1.5f, y + yInc * 0.5f, pair, faces) < 255) {
                                tight_entity_outlines$line(buffer, pair.getSecond(), x + xInc, y, x + xInc, y + yInc, color, width);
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

        boolean highContrast = Minecraft.getInstance().options.highContrastBlockOutline().get();
        poseStack.pushPose();
        poseStack.last().set(submit.pose());
        Model<? super S> model = submit.model();
        model.setupAnim(submit.state());

        List<Pair<ModelPart.Cube, ModelPart.Polygon>> faces = new ArrayList<>();
        tight_entity_outlines$collectFaces(model.root(), poseStack, (cube, polygon) -> faces.add(new Pair<>(cube, polygon)));

        if (highContrast) {
            VertexConsumer buffer = bufferSource.getBuffer(RenderTypes.secondaryBlockOutline());
            tight_entity_outlines$renderPartOutline(faces, contents, buffer, 0xFF000000, 7);
            bufferSource.endLastBatch();
        }

        VertexConsumer buffer = bufferSource.getBuffer(RenderTypes.lines());
        int outlineColor = highContrast ? -11010079 : ARGB.black(102);
        tight_entity_outlines$renderPartOutline(faces, contents, buffer, outlineColor, Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth);
        bufferSource.endLastBatch();

        poseStack.popPose();
    }

    @Inject(
            method = "renderTranslucent",
            at = @At("HEAD")
    )
    private void renderTranslucent(
            SubmitNodeCollection nodeCollection,
            MultiBufferSource.BufferSource bufferSource,
            OutlineBufferSource outlineBufferSource,
            MultiBufferSource.BufferSource crumblingBufferSource,
            CallbackInfo ci
    ) {
        ((ModelFeatureRendererStorageAccessor) nodeCollection.getModelSubmits()).tight_entity_shadows$solidModelSubmits().forEach((renderType, submits) -> {
            submits.forEach(submit -> {
                if (((ModelSubmitExt) (Object) submit).tight_entity_outlines$selected()) {
                    tight_entity_outlines$renderOutline(submit, renderType, bufferSource);
                }
            });
        });
    }
}
