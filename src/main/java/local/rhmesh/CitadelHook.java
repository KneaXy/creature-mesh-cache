package local.rhmesh;

import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.TabulaModelRenderUtils;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.math.vector.Vector3f;

/** Called by Citadel each time it is about to draw the boxes of one model part. */
public final class CitadelHook {
    private static final Set<Class<?>> CHECKED = new HashSet<>();
    private static Class<?> lastClass;
    private static boolean stopped, told;

    /** Returns the boxes Citadel still has to draw: all of them, or none when they have been drawn here. */
    public static ObjectList<TabulaModelRenderUtils.ModelBox> boxes(ObjectList<TabulaModelRenderUtils.ModelBox> list,
            AdvancedModelBox part, MatrixStack.Entry pose, IVertexBuilder b, int light, int overlay,
            float red, float green, float blue, float alpha) {
        if (stopped || b == null || b.getClass() != BufferBuilder.class || list.isEmpty()
                || !Settings.rules.allows(Creatures.current()) || !RenderSystem.isOnRenderThread()) return list;
        try {
            BufferBuilder buffer = (BufferBuilder) b;
            if (!Buffers.ready(buffer)) return list;
            check(list, part, pose, light, overlay, red, green, blue, alpha);
            Writer.draw(buffer, list, pose, light, overlay, red, green, blue, alpha);
            if (!told) {
                told = true;
                Hook.LOG.info("Direct drawing is active for Citadel models");
            }
            return ObjectLists.emptyList();
        } catch (LinkageError | RuntimeException | ReflectiveOperationException e) {
            stopped = true;
            Hook.LOG.warn("Not compatible with this version of Citadel. Its creatures are drawn as usual until the next start.", e);
            return list;
        }
    }

    /** The first time a model class is used, draw a part both ways, away from the screen, and compare every byte. */
    private static void check(ObjectList<TabulaModelRenderUtils.ModelBox> list, AdvancedModelBox part, MatrixStack.Entry pose,
            int light, int overlay, float red, float green, float blue, float alpha) throws ReflectiveOperationException {
        Object model = part.getModel();
        Class<?> type = model == null ? part.getClass() : model.getClass();
        if (type == lastClass) return;
        if (!CHECKED.contains(type)) {
            Buffers.prepare();
            Writer.draw(Buffers.mine, list, pose, light, overlay, red, green, blue, alpha);
            Method draw = AdvancedModelBox.class.getDeclaredMethod("doRender", MatrixStack.Entry.class, IVertexBuilder.class,
                    int.class, int.class, float.class, float.class, float.class, float.class);
            draw.setAccessible(true);
            draw.invoke(part, pose, Buffers.original, light, overlay, red, green, blue, alpha);
            if (!Buffers.same()) throw new IllegalStateException("Different result for " + type.getName());
            CHECKED.add(type);
        }
        lastClass = type;
    }

    private static final class Writer {
        private static final QuadWriter QUADS = new QuadWriter();

        static void draw(BufferBuilder b, ObjectList<TabulaModelRenderUtils.ModelBox> list, MatrixStack.Entry pose,
                int light, int overlay, float red, float green, float blue, float alpha) {
            QuadWriter q = QUADS;
            int vertices = 0;
            for (int i = 0, n = list.size(); i < n; i++) vertices += list.get(i).quads.length * 4;
            q.start(b, vertices, pose.func_227870_a_(), pose.func_227872_b_(), light, overlay, red, green, blue, alpha);
            for (int i = 0, n = list.size(); i < n; i++) {
                for (TabulaModelRenderUtils.TexturedQuad quad : list.get(i).quads) {
                    q.face(quad.normal, false, false, false);
                    for (int k = 0; k < 4; k++) {
                        TabulaModelRenderUtils.PositionTextureVertex v = quad.vertexPositions[k];
                        Vector3f p = v.position;
                        q.vertex(p.func_195899_a() / 16f, p.func_195900_b() / 16f, p.func_195902_c() / 16f, v.textureU, v.textureV);
                    }
                }
            }
            q.finish(b, vertices);
        }
    }

    private CitadelHook() { }
}
