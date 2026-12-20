package net.typho.tight_entity_outlines;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

import java.util.List;

public record TransformedCube(
        AABB bounds,
        List<Polygon> faces
) {
    public TransformedCube(
            List<Polygon> faces
    ) {
        this(computeBounds(faces), faces);
    }

    public static AABB computeBounds(List<Polygon> faces) {
        var box = new AABB.Builder();
        var temp = new Vector3f();

        for (Polygon face : faces) {
            for (ModelPart.Vertex vertex : face.polygon.vertices()) {
                temp.set(vertex.x(), vertex.y(), vertex.z());
                box.include(temp);
            }
        }

        return box.build();
    }

    public static class Polygon {
        public final ModelPart.Polygon polygon;
        public final int minU, maxU, minV, maxV, width, height, alphaWidth, alphaHeight;
        public final byte[] alpha;

        public Polygon(NativeImage texture, ModelPart.Polygon polygon) {
            this.polygon = polygon;

            int u0 = (int) (polygon.vertices()[1].u() * texture.getWidth());
            int u1 = (int) (polygon.vertices()[0].u() * texture.getWidth());
            int v0 = (int) (polygon.vertices()[0].v() * texture.getHeight());
            int v1 = (int) (polygon.vertices()[2].v() * texture.getHeight());

            minU = Math.min(u0, u1);
            maxU = Math.max(u0, u1);
            minV = Math.min(v0, v1);
            maxV = Math.max(v0, v1);

            width = maxU - minU;
            height = maxV - minV;
            alphaWidth = width + 2;
            alphaHeight = height + 2;
            alpha = new byte[alphaWidth * alphaHeight];
        }

        public int getAlpha(int u, int v) {
            return alpha[u + v * alphaWidth] & 0xFF;
        }

        public void setAlpha(int u, int v, int value) {
            alpha[u + v * alphaWidth] = (byte) value;
        }
    }
}
