package io.github.mechtasnezhevna.createpatina.sound;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.simibubi.create.AllSoundEvents;
import com.tterrag.registrate.util.entry.RegistryEntry;
import io.github.mechtasnezhevna.createpatina.CreatePatina;
import io.github.mechtasnezhevna.createpatina.registry.PatinaSoundRegistry;
import io.github.mechtasnezhevna.createpatina.util.WeatheringType;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import com.simibubi.create.AllSoundEvents.SoundEntry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Sound events for the weathered steam whistles.
 *
 * <p>Create picks the direct-whistle sample only from the {@code SIZE} property, so Patina
 * variants need their own sound events. Every weather stage has one registry entry per sound
 * role and the unwaxed/waxed variants of one stage share it.</p>
 */
public final class PatinaSoundEvents {

    /** Stages with custom audio in {@code assets/createpatina/sounds}. */
    public static final List<String> CUSTOM_STAGES = List.of("exposed", "weathered", "oxidized");

    /** Every sound role that can be used by a weathered steam whistle. */
    public enum Role {
        // Direct (on-tank) whistle.
        WHISTLE_HIGH("whistle_high", "whistle_high", AllSoundEvents.WHISTLE_HIGH, RoleKind.WHISTLE),
        WHISTLE("whistle", "whistle", AllSoundEvents.WHISTLE_MEDIUM, RoleKind.WHISTLE),
        WHISTLE_LOW("whistle_low", "whistle_low", AllSoundEvents.WHISTLE_LOW, RoleKind.WHISTLE),
        CHIFF("chiff", "chiff", AllSoundEvents.WHISTLE_CHIFF, RoleKind.WHISTLE),

        // Triggered by a train passing a built-in whistle.
        TRAIN("train", "whistle_train", null, RoleKind.TRAIN),
        TRAIN_LOW("train_low", "whistle_train_low", null, RoleKind.TRAIN),

        // Manually honking while driving.
        MANUAL("train_manual", "whistle_train_manual", null, RoleKind.MANUAL),
        MANUAL_LOW("train_manual_low", "whistle_train_manual_low", null, RoleKind.MANUAL),
        MANUAL_END("train_manual_end", "whistle_train_manual_end", null, RoleKind.MANUAL),
        MANUAL_LOW_END("train_manual_low_end", "whistle_train_manual_low_end", null, RoleKind.MANUAL);

        private final String idSuffix;
        private final String createBase;
        private final AllSoundEvents.SoundEntry createEntry;
        private final RoleKind kind;

        Role(String idSuffix, String createBase, AllSoundEvents.SoundEntry createEntry, RoleKind kind) {
            this.idSuffix = idSuffix;
            this.createBase = createBase;
            this.createEntry = createEntry;
            this.kind = kind;
        }

        public String idSuffix() {
            return idSuffix;
        }

        public String createBase() {
            return createBase;
        }

        public boolean hasCustomFile() {
            return true;
        }

        public SoundSource source() {
            return kind == RoleKind.WHISTLE ? SoundSource.RECORDS : SoundSource.NEUTRAL;
        }

        /**
         * Create event used if a Patina event is unavailable. {@code null} means Patina owns
         * the sample.
         */
        public SoundEvent fallback() {
            return createEntry == null ? null : createEntry.getMainEvent();
        }
    }

    private enum RoleKind {
        WHISTLE,
        TRAIN,
        MANUAL
    }

    private static final Map<String, RegistryEntry<SoundEvent, SoundEvent>> ENTRIES = new LinkedHashMap<>();

    static {
        for (String stage : CUSTOM_STAGES) {
            for (Role role : Role.values()) {
                String name = stage + "_" + role.idSuffix;
                ENTRIES.put(name, PatinaSoundRegistry.register(name,
                        () -> SoundEvent.createVariableRangeEvent(CreatePatina.asResource(name))));
            }
        }
    }

    private PatinaSoundEvents() {
    }

    /** Loads this class during mod construction so Registrate captures every sound event.
     */
    public static void init() {
    }

    /** Returns the registry entry for a stage and role. */
    public static RegistryEntry<SoundEvent, SoundEvent> get(String stage, Role role) {
        return ENTRIES.get(stage + "_" + role.idSuffix);
    }

    /**
     * Maps a block's weathering type to the shared stage key, or {@code null} for unaffected /
     * waxed unaffected whistles.
     */
    public static String stageOf(WeatheringType type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case EXPOSED, WAXED_EXPOSED -> "exposed";
            case WEATHERED, WAXED_WEATHERED -> "weathered";
            case OXIDIZED, WAXED_OXIDIZED -> "oxidized";
            default -> null;
        };
    }

    public static String stageOf(net.minecraft.world.level.block.Block block) {
        return stageOf(WeatheringType.fromBlock(block));
    }

    /** Returns a Create-style SoundEntry wrapper around a Patina event so existing Create call sites can keep using playAt. */
    public static SoundEntry entry(String stage, Role role) {
        return new PatinaSoundEntry(stage, role);
    }

    /** Resource key for the sound event of a stage and role. */
    public static ResourceKey<SoundEvent> key(String stage, Role role) {
        return ResourceKey.create(net.minecraft.core.registries.Registries.SOUND_EVENT,
                CreatePatina.asResource(stage + "_" + role.idSuffix));
    }

    /** Returns the Patina event for a stage and role, or {@code null} when Patina has no custom sample. */
    public static SoundEvent custom(String stage, Role role) {
        RegistryEntry<SoundEvent, SoundEvent> entry = get(stage, role);
        return entry != null && role.hasCustomFile() ? entry.get() : null;
    }

    /**
     * Resolves the sound event for a stage and role, falling back to Create where needed.
     * If the registry entry is not bound yet (for example while a world is loading), return
     * a self-contained variable-range event so clients never crash on an unbound holder.
     */
    public static SoundEvent resolve(String stage, Role role) {
        RegistryEntry<SoundEvent, SoundEvent> entry = get(stage, role);
        if (entry != null && role.hasCustomFile()) {
            if (entry.isBound()) {
                return entry.get();
            }
            return SoundEvent.createVariableRangeEvent(CreatePatina.asResource(stage + "_" + role.idSuffix));
        }
        return role.fallback();
    }

    /** Generated {@code assets/createpatina/sounds.json}. */
    public static final class SoundsProvider implements DataProvider {

        private final PackOutput output;

        public SoundsProvider(PackOutput output) {
            this.output = output;
        }

        @Override
        public CompletableFuture<?> run(CachedOutput cache) {
            JsonObject root = new JsonObject();
            for (String stage : CUSTOM_STAGES) {
                for (Role role : Role.values()) {
                    if (!role.hasCustomFile()) {
                        continue;
                    }
                    add(root, stage, role);
                }
            }

            PackOutput.PathProvider path = output.createPathProvider(
                    PackOutput.Target.RESOURCE_PACK, CreatePatina.MODID);
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreatePatina.MODID, "sounds");
            return DataProvider.saveStable(cache, root, path.json(id));
        }

        private static void add(JsonObject root, String stage, Role role) {
            String file = role.createBase() + "_" + stage;
            JsonObject sound = new JsonObject();
            sound.addProperty("type", "file");
            sound.addProperty("name", CreatePatina.asResource(file).toString());

            JsonArray sounds = new JsonArray();
            sounds.add(sound);

            JsonObject entry = new JsonObject();
            entry.add("sounds", sounds);
            root.add((stage + "_" + role.idSuffix).toLowerCase(Locale.ROOT), entry);
        }

        @Override
        public String getName() {
            return "Create: Patina Sounds";
        }
    }
}
