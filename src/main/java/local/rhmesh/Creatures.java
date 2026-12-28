package local.rhmesh;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;

/** Knows which entity is being drawn, for the filter. Entities can be drawn inside one another. */
public final class Creatures {
    private static EntityType<?>[] types = new EntityType<?>[8];
    private static int depth;

    /** Called when the game starts drawing an entity. */
    public static void begin(Entity entity) {
        if (depth == types.length) types = java.util.Arrays.copyOf(types, depth * 2);
        types[depth++] = entity == null ? null : entity.func_200600_R();
    }

    /** Called when the game has finished drawing it. */
    public static void end() {
        if (depth > 0) depth--;
    }

    /** Before each frame, in case another mod stopped a drawing in the middle. */
    static void reset() { depth = 0; }

    static EntityType<?> current() { return depth == 0 ? null : types[depth - 1]; }

    private Creatures() { }
}
