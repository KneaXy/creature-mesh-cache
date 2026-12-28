package local.rhmesh;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

/** Client settings. They use the standard Forge config, so config screen mods can edit them in game. */
final class Settings {
    enum FilterMode { EXCLUDE, ONLY }

    private static final String MOD = "lycanitesmobs:";

    static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue ENABLED;
    private static final ForgeConfigSpec.EnumValue<FilterMode> FILTER_MODE;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> CREATURES;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Changes are applied in game, a few seconds after the file is saved.").push("general");
        ENABLED = b.comment("Turn the mod on or off. When off, Lycanites Mobs draws its creatures as usual.")
                .define("enabled", true);
        b.pop().push("filter");
        FILTER_MODE = b.comment("EXCLUDE: speed up every creature except the ones in the list.",
                "ONLY: speed up only the creatures in the list.").defineEnum("filterMode", FilterMode.EXCLUDE);
        CREATURES = b.comment("Creatures as mod:mob, for example [\"lycanitesmobs:grue\", \"lycanitesmobs:reaper\"].",
                "* replaces any text: \"lycanitesmobs:astaroth*\". Creatures from other mods are never changed.")
                .defineListAllowEmpty(Collections.singletonList("creatures"), ArrayList::new, o -> o instanceof String);
        b.pop();
        SPEC = b.build();
    }

    /** One immutable copy of the settings, replaced when something changes. */
    static final class Rules {
        final boolean enabled;
        private final FilterMode mode;
        private final List<String> names;
        private final Pattern[] patterns;

        Rules(boolean enabled, FilterMode mode, List<String> names) {
            this.enabled = enabled;
            this.mode = mode;
            this.names = names;
            patterns = names.stream().map(Rules::pattern).toArray(Pattern[]::new);
        }

        private static Pattern pattern(String text) {
            String name = text.trim().toLowerCase(Locale.ROOT);
            if (name.indexOf(':') < 0 && !name.equals("*")) name = MOD + name;
            return Pattern.compile(("\\Q" + name.replace("\\E", "") + "\\E").replace("*", "\\E.*\\Q"));
        }

        /** "models/entity/grue.obj" becomes "lycanitesmobs:grue". */
        private static String id(String file) {
            String name = file.toLowerCase(Locale.ROOT);
            name = name.substring(name.lastIndexOf('/') + 1);
            return MOD + (name.endsWith(".obj") ? name.substring(0, name.length() - 4) : name);
        }

        boolean allows(String file) {
            if (!enabled) return false;
            String name = id(file);
            boolean listed = Arrays.stream(patterns).anyMatch(p -> p.matcher(name).matches());
            return listed == (mode == FilterMode.ONLY);
        }

        boolean same(boolean enabled, FilterMode mode, List<String> names) {
            return this.enabled == enabled && this.mode == mode && this.names.equals(names);
        }
    }

    static volatile Rules rules = new Rules(true, FilterMode.EXCLUDE, new ArrayList<>());

    private static CommentedFileConfig file;
    private static long loaded, seen;

    static void opened(ModConfig config) {
        CommentedConfig data = config.getConfigData();
        if (!(data instanceof CommentedFileConfig)) return;
        file = (CommentedFileConfig) data;
        loaded = seen = stamp(file.getFile());
    }

    private static long stamp(File f) {
        return f.lastModified() * 31 + f.length();
    }

    /** Forge also watches the file, but the library it uses skips changes that come close together. */
    private static void reload() {
        if (file == null) return;
        long now = stamp(file.getFile()), before = seen;
        seen = now;
        // Wait until the file has stopped changing.
        if (now == loaded || now != before || !file.getFile().isFile()) return;
        try {
            file.load();
            if (!SPEC.isCorrect(file)) {
                SPEC.correct(file);
                file.save();
            }
            SPEC.afterReload();
        } catch (RuntimeException e) {
            Hook.LOG.warn("Could not read the settings file, the previous settings are kept", e);
        }
        loaded = seen = stamp(file.getFile());
    }

    /** Called every second. Works whether the values were changed in the file or by another mod. */
    static void refresh() {
        if (!SPEC.isLoaded()) return;
        reload();
        boolean enabled = ENABLED.get();
        FilterMode mode = FILTER_MODE.get();
        List<String> names = new ArrayList<>(CREATURES.get());
        if (rules.same(enabled, mode, names)) return;
        rules = new Rules(enabled, mode, names);
        Hook.LOG.info("Settings applied: enabled={}, filterMode={}, creatures={}", enabled, mode, names);
    }

    private Settings() { }
}
