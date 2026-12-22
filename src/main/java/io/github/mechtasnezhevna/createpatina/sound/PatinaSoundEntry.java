package io.github.mechtasnezhevna.createpatina.sound;

import com.simibubi.create.AllSoundEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * A Create {@link AllSoundEvents.SoundEntry} view of one Patina sound event.
 *
 * <p>{@link AllSoundEvents.SoundEntry} is abstract and delegates playback to the event held in
 * a {@link DeferredHolder}. This implementation lets Create's manual-honk code keep using its
 * {@code playAt} / {@code getMainEvent} API while the actual event comes from the weathered
 * stage registry. Registration and sounds.json generation are handled by
 * {@link PatinaSoundEvents} / {@link PatinaSoundEvents.SoundsProvider}.</p>
 */
public final class PatinaSoundEntry extends AllSoundEvents.SoundEntry {

    private final DeferredHolder<SoundEvent, SoundEvent> holder;

    public PatinaSoundEntry(String stage, PatinaSoundEvents.Role role) {
        super(ResourceLocation.fromNamespaceAndPath("createpatina",
                        (stage + "_" + role.idSuffix()).toLowerCase(java.util.Locale.ROOT)),
                null,
                role.source(),
                0);
        this.holder = PatinaSoundEvents.get(stage, role);
    }

    @Override
    public void prepare() {
        // The event is registered eagerly by PatinaSoundEvents' static initializer.
    }

    @Override
    public void register(net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<SoundEvent> helper) {
        helper.register(holder.getId(), holder.get());
    }

    @Override
    public void write(com.google.gson.JsonObject object) {
        // sounds.json is emitted by PatinaSoundEvents.SoundsProvider.
    }

    @Override
    public Holder<SoundEvent> getMainEventHolder() {
        return holder;
    }

    @Override
    public SoundEvent getMainEvent() {
        return holder.get();
    }

    @Override
    public void play(Level level, Player player, double x, double y, double z, float volume, float pitch) {
        level.playSound(player, x, y, z, getMainEvent(), category, volume, pitch);
    }

    @Override
    public void playAt(Level level, double x, double y, double z, float volume, float pitch, boolean global) {
        level.playLocalSound(x, y, z, getMainEvent(), category, volume, pitch, global);
    }
}
