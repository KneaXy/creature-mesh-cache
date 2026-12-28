package local.rhmesh;

import com.lycanitesmobs.client.obj.ObjModel;
import com.lycanitesmobs.client.obj.ObjPart;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.entity.EntityType;
import net.minecraft.util.math.vector.Matrix3f;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector2f;
import net.minecraft.util.math.vector.Vector4f;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Called by Lycanites Mobs each time it is about to draw a model part. Everything that depends on how its models are stored is in
 * MeshWriter, so an incompatible version ends up in the catch block below instead of crashing the game.
 */
public final class Hook {
    static final Logger LOG = LogManager.getLogger("RHMesh");
    private static volatile boolean stopped;
    private static volatile Choice last;

    /** Parts of one model are drawn one after the other: remember the last answer of the filter. */
    private static final class Choice {
        final ObjModel model;
        final Settings.Rules rules;
        final EntityType<?> entity;
        final boolean allowed;

        Choice(ObjModel model, Settings.Rules rules, EntityType<?> entity) {
            this.model = model;
            this.rules = rules;
            this.entity = entity;
            allowed = rules.allows(entity, model.filename);
        }
    }

    /** Returns null when the part has been drawn, or the builder to let Lycanites Mobs draw it. */
    public static IVertexBuilder emit(IVertexBuilder b, ObjModel model, Matrix3f normal, Matrix4f matrix, int light,
                                      int fade, ObjPart part, Vector4f color, Vector2f scroll) {
        Settings.Rules rules = Settings.rules;
        if (stopped || !rules.enabled || b == null || b.getClass() != BufferBuilder.class) return b;
        try {
            Choice choice = last;
            EntityType<?> entity = Creatures.current();
            if (choice == null || choice.model != model || choice.rules != rules || choice.entity != entity)
                last = choice = new Choice(model, rules, entity);
            if (!choice.allowed) return b;
            return MeshWriter.emit((BufferBuilder) b, model, normal, matrix, light, fade, part, color, scroll) ? null : b;
        } catch (LinkageError | RuntimeException e) {
            // Nothing has been written at this point: the usual drawing can go on.
            stopped = true;
            LOG.warn("Not compatible with this version of Lycanites Mobs. Its creatures are drawn as usual until the next start.", e);
            return b;
        }
    }

    /** Lycanites Mobs creates its own copy of the entity format. Using the game's one allows faster writing. */
    public static VertexFormat canonical(VertexFormat f) {
        VertexFormat entity = DefaultVertexFormats.field_227849_i_;
        if (f == null || f == entity || f.getClass() != VertexFormat.class || entity.getClass() != VertexFormat.class) return f;
        return f.func_227894_c_().equals(entity.func_227894_c_()) ? entity : f;
    }

    private Hook() { }
}
