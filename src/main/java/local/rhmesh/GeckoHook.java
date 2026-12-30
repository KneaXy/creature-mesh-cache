package local.rhmesh;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.math.vector.Vector3f;
import software.bernie.geckolib3.geo.render.built.GeoCube;
import software.bernie.geckolib3.geo.render.built.GeoQuad;
import software.bernie.geckolib3.geo.render.built.GeoVertex;
import software.bernie.geckolib3.renderers.geo.IGeoRenderer;

/** Called by GeckoLib each time it is about to draw the faces of one cube. */
public final class GeckoHook {
    private static final GeoQuad[] NONE = {};
    private static final Map<Class<?>, Boolean> CHECKED = new IdentityHashMap<>();
    private static Class<?> lastClass;
    private static boolean lastResult, stopped, told, toldCustom, testing, elsewhere;

    /** Returns the faces GeckoLib still has to draw: all of them, or none when they have been drawn here. */
    public static GeoQuad[] quads(GeoQuad[] quads, IGeoRenderer<?> renderer, GeoCube cube, MatrixStack stack, IVertexBuilder b,
            int light, int overlay, float red, float green, float blue, float alpha) {
        if (stopped || b == null || quads == null || quads.length == 0) return quads;
        if (testing) {
            // GeckoLib has just moved to the cube: use the same position for the comparison.
            // A renderer that draws somewhere else is not compared, so it stays as it is.
            if (b == Buffers.original) Writer.draw(Buffers.mine, quads, cube, stack.func_227866_c_(), light, overlay, red, green, blue, alpha);
            else elsewhere = true;
            return quads;
        }
        if (b.getClass() != BufferBuilder.class || !Settings.rules.allows(Creatures.current())
                || !RenderSystem.isOnRenderThread()) return quads;
        try {
            BufferBuilder buffer = (BufferBuilder) b;
            if (!Buffers.ready(buffer) || !usable(renderer, cube, stack, light, overlay, red, green, blue, alpha)) return quads;
            Writer.draw(buffer, quads, cube, stack.func_227866_c_(), light, overlay, red, green, blue, alpha);
            if (!told) {
                told = true;
                Hook.LOG.info("Direct drawing is active for GeckoLib models");
            }
            return NONE;
        } catch (LinkageError | RuntimeException e) {
            stopped = true;
            Hook.LOG.warn("Not compatible with this version of GeckoLib. Its creatures are drawn as usual until the next start.", e);
            return quads;
        }
    }

    /** The first time a renderer is used, draw a cube both ways, away from the screen, and compare every byte. */
    private static boolean usable(IGeoRenderer<?> renderer, GeoCube cube, MatrixStack stack, int light, int overlay,
            float red, float green, float blue, float alpha) {
        Class<?> type = renderer.getClass();
        if (type == lastClass) return lastResult;
        Boolean result = CHECKED.get(type);
        if (result == null) {
            result = !customFaces(type);
            if (result) {
                Buffers.prepare();
                stack.func_227860_a_();
                testing = true;
                elsewhere = false;
                try {
                    renderer.renderCube(cube, stack, Buffers.original, light, overlay, red, green, blue, alpha);
                } finally {
                    testing = false;
                    stack.func_227865_b_();
                }
                result = !elsewhere && Buffers.same();
            }
            CHECKED.put(type, result);
            if (!result && !toldCustom) {
                toldCustom = true;
                Hook.LOG.info("Some GeckoLib creatures have their own way of drawing and are drawn as usual, for example {}", type.getName());
            }
        }
        lastClass = type;
        return lastResult = result;
    }

    /** Some renderers change how a face is written. Leave them alone. */
    private static boolean customFaces(Class<?> type) {
        try {
            for (Method m : type.getMethods())
                if (m.getName().equals("createVerticesOfQuad") && m.getDeclaringClass() != IGeoRenderer.class) return true;
            return false;
        } catch (LinkageError e) {
            return true; // refers to something that is not installed
        }
    }

    private static final class Writer {
        private static final QuadWriter QUADS = new QuadWriter();

        static void draw(BufferBuilder b, GeoQuad[] quads, GeoCube cube, MatrixStack.Entry pose,
                int light, int overlay, float red, float green, float blue, float alpha) {
            QuadWriter q = QUADS;
            int vertices = 0;
            for (GeoQuad quad : quads) if (quad != null) vertices += quad.vertices.length;
            q.start(b, vertices, pose.func_227870_a_(), pose.func_227872_b_(), light, overlay, red, green, blue, alpha);
            boolean x = cube.size.func_195899_a() == 0, y = cube.size.func_195900_b() == 0, z = cube.size.func_195902_c() == 0;
            for (GeoQuad quad : quads) {
                if (quad == null) continue;
                q.face(quad.normal, y || z, x || z, x || y);
                for (GeoVertex v : quad.vertices) {
                    Vector3f p = v.position;
                    q.vertex(p.func_195899_a(), p.func_195900_b(), p.func_195902_c(), v.textureU, v.textureV);
                }
            }
            q.finish(b, vertices);
        }
    }

    private GeckoHook() { }
}
