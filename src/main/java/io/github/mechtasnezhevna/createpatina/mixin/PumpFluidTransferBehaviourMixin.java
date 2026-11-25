package io.github.mechtasnezhevna.createpatina.mixin;

/**
 * No longer applied: pump head is implemented as a per-variant pump-range override in
 * {@link PumpBlockEntityMixin} (the pump's head is its maximum lift height, bounded by the pump
 * range, not by pressure), so the per-tick pressure site no longer needs to be patched.
 * This class is intentionally NOT listed in {@code createpatina.mixins.json} and can be deleted.
 */
public abstract class PumpFluidTransferBehaviourMixin {
}
