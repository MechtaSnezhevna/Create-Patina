package io.github.mechtasnezhevna.createpatina.sound;

import com.simibubi.create.content.decoration.steamWhistle.WhistleBlock.WhistleSize;
import com.simibubi.create.content.decoration.steamWhistle.WhistleSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * A {@link WhistleSoundInstance} that plays a Patina-provided sound event instead of the
 * vanilla-Create whistle event selected by the size.
 *
 * <p>The class subclasses Create's instance so {@code WhistleBlockEntity}'s
 * {@code WhistleSoundInstance soundInstance} field accepts it unchanged. The parent constructor
 * picks the Create event by size, which would resolve to Create's sample; we therefore point
 * both {@code location} and {@link #resolve(SoundManager)} at the Patina event.</p>
 */
public class PatinaWhistleSoundInstance extends WhistleSoundInstance {

    private final SoundEvent patinaEvent;

    public PatinaWhistleSoundInstance(WhistleSize size, BlockPos pos, SoundEvent patinaEvent) {
        super(size, pos);
        this.patinaEvent = patinaEvent;
    }

    public SoundEvent getPatinaSoundEvent() {
        return patinaEvent;
    }

    @Override
    public ResourceLocation getLocation() {
        SoundEvent event = patinaEvent;
        return event == null ? super.getLocation() : event.getLocation();
    }

    @Override
    public WeighedSoundEvents resolve(SoundManager manager) {
        SoundEvent event = patinaEvent;
        if (event == null) {
            return super.resolve(manager);
        }
        WeighedSoundEvents resolved = manager.getSoundEvent(event.getLocation());
        this.sound = resolved == null ? SoundManager.EMPTY_SOUND : resolved.getSound(this.random);
        return resolved;
    }

    /** Preserve Create's RECORDS category. */
    public SoundSource getPatinaSource() {
        return SoundSource.RECORDS;
    }
}
