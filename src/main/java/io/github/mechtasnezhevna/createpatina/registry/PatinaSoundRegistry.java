package io.github.mechtasnezhevna.createpatina.registry;

import com.tterrag.registrate.util.entry.RegistryEntry;
import io.github.mechtasnezhevna.createpatina.CreatePatina;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

import com.tterrag.registrate.util.nullness.NonNullSupplier;

/**
 * Registers Create: Patina's custom sound events through the mod's Registrate instance.
 *
 * <p>Sound events are plain registry objects, so no associated items or models are involved.</p>
 */
public final class PatinaSoundRegistry {

    private PatinaSoundRegistry() {
    }

    public static RegistryEntry<SoundEvent, SoundEvent> register(String name, NonNullSupplier<SoundEvent> supplier) {
        return CreatePatina.registrate().simple(name, Registries.SOUND_EVENT, supplier);
    }
}
