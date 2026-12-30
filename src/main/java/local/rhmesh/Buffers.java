package local.rhmesh;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;

/** Writes whole vertices straight into the builder's own memory, and compares results away from the screen. */
final class Buffers {
    /** Integers per vertex: position (3), color, texture (2), overlay, light, normal. */
    static final int SIZE = 9;
    private static final boolean LITTLE = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;
    private static VertexFormat known;
    private static boolean toldOriginal;

    /** Another class than BufferBuilder: the hooks leave it to the original drawing method. */
    private static final class Reference extends BufferBuilder {
        Reference(int size) { super(size); }
    }

    static BufferBuilder mine, original;

    /** Empties the two test buffers. */
    static void prepare() {
        if (mine == null || !entityLayout(mine.field_179011_q)) {
            mine = new BufferBuilder(65536);
            original = new Reference(65536);
            mine.func_181668_a(7, DefaultVertexFormats.field_227849_i_);
            original.func_181668_a(7, DefaultVertexFormats.field_227849_i_);
        }
        mine.field_227824_l_ = original.field_227824_l_ = 0;
        mine.field_178997_d = original.field_178997_d = 0;
    }

    /** True when both test buffers hold exactly the same bytes. */
    static boolean same() {
        int bytes = mine.field_227824_l_;
        if (bytes != original.field_227824_l_ || mine.field_178997_d != original.field_178997_d) return false;
        for (int i = 0; i < bytes; i++) if (mine.field_179001_a.get(i) != original.field_179001_a.get(i)) return false;
        return true;
    }

    /** False when anything about the buffer is unusual. */
    static boolean ready(BufferBuilder b) {
        boolean ok = LITTLE && b.field_179010_r && !b.field_227854_a_ && b.field_181678_g == 0 && entityLayout(b.field_179011_q);
        if (!ok && !toldOriginal) {
            toldOriginal = true;
            Hook.LOG.info("Unusual buffer, drawn as usual: {}", b.field_179011_q);
        }
        return ok;
    }

    // Compared once per format object: position, color, texture, overlay, light, normal, padding.
    // The size is checked every time: shader packs can make the same format object bigger during the game.
    private static boolean entityLayout(VertexFormat f) {
        if (f == null || f.func_177338_f() != SIZE * 4) return false;
        if (f == DefaultVertexFormats.field_227849_i_ || f == known) return true;
        if (!f.func_227894_c_().equals(DefaultVertexFormats.field_227849_i_.func_227894_c_())) return false;
        known = f;
        return true;
    }

    static void write(BufferBuilder b, int[] data, int vertices) {
        int bytes = vertices * SIZE * 4;
        // Same spare room as Minecraft keeps: one more vertex.
        b.func_181670_b(bytes + SIZE * 4);
        ByteBuffer target = b.field_179001_a;
        int before = target.position();
        ((Buffer) target).position(b.field_227824_l_);
        target.asIntBuffer().put(data, 0, vertices * SIZE);
        ((Buffer) target).position(before);
        b.field_227824_l_ += bytes;
        b.field_178997_d += vertices;
    }

    private static int pack(float v) { return ((byte) (int) (v * 255f)) & 255; }

    static int color(float r, float g, float b, float a) { return pack(r) | pack(g) << 8 | pack(b) << 16 | pack(a) << 24; }

    private static int norm(float v) { return ((int) ((v < -1f ? -1f : v > 1f ? 1f : v) * 127f)) & 255; }

    static int normal(float x, float y, float z) { return norm(x) | norm(y) << 8 | norm(z) << 16; }

    private Buffers() { }
}
