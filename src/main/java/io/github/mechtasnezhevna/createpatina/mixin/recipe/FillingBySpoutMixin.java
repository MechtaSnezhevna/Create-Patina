package io.github.mechtasnezhevna.createpatina.mixin.recipe;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.fluids.spout.FillingBySpout;
import io.github.mechtasnezhevna.createpatina.item.PatinaClockItem;
import io.github.mechtasnezhevna.createpatina.registry.ItemRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The spout rolls a fresh output stack for filling recipes, dropping the
 * backtank stored air. fillItem consumes (shrinks) the input stack before it
 * returns, so the air is captured at entry and copied onto the rolled output
 * instead of being read back from the consumed input. Restores BACKTANK_AIR
 * so water/honey filling keeps the tank remaining air.
 *
 * <p>The same fresh-roll behaviour is used to recharge the Patina Clock: the
 * rolled output always starts from the item's default components, so the
 * input clock's durability (and any other components such as enchantments)
 * are captured at entry and applied to the output. Filling enforces the fixed
 * water-then-honey order: each accepted 100 mB fill restores 64 durability
 * (capped at the 256 maximum). Wrong-order or pointless fills are skipped in
 * getRequiredAmountForItem (returning -1), so the spout never consumes fluid
 * for them.
 */
@Mixin(FillingBySpout.class)
public abstract class FillingBySpoutMixin {

    @Unique
    private static final ThreadLocal<Integer> CAPTURED_BACKTANK_AIR = new ThreadLocal<>();

    @Unique
    private static final ThreadLocal<ItemStack> CAPTURED_PATINA_CLOCK = new ThreadLocal<>();

    @Inject(
            method = "fillItem(Lnet/minecraft/world/level/Level;ILnet/minecraft/world/item/ItemStack;Lnet/neoforged/neoforge/fluids/FluidStack;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void createpatina$captureInputState(
            Level level, int requiredAmount, ItemStack input, FluidStack availableFluid,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        CAPTURED_BACKTANK_AIR.remove();
        if (input.has(AllDataComponents.BACKTANK_AIR)) {
            CAPTURED_BACKTANK_AIR.set(input.get(AllDataComponents.BACKTANK_AIR));
        }

        CAPTURED_PATINA_CLOCK.remove();
        if (!input.is(ItemRegistry.PATINA_CLOCK.get())) {
            return;
        }
        CAPTURED_PATINA_CLOCK.set(input.copy());

        boolean water = availableFluid.is(Fluids.WATER);
        boolean honey = availableFluid.is(Tags.Fluids.HONEY);
        if (!water && !honey) {
            return;
        }
        // Defense in depth: even if a pointless clock fill reaches fillItem (the spout
        // gate accepts its required amount), bail out before the fluid gets drained.
        if (!PatinaClockItem.canRecharge(input, water)) {
            cir.setReturnValue(input);
        }
    }

    @Inject(
            method = "getRequiredAmountForItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/neoforged/neoforge/fluids/FluidStack;)I",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void createpatina$skipPointlessClockFills(
            Level level, ItemStack input, FluidStack availableFluid,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (!input.is(ItemRegistry.PATINA_CLOCK.get())) {
            return;
        }
        boolean water = availableFluid.is(Fluids.WATER);
        boolean honey = availableFluid.is(Tags.Fluids.HONEY);
        if (!water && !honey) {
            return;
        }
        // Water on a primed clock, honey on a dry clock and any fill on a full clock
        // would not change the clock, so the spout must skip them without draining
        // the tank. SpoutBlockEntity treats -1 as "not applicable" (PASS), while 0
        // would still be accepted as a valid required amount.
        if (!PatinaClockItem.canRecharge(input, water)) {
            cir.setReturnValue(-1);
        }
    }

    @Inject(
            method = "fillItem(Lnet/minecraft/world/level/Level;ILnet/minecraft/world/item/ItemStack;Lnet/neoforged/neoforge/fluids/FluidStack;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN")
    )
    private static void createpatina$restoreInputState(
            Level level, int requiredAmount, ItemStack input, FluidStack availableFluid,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        Integer air = CAPTURED_BACKTANK_AIR.get();
        if (air == null) {
            air = -1;
        }
        CAPTURED_BACKTANK_AIR.remove();

        ItemStack capturedClock = CAPTURED_PATINA_CLOCK.get();
        CAPTURED_PATINA_CLOCK.remove();

        ItemStack result = cir.getReturnValue();
        if (result.isEmpty()) {
            return;
        }

        if (capturedClock != null && result.is(ItemRegistry.PATINA_CLOCK.get())) {
            boolean water = availableFluid.is(Fluids.WATER);
            boolean honey = availableFluid.is(Tags.Fluids.HONEY);
            if (water || honey) {
                PatinaClockItem.applyRecharge(capturedClock, result, water, honey);
            }
        }

        if (air >= 0) {
            result.set(AllDataComponents.BACKTANK_AIR, air);
        }
    }
}
