package io.github.mechtasnezhevna.createpatina.sound;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.decoration.steamWhistle.WhistleBlock;
import com.simibubi.create.content.trains.entity.ArrivalSoundQueue;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import io.github.mechtasnezhevna.createpatina.mixin.accessor.ArrivalSoundQueueAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Thread-local hand-off between the train honk computation and the event-selection mixin.
 *
 * <p>A train honk is driven by the first playable whistle in the train's contraptions:
 * {@code ArrivalSoundQueue.getFirstWhistle} walks carriage blocks in tick order and returns the
 * first whistle block it finds. To make the played event match that whistle, we find the same
 * first weathered whistle when {@code Train.determineHonk} runs (see
 * {@code TrainWhistleStageMixin}) and store its stage here. The manual-honk mixin consumes it
 * while {@code CarriageSounds.tick} selects the event.</p>
 */
public final class WhistleStageTracker {

    private static final ThreadLocal<String> STAGE = new ThreadLocal<>();

    private WhistleStageTracker() {
    }

    public static void set(String stage) {
        if (stage == null) {
            STAGE.remove();
        } else {
            STAGE.set(stage);
        }
    }

    public static String get() {
        return STAGE.get();
    }

    public static void clear() {
        STAGE.remove();
    }

    /** Returns the shared stage key for a contraption block, or {@code null}. */
    public static String stageOfBlock(StructureBlockInfo info) {
        if (info == null) {
            return null;
        }
        if (!(info.state().getBlock() instanceof WhistleBlock)) {
            return null;
        }
        return PatinaSoundEvents.stageOf(info.state().getBlock());
    }

    /**
     * Convenience overload when only the carriage entity is known. The owning train is found by
     * scanning the loaded trains for the matching {@code trainId}.
     */
    public static String findStage(CarriageContraptionEntity entity) {
        if (entity == null) {
            return null;
        }
        Train train = trainOf(entity);
        if (train == null) {
            return null;
        }
        return findStage(train, null, entity);
    }

    private static Train trainOf(CarriageContraptionEntity entity) {
        try {
            for (Train train : com.simibubi.create.Create.RAILWAYS.trains.values()) {
                if (train.id != null && train.id.equals(entity.trainId)) {
                    return train;
                }
            }
        } catch (Throwable ignored) {
            // never let a sound mixin crash the client
        }
        return null;
    }

    /**
     * Mirror of {@code ArrivalSoundQueue.getFirstWhistle}'s search for the first weathered
     * whistle in the train's carriages, returning its stage.
     */
    public static String findStage(Train train, ArrivalSoundQueue firstQueue,
                                   CarriageContraptionEntity firstEntity) {
        if (train == null) {
            return null;
        }
        ResourceKey<Level> dimension = firstEntity != null && firstEntity.level() != null
                ? firstEntity.level().dimension()
                : null;
        // Build the same (queue, entity) order determineHonk walks: carriage list order, with
        // the dimensional entity present in the given dimension. The other dimension's
        // carriages cannot be searched from here and are skipped, matching determineHonk.
        List<Pair> candidates = new ArrayList<>();
        boolean sawQueue = false;
        boolean sawFallback = false;
        for (Carriage carriage : train.carriages) {
            Carriage.DimensionalCarriageEntity dim = dimension == null
                    ? null
                    : carriage.getDimensionalIfPresent(dimension);
            CarriageContraptionEntity entity = dim != null && dim.entity != null
                    ? dim.entity.get()
                    : null;
            if (entity == null || entity.getContraption() == null
                    || !(entity.getContraption() instanceof CarriageContraption)) {
                continue;
            }
            ArrivalSoundQueue queue = ((CarriageContraption) entity.getContraption()).soundQueue;
            if (queue == null) {
                queue = entity == firstEntity ? firstQueue : null;
            }
            if (queue != null) {
                sawQueue = true;
                candidates.add(new Pair(queue, entity));
            } else {
                sawFallback = true;
            }
        }
        // If any carriage has a queue, preserve the exact getFirstWhistle order; the
        // block-scan fallback is only used when no queue exists at all.
        if (sawQueue) {
            for (Pair candidate : candidates) {
                String stage = findInQueue(candidate.queue, candidate.entity);
                if (stage != null) {
                    return stage;
                }
            }
            return null;
        }
        if (sawFallback) {
            for (Carriage carriage : train.carriages) {
                Carriage.DimensionalCarriageEntity dim = dimension == null
                        ? null
                        : carriage.getDimensionalIfPresent(dimension);
                CarriageContraptionEntity entity = dim != null && dim.entity != null
                        ? dim.entity.get()
                        : null;
                if (entity != null && entity.getContraption() != null) {
                    String stage = scanContraption(entity);
                    if (stage != null) {
                        return stage;
                    }
                }
            }
        }
        return null;
    }

    private static String findInQueue(ArrivalSoundQueue queue, CarriageContraptionEntity entity) {
        Integer firstTick = queue.firstTick();
        Integer lastTick = queue.lastTick();
        if (firstTick == null || lastTick == null || firstTick > lastTick) {
            return null;
        }
        Contraption contraption = entity.getContraption();
        for (int tick = firstTick; tick <= lastTick; tick++) {
            Collection<BlockPos> positions = ((ArrivalSoundQueueAccessor) queue).createpatina$getSources().get(tick - queue.offset);
            if (positions == null) {
                continue;
            }
            for (BlockPos pos : positions) {
                String stage = stageOfBlock(contraption.getBlocks().get(pos));
                if (stage != null) {
                    return stage;
                }
            }
        }
        return null;
    }

    private static String scanContraption(CarriageContraptionEntity entity) {
        for (StructureBlockInfo info : entity.getContraption().getBlocks().values()) {
            String stage = stageOfBlock(info);
            if (stage != null) {
                return stage;
            }
        }
        return null;
    }

    private record Pair(ArrivalSoundQueue queue, CarriageContraptionEntity entity) {
    }
}
