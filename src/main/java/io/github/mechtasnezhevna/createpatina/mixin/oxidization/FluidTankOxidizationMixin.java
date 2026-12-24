package io.github.mechtasnezhevna.createpatina.mixin.oxidization;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import io.github.mechtasnezhevna.createpatina.PatinaConfig;
import io.github.mechtasnezhevna.createpatina.block.PatinaBlock;
import io.github.mechtasnezhevna.createpatina.block.PatinaFluidEndpoint;
import io.github.mechtasnezhevna.createpatina.registry.BlockEntityRegistry;
import io.github.mechtasnezhevna.createpatina.util.OxidizeUtil;
import io.github.mechtasnezhevna.createpatina.util.TankWeatherGuard;
import io.github.mechtasnezhevna.createpatina.util.WeatheringType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(FluidTankBlock.class)
public class FluidTankOxidizationMixin extends Block implements PatinaFluidEndpoint {
    public FluidTankOxidizationMixin(Properties properties) {
        super(properties);
    }

    private Boolean isRegularTank() {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(this);
        return "create".equals(id.getNamespace()) && "fluid_tank".equals(id.getPath());
    }

    private Boolean isPatinaTank() {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(this);
        return "createpatina".equals(id.getNamespace());
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return super.isRandomlyTicking(state) || canAdvanceWeathering();
    }

    @Override
    public boolean allowsNaturalWeathering() {
        return !getType().isWaxed() && (isRegularTank() || isPatinaTank());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        this.changeOverTime(state, level, pos, random);
    }

    @Override
    public void changeOverTime(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!PatinaConfig.CONFIG.IS_RANDOM_TICK_WEATHERING_ENABLED.get()) {
            return;
        }
        if (!PatinaConfig.CONFIG.OXIDIZE_WHOLE_FLUID_TANK.get()) {
            /*
             * Mirrors PatinaBlock#changeOverTime exactly so the default behaviour is unchanged
             * while the config is disabled.
             */
            float weatheringSpeed = 0.05688889F;
            if (random.nextFloat() < weatheringSpeed) {
                this.getNextState(state, level, pos, random)
                        .ifPresent(next -> OxidizeUtil.replaceWithState(state, next, level, pos));
            }
            return;
        }
        weatherWholeTank(state, level, pos, random);
    }

    private void weatherWholeTank(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canAdvanceWeathering()) {
            return;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof FluidTankBlockEntity tankBE)) {
            return;
        }
        FluidTankBlockEntity controller = tankBE.getControllerBE();
        if (controller == null) {
            return;
        }

        /*
         * Same probability path as PatinaBlock#changeOverTime for the ticked block: the base
         * weathering speed roll, then the neighbour-scan roll from ChangeOverTimeBlock#getNextState.
         */
        float weatheringSpeed = 0.05688889F;
        if (random.nextFloat() >= weatheringSpeed) {
            return;
        }
        if (this.getNextState(state, level, pos, random).isEmpty()) {
            return;
        }

        BlockPos controllerPos = controller.getBlockPos();
        if (!TankWeatherGuard.tryAcquire(level, controllerPos)) {
            return;
        }

        /*
         * Every part of the multiblock must advance to the same next weathering stage, otherwise
         * the mixed states would split the structure (see ConnectivityHandlerMixin). The swap is
         * structure-preserving: the multiblock never detaches, so no async re-formation or extra
         * block updates are needed afterwards.
         */
        OxidizeUtil.weatherWholeFluidTank(controller, level, partState -> {
            if (!(partState.getBlock() instanceof PatinaBlock patina) || !patina.canAdvanceWeathering()) {
                return Optional.empty();
            }
            return WeatheringCopper.getNext(partState.getBlock())
                    .map(nextBlock -> nextBlock.defaultBlockState());
        });
    }

    /**
     * While {@link OxidizeUtil#weatherWholeFluidTank} swaps all parts of one tank multiblock, the
     * intermediate states are only partially converted. Create's {@code onPlace} would call
     * {@code updateConnectivity} on the surviving BlockEntity at each step and see a partly new
     * tank, splitting it and redistributing fluid on every part. The swap itself keeps controller,
     * geometry and fluid intact, so the connectivity refresh is skipped for the duration of the
     * swap.
     */
    @Inject(method = "onPlace", at = @At("HEAD"), cancellable = true)
    private void patina$skipConnectivityRefreshDuringWholeTankSwap(
            BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved,
            CallbackInfo ci
    ) {
        if (OxidizeUtil.isWholeTankSwapInProgress()) {
            ci.cancel();
        }
    }

    /*
     * A weather transition driven by a tool swaps the whole multiblock through
     * OxidizeUtil#weatherWholeFluidTank instead of setting one block at a time. While the swap
     * window is open, the Create hooks that react to a block state change must not run:
     *
     * - LevelChunk#setBlockState calls oldState.onRemove unconditionally on the server, and
     *   FluidTankBlock#onRemove removes the BlockEntity and calls ConnectivityHandler#splitMulti.
     *   Suppressing it lets the surviving BlockEntity be updated in place instead of being
     *   replaced by a fresh 1x1 part (which broke the tank apart).
     * - neighborChanged / updateIndirectNeighbourShapes / updateShape would run against the
     *   half-converted multiblock and trigger connectivity refreshes that split the parts.
     * - onPlace would refresh connectivity on the surviving BlockEntity at each step.
     *
     * onRemove and updateShape are declared by Create's FluidTankBlock itself, so they use @Inject
     * hooks at HEAD: a method declared directly in a mixin class is merged into the target class
     * and would replace Create's implementation (super.xxx() would then call Block/BlockBehaviour,
     * not FluidTankBlock). Cancelling at HEAD keeps Create's implementation intact for every
     * non-swap call.
     *
     * neighborChanged and updateIndirectNeighbourShapes are not declared by FluidTankBlock (they
     * are inherited from BlockBehaviour), so there is nothing of Create's to replace: a plain
     * @Override calling super reaches the inherited BlockBehaviour implementation.
     */
    @Override
    public void updateIndirectNeighbourShapes(
            BlockState state, LevelAccessor level, BlockPos pos, int flags, int recursionLeft
    ) {
        if (OxidizeUtil.isWholeTankSwapInProgress()) {
            return;
        }
        super.updateIndirectNeighbourShapes(state, level, pos, flags, recursionLeft);
    }

    @Override
    public void neighborChanged(
            BlockState state, Level level, BlockPos pos, Block neighborBlock,
            BlockPos neighborPos, boolean movedByPiston
    ) {
        if (OxidizeUtil.isWholeTankSwapInProgress()) {
            return;
        }
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
    }

    @Inject(method = "onRemove", at = @At("HEAD"), cancellable = true)
    private void patina$skipOnRemoveDuringWholeTankSwap(
            BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston,
            CallbackInfo ci
    ) {
        if (OxidizeUtil.isWholeTankSwapInProgress()) {
            ci.cancel();
        }
    }

    /**
     * Create's {@code FluidTankBlock#updateShape} refreshes connectivity when a block below a tank
     * part changes ({@code direction == DOWN}). Suppress it while the whole-tank swap window is
     * open: the multiblock is half-converted during that window, and a connectivity refresh
     * against mixed weathering types would split the tank.
     */
    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void patina$skipUpdateShapeDuringWholeTankSwap(
            BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos, CallbackInfoReturnable<BlockState> cir
    ) {
        if (OxidizeUtil.isWholeTankSwapInProgress()
                && neighborState.getBlock() instanceof FluidTankBlock) {
            cir.setReturnValue(state);
        }
    }

    @Override
    public WeatheringType getType() {
        return WeatheringType.fromBlock(this);
    }

    @ModifyReturnValue(method = "getBlockEntityType", at = @At("RETURN"))
    private BlockEntityType<? extends FluidTankBlockEntity> patina$getBlockEntityType(BlockEntityType<? extends FluidTankBlockEntity> original) {
        if (original == AllBlockEntityTypes.FLUID_TANK.get()) {
            if(isRegularTank()) {
                return AllBlockEntityTypes.FLUID_TANK.get();
            }
            return BlockEntityRegistry.WEATHERING_FLUID_TANK.get();
        }
        return original;
    }
}
