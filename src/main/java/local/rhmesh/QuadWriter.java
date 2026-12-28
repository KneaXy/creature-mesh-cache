package local.rhmesh;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.math.vector.Matrix3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3f;
import org.lwjgl.system.MemoryUtil;

/**
 * Writes the faces of a few boxes straight into the builder's memory. Only used on the render thread.
 * The builder only counts them at the end, so an error in the middle leaves it as it was.
 * The model is read again every time, so nothing can become outdated.
 */
final class QuadWriter {
    private static final int BYTES = Buffers.SIZE * 4;
    private long at;
    private int rgba, overlay, light, normal;
    private float a00, a01, a02, a03, a10, a11, a12, a13, a20, a21, a22, a23;
    private float n00, n01, n02, n10, n11, n12, n20, n21, n22;

    /** The number of vertices must be exact: this is where the room for them is made. */
    void start(BufferBuilder target, int vertices, Matrix4f a, Matrix3f n, int light, int overlay, float r, float g, float b, float alpha) {
        // Same spare room as Minecraft keeps: one more vertex.
        target.func_181670_b((vertices + 1) * BYTES);
        at = MemoryUtil.memAddress0(target.field_179001_a) + target.field_227824_l_;
        this.light = light;
        this.overlay = overlay;
        rgba = Buffers.color(r, g, b, alpha);
        a00 = a.field_226575_a_; a01 = a.field_226576_b_; a02 = a.field_226577_c_; a03 = a.field_226578_d_;
        a10 = a.field_226579_e_; a11 = a.field_226580_f_; a12 = a.field_226581_g_; a13 = a.field_226582_h_;
        a20 = a.field_226583_i_; a21 = a.field_226584_j_; a22 = a.field_226585_k_; a23 = a.field_226586_l_;
        n00 = n.field_226097_a_; n01 = n.field_226098_b_; n02 = n.field_226099_c_;
        n10 = n.field_226100_d_; n11 = n.field_226101_e_; n12 = n.field_226102_f_;
        n20 = n.field_226103_g_; n21 = n.field_226104_h_; n22 = n.field_226105_i_;
    }

    /** The flat arguments: turn that axis of the normal towards the positive side, as GeckoLib does for flat boxes. */
    void face(Vector3f v, boolean flatX, boolean flatY, boolean flatZ) {
        float x = v.func_195899_a(), y = v.func_195900_b(), z = v.func_195902_c();
        float nx = n00 * x + n01 * y + n02 * z, ny = n10 * x + n11 * y + n12 * z, nz = n20 * x + n21 * y + n22 * z;
        if (flatX && nx < 0) nx = -nx;
        if (flatY && ny < 0) ny = -ny;
        if (flatZ && nz < 0) nz = -nz;
        normal = Buffers.normal(nx, ny, nz);
    }

    void vertex(float x, float y, float z, float u, float v) {
        long p = at;
        MemoryUtil.memPutFloat(p, a00 * x + a01 * y + a02 * z + a03);
        MemoryUtil.memPutFloat(p + 4, a10 * x + a11 * y + a12 * z + a13);
        MemoryUtil.memPutFloat(p + 8, a20 * x + a21 * y + a22 * z + a23);
        MemoryUtil.memPutInt(p + 12, rgba);
        MemoryUtil.memPutFloat(p + 16, u);
        MemoryUtil.memPutFloat(p + 20, v);
        MemoryUtil.memPutInt(p + 24, overlay);
        MemoryUtil.memPutInt(p + 28, light);
        MemoryUtil.memPutInt(p + 32, normal);
        at = p + BYTES;
    }

    void finish(BufferBuilder b, int vertices) {
        b.field_227824_l_ += vertices * BYTES;
        b.field_178997_d += vertices;
    }
}
