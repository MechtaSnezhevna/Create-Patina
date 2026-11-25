package io.github.mechtasnezhevna.createpatina.mixin.recipe;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import io.github.mechtasnezhevna.createpatina.registry.ItemRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Belt/depot deployers and fan processing apply recipes through
 * RecipeApplier#applyRecipeOn, which rolls fresh output stacks and drops the
 * backtank stored air.
 *
 * <p>Patina Clock handling rides on the same fresh-roll behaviour: assemble
 * recipes (input is an Incomplete Patina Clock) roll a clock whose base
 * components already start at 0 durability; the output is drained once more
 * so a crafted clock is guaranteed empty and has to be recharged. Recharging
 * itself happens through the spout (FillingBySpoutMixin), which also covers
 * basin-under-spout filling.
 */
@Mixin(RecipeApplier.class)
public abstract class RecipeApplierMixin {

    @Inject(
            method = "applyRecipeOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/crafting/Recipe;Z)Ljava/util/List;",
            at = @At("TAIL")
    )
    private static void createpatina$preserveBacktankAirAndPatinaClock(
            Level level, ItemStack stackIn, Recipe<?> recipe, boolean returnProcessingRemainder,
            CallbackInfoReturnable<List<ItemStack>> cir
    ) {
        boolean hasAir = stackIn.has(AllDataComponents.BACKTANK_AIR);
        int air = hasAir ? stackIn.get(AllDataComponents.BACKTANK_AIR) : -1;
        boolean clockInput = stackIn.is(ItemRegistry.PATINA_CLOCK.get());

        for (ItemStack stack : cir.getReturnValue()) {
            if (stack.isEmpty()) {
                continue;
            }

            if (stack.is(ItemRegistry.PATINA_CLOCK.get()) && !clockInput) {
                stack.setDamageValue(stack.getMaxDamage());
            }

            if (hasAir) {
                stack.set(AllDataComponents.BACKTANK_AIR, air);
            }
        }
    }
}
