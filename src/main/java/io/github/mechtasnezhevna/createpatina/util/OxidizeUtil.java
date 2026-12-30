package io.github.mechtasnezhevna.createpatina.util;

import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.actors.psi.PortableFluidInterfaceBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import io.github.mechtasnezhevna.createpatina.CreatePatina;
import io.github.mechtasnezhevna.createpatina.block.PatinaBlock;
import io.github.mechtasnezhevna.createpatina.mixin.accessor.PortableStorageInterfaceBlockEntityAccessor;
import io.github.mechtasnezhevna.createpatina.registry.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public final class OxidizeUtil {

    /**
     * Keys FluidTankBlockEntity#write stores that describe the current multiblock geometry,
     * Create's pending reconnection flag and the position hygiene check. They are derived from the
     * live world state, so a replacement must always use the values of the freshly created
     * BlockEntity rather than restoring a snapshot taken before the old one was detached. The
     * exception is "Uninitialized": the fresh part is a 1x1 controller and must re-form, so
     * migrateBlockEntityData sets that marker explicitly after clearing every key in this list.
     *
     * <p>"TankContent" is deliberately NOT in this list: {@code FluidTankBlockEntity#write} only
     * writes it for the controller, so the fresh 1x1 part (which is a controller) would contribute
     * an empty tank and overwrite the fluid held by the old controller's snapshot. The old
     * controller's fluid is restored into its fresh part and stays there because that part is also
     * the controller after re-formation; any other part's fluid is drained into it by
     * {@code ConnectivityHandler#formMulti}.</p>
     *
     * <p>"LastKnownPos" must come from the fresh BlockEntity (which has none): a stale value written
     * back would make {@code FluidTankBlockEntity#tick} believe the part moved and call
     * {@code removeController(true)} on the freshly formed part. The new part lives at the same
     * position, so the check is only meaningful once the next tick records the real position.</p>
     */
    private static final String[] FLUID_TANK_FRESH_KEYS = {
            "Uninitialized", "Controller", "Size", "Height", "Window", "ForceFluidLevel",
            "LazySync", "LastKnownPos"
    };

    /**
     * Set while {@link #weatherWholeFluidTank} swaps the block states of a tank multiblock. In this
     * window {@code FluidTankBlock#onPlace} must not run its connectivity refresh: parts are
     * swapped one by one, so a refresh in the middle would see a partially new weathering type,
     * run {@code splitMultiAndInvalidate} and detach the structure (including the fluid
     * redistribution of every split). Read by {@code FluidTankOxidizationMixin}.
     */
    private static final ThreadLocal<Boolean> WHOLE_TANK_SWAP = ThreadLocal.withInitial(() -> false);

    public static boolean isWholeTankSwapInProgress() {
        return WHOLE_TANK_SWAP.get();
    }

    private OxidizeUtil() {}


    /**
     * Replaces a block with another state from the same logical Patina family while preserving
     * shared properties and BlockEntity contents.
     *
     * <p>The old BlockEntity is deliberately unregistered before {@link Level#setBlockAndUpdate}.
     * Create blocks such as the Item Drain drop their held item from {@code onRemove}; removing
     * the BlockEntity first prevents that destructive removal path from seeing data which is
     * about to be migrated.</p>
     */
    public static void replaceWithState(BlockState oldState, BlockState newState, Level level, BlockPos pos) {
        BlockState currentState = level.getBlockState(pos);
        if (currentState != oldState) {
            return;
        }

        BlockState finalState = copySharedProperties(currentState, newState);

        if (currentState == finalState) {
            return;
        }

        BlockEntity oldBE = level.getBlockEntity(pos);
        boolean replacingFluidTank = oldBE instanceof FluidTankBlockEntity;
        AbstractContraptionEntity connectedContraption = null;
        float portableInterfaceDistance = 0;
        int portableInterfaceTransferTimer = 0;
        int portableInterfaceKeepAlive = 0;
        BlockState stateToRestore = currentState;
        CompoundTag blockEntityData = null;
        if (oldBE != null) {
            if (!finalState.hasBlockEntity()) {
                throw new IllegalArgumentException("Cannot preserve BlockEntity data when replacing "
                        + currentState + " with non-BlockEntity state " + finalState + " at " + pos);
            }

            if (oldBE instanceof PortableFluidInterfaceBlockEntity) {
                PortableStorageInterfaceBlockEntityAccessor accessor =
                        (PortableStorageInterfaceBlockEntityAccessor) oldBE;
                if (accessor.createPatina$getConnectedEntity() instanceof AbstractContraptionEntity contraption) {
                    connectedContraption = contraption;
                    portableInterfaceDistance = accessor.createPatina$getDistance();
                    portableInterfaceTransferTimer = accessor.createPatina$getTransferTimer();
                    portableInterfaceKeepAlive =
                            ((PortableFluidInterfaceBlockEntity) oldBE).keepAlive;
                }
            }

            blockEntityData = oldBE.saveWithoutMetadata(level.registryAccess());

            prepareBlockEntityForReplacement(oldBE);

            /*
             * ConnectivityHandler#splitMulti resets a tank's TOP, BOTTOM and SHAPE properties.
             * Copy from that detached state instead of preserving the stale CT properties that
             * belonged to the old multi-block.
             */
            stateToRestore = level.getBlockState(pos);
            finalState = copySharedProperties(stateToRestore, newState);

            level.removeBlockEntity(pos);
        }

        if (!setReplacementState(level, pos, finalState, replacingFluidTank)) {
            if (oldBE != null) {
                restoreOriginalBlockEntity(
                        level, pos, stateToRestore, oldBE, blockEntityData, replacingFluidTank
                );
            }
            throw new IllegalStateException("Failed to replace " + currentState + " with "
                    + finalState + " at " + pos);
        }

        if (blockEntityData != null) {
            BlockEntity newBE = level.getBlockEntity(pos);
            if (newBE == null) {
                restoreOriginalBlockEntity(
                        level, pos, stateToRestore, oldBE, blockEntityData, replacingFluidTank
                );
                throw new IllegalStateException("Replacement state " + finalState
                        + " did not create a BlockEntity at " + pos);
            }
            /*
             * The client also predicts the single-block replacement when whole-tank tools are
             * disabled. For the final transition to Create's tank that prediction can create the
             * Patina tank type even though the server, using the same target state, creates
             * Create's declared FLUID_TANK type. Type-keyed BE updates then never reach the
             * predicted client BE. Recreate only the mismatched client-side prediction with the
             * type declared by the target block; the server keeps its original behaviour and no
             * other block parts are touched.
             */
            if (level.isClientSide && newBE instanceof FluidTankBlockEntity predictedTank
                    && finalState.getBlock() instanceof FluidTankBlock targetTank
                    && predictedTank.getType() != targetTank.getBlockEntityType()) {
                BlockEntity corrected = targetTank.getBlockEntityType().create(pos, finalState);
                if (corrected instanceof FluidTankBlockEntity) {
                    level.removeBlockEntity(pos);
                    level.getChunkAt(pos).addAndRegisterBlockEntity(corrected);
                    newBE = corrected;
                }
            }
            if (newBE.getClass() != oldBE.getClass()) {
                restoreOriginalBlockEntity(
                        level, pos, stateToRestore, oldBE, blockEntityData, replacingFluidTank
                );
                throw new IllegalStateException("Cannot migrate BlockEntity data between incompatible classes "
                        + oldBE.getClass().getName() + " and " + newBE.getClass().getName()
                        + " at " + pos);
            }

            try {
                migrateBlockEntityData(level, oldBE, newBE, blockEntityData, replacingFluidTank);
            } catch (RuntimeException exception) {
                restoreOriginalBlockEntity(
                        level, pos, stateToRestore, oldBE, blockEntityData, replacingFluidTank
                );
                throw new IllegalStateException("Failed to migrate BlockEntity data from "
                        + currentState + " to " + finalState + " at " + pos, exception);
            }

            if (newBE instanceof PortableFluidInterfaceBlockEntity portableInterface
                    && connectedContraption != null
                    && connectedContraption.isAlive()
                    && connectedContraption.getContraption() != null) {
                /*
                 * Original Create code from
                 * PortableStorageInterfaceMovement#tick:
                 * if (stationaryInterface.connectedEntity == null)
                 *     stationaryInterface.startTransferringTo(context.contraption, stationaryInterface.distance);
                 *
                 * Original Create code from
                 * PortableFluidInterfaceBlockEntity#startTransferringTo:
                 * capability = new InterfaceFluidHandler(contraption.getStorage().getFluids());
                 * invalidateCapability();
                 * super.startTransferringTo(contraption, distance);
                 */
                portableInterface.startTransferringTo(
                        connectedContraption.getContraption(), portableInterfaceDistance
                );
                /*
                 * Original Create code from PortableStorageInterfaceBlockEntity#startTransferringTo:
                 * this.distance = Math.min(2, distance);
                 * connectedEntity = contraption.entity;
                 * startConnecting();
                 * notifyUpdate();
                 *
                 * Original Create code from PortableStorageInterfaceBlockEntity#startConnecting:
                 * transferTimer = 6 + ANIMATION * 2;
                 *
                 * Rebinding must rebuild connectedEntity and the fluid handler, but replacing the
                 * active timeout with the short initial-connection timer makes the contraption
                 * leave before the refreshed pipe network can resume content transfer.
                 */
                PortableStorageInterfaceBlockEntityAccessor accessor =
                        (PortableStorageInterfaceBlockEntityAccessor) portableInterface;
                accessor.createPatina$setTransferTimer(portableInterfaceTransferTimer);
                portableInterface.keepAlive = portableInterfaceKeepAlive;
            }

            newBE.setChanged();
            markBlockEntityForSync(level, pos);
        }

        if (finalState.getBlock() instanceof PatinaBlock patina && level instanceof ServerLevel server) {
            patina.actionWhenReplaced(currentState, finalState, server, pos);
        }
    }

    private static void prepareBlockEntityForReplacement(BlockEntity blockEntity) {
        if (!(blockEntity instanceof FluidTankBlockEntity tankBE)) {
            return;
        }

        /*
         * Original Create code from FluidTankBlock#onRemove:
         * if (state.hasBlockEntity() && (state.getBlock() != newState.getBlock() || !newState.hasBlockEntity())) {
         *     BlockEntity be = world.getBlockEntity(pos);
         *     if (!(be instanceof FluidTankBlockEntity tankBE))
         *         return;
         *     world.removeBlockEntity(pos);
         *     ConnectivityHandler.splitMulti(tankBE);
         * }
         */
        ConnectivityHandler.splitMulti(tankBE);

        /*
         * Original Create code from ItemVaultBlock#onWrenched:
         * if (be instanceof ItemVaultBlockEntity vault) {
         *     ConnectivityHandler.splitMulti(vault);
         *     vault.removeController(true);
         * }
         *
         * splitMulti is a no-op for an existing 1x1 structure. Calling removeController(true)
         * as Create does for a structural reset guarantees that even a single tank is saved
         * with the Uninitialized marker and reconnects on its next BlockEntity tick.
         */
        tankBE.removeController(true);
    }

    /**
     * Restores the data of a replaced BlockEntity, but for fluid tanks keeps the connectivity
     * bookkeeping of the freshly created BlockEntity. Detaching a tank part makes Create split the
     * multiblock and move the controller's fluid into the new parts; the pre-detach snapshot still
     * carries the old controller/size (and for the removed part its old fluid stack). Writing that
     * back makes the server advertise stale geometry to clients, so a standalone tank keeps
     * rendering multi-block connected-texture faces until something else refreshes it.
     *
     * <p>Every fresh tank part starts as a 1x1 controller; the snapshot only has to tell it to
     * re-form its multi-block on its next tick. The marker is therefore set unconditionally and
     * no stale controller fields survive.</p>
     */
    private static void migrateBlockEntityData(
            Level level, BlockEntity oldBE, BlockEntity newBE, CompoundTag blockEntityData,
            boolean migratingFluidTank
    ) {
        if (!migratingFluidTank) {
            newBE.loadWithComponents(blockEntityData.copy(), level.registryAccess());
            return;
        }

        CompoundTag freshData = newBE.saveWithoutMetadata(level.registryAccess());
        CompoundTag restoredData = blockEntityData.copy();
        /*
         * Only the connectivity and fluid fields are taken from the fresh BlockEntity. The rest of
         * the old data (behaviours, boiler, luminosity, ...) is still migrated normally.
         */
        for (String key : FLUID_TANK_FRESH_KEYS) {
            if ("Uninitialized".equals(key)) {
                continue;
            }
            restoredData.remove(key);
            if (freshData.contains(key)) {
                restoredData.put(key, freshData.get(key).copy());
            }
        }
        /*
         * The fresh part is a 1x1 controller. Mark it uninitialized so both sides run
         * ConnectivityHandler.formMulti on its next tick and rebuild the whole tank geometry.
         */
        restoredData.putBoolean("Uninitialized", true);
        newBE.loadWithComponents(restoredData, level.registryAccess());
    }

    private static boolean setReplacementState(
            Level level, BlockPos pos, BlockState state, boolean suppressImmediateTankConnectivity
    ) {
        int flags = Block.UPDATE_ALL;
        if (suppressImmediateTankConnectivity) {
            /*
             * Original Create code from FluidTankBlock#onPlace:
             * if (oldState.getBlock() == state.getBlock())
             *     return;
             * if (moved)
             *     return;
             * withBlockEntityDo(world, pos, FluidTankBlockEntity::updateConnectivity);
             *
             * The replacement BlockEntity does not receive its preserved NBT until setBlock
             * returns. UPDATE_ALL (3) is UPDATE_NEIGHBORS | UPDATE_CLIENTS, and
             * UPDATE_MOVE_BY_PISTON is bit 2, so UPDATE_ALL already marks the change as moved:
             * Create returns early instead of forming a multi-block against that empty,
             * not-yet-restored BlockEntity. The explicit OR below is a no-op kept for intent.
             */
            flags |= Block.UPDATE_MOVE_BY_PISTON;
        }
        return level.setBlock(pos, state, flags);
    }

    private static void restoreOriginalBlockEntity(
            Level level, BlockPos pos, BlockState oldState, BlockEntity oldBE,
            CompoundTag blockEntityData, boolean restoringFluidTank
    ) {
        level.removeBlockEntity(pos);

        if (level.getBlockState(pos) != oldState
                && !setReplacementState(level, pos, oldState, restoringFluidTank)) {
            throw new IllegalStateException("Failed to restore original state " + oldState + " at " + pos);
        }

        BlockEntity generatedBE = level.getBlockEntity(pos);
        if (generatedBE != null && generatedBE != oldBE) {
            level.removeBlockEntity(pos);
        }

        BlockEntity restoredBE = oldBE.getType().create(pos, oldState);
        if (restoredBE == null) {
            throw new IllegalStateException("Failed to recreate original BlockEntity "
                    + oldBE.getType() + " at " + pos);
        }

        restoreBlockEntitySnapshot(level, pos, restoredBE, oldState, blockEntityData, restoringFluidTank);
    }

    private static void restoreBlockEntitySnapshot(
            Level level, BlockPos pos, BlockEntity restoredBE, BlockState state,
            CompoundTag blockEntityData, boolean restoringFluidTank
    ) {
        if (restoringFluidTank) {
            migrateBlockEntityData(level, null, restoredBE, blockEntityData, true);
        } else {
            restoredBE.loadWithComponents(blockEntityData.copy(), level.registryAccess());
        }
        level.setBlockEntity(restoredBE);
        restoredBE.setChanged();

        if (level instanceof ServerLevel serverLevel) {
            BlockState currentState = serverLevel.getBlockState(pos);
            LevelChunk chunk = serverLevel.getChunkAt(pos);
            if (chunk.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING)) {
                serverLevel.sendBlockUpdated(pos, state, currentState, Block.UPDATE_CLIENTS);
            }
            if (restoredBE instanceof FluidTankBlockEntity tank) {
                tank.sendDataImmediately();
            } else {
                markBlockEntityForSync(level, pos);
            }
        }
    }

    private static void markBlockEntityForSync(Level level, BlockPos pos) {
        /*
         * Verified against Minecraft 1.21.1 ChunkHolder#broadcastChanges
         * (NeoForge 21.1.228, 2026-07-26): a queued block change sends the final
         * BlockEntity update packet after the block-state packet in the same broadcast.
         */
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.getChunkSource().blockChanged(pos);
        }
    }

    /**
     * Applies a tool-driven weathering-state change to a block, or to the entire fluid tank
     * multiblock when {@code wholeTank} is enabled and the target is part of one.
     *
     * <p>Waxing, de-waxing or scraping one block of a large tank splits its multiblock, because
     * mixed weathering states never connect to each other (see ConnectivityHandlerMixin). When
     * the whole tank is operated on instead, every part shifts through the same transition while
     * the multiblock structure, fluid contents and connected-texture state are left untouched, so
     * the tank never splits apart, flickers, or loses its fluid-level display.</p>
     */
    public static void applyToolWeathering(
            BlockState oldState, BlockState newState, Level level, BlockPos pos, boolean wholeTank
    ) {
        if (!wholeTank) {
            replaceWithState(oldState, newState, level, pos);
            return;
        }
        if (level.isClientSide) {
            /*
             * Whole-tank mode: the server performs the swap for every part and syncs the block
             * states and block-entity data. The client must not predict a single-part replacement
             * here, because that would briefly turn the clicked part into another weathering type
             * and split it from its neighbours on the client.
             */
            return;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof FluidTankBlockEntity tankBE)) {
            replaceWithState(oldState, newState, level, pos);
            return;
        }
        FluidTankBlockEntity controller = tankBE.getControllerBE();
        if (controller == null) {
            replaceWithState(oldState, newState, level, pos);
            return;
        }

        Function<BlockState, Optional<BlockState>> transition = toolTransition(oldState, newState);
        if (transition == null) {
            /*
             * Whole-tank mode is on: never fall back to a single-block replacement here, because
             * changing one part of the multiblock to a different weathering type makes
             * ConnectivityHandlerMixin reject the tank and splits it. Abort instead and report
             * the tool transition that could not be recognised.
             */
            CreatePatina.LOGGER.error(
                    "[Create: Patina] Whole-tank weathering aborted: cannot identify the tool "
                            + "transition at {}: old={}, new={}, previous={}, waxed={}, unwaxed={}",
                    pos, oldState, newState, WeatheringCopper.getPrevious(oldState),
                    WaxUtil.getWaxed(oldState), WaxUtil.getUnwaxed(oldState));
            return;
        }

        /*
         * The whole-tank replacement runs on the server only; the client applies the resulting
         * block-state and block-entity packets. Each part keeps the same TOP/BOTTOM/SHAPE, and
         * every changed part syncs its own controller association.
         */
        weatherWholeFluidTank(controller, level, transition);
    }

    /**
     * Applies a freely chosen weathering-state change (as made with the Patina Clock) to a block,
     * or to the entire fluid tank multiblock when {@code wholeTank} is enabled and the target is
     * part of one.
     *
     * <p>Unlike {@link #applyToolWeathering(BlockState, BlockState, Level, BlockPos, boolean)},
     * the target state is not derived from tool semantics. Every part of a tank multiblock shares
     * the clicked block's weathering type, so they all move to the clicked target state together
     * while the multiblock structure, fluid contents and connected-texture state stay intact.</p>
     */
    public static void applySelectionWeathering(
            BlockState oldState, BlockState newState, Level level, BlockPos pos, boolean wholeTank
    ) {
        if (!wholeTank) {
            replaceWithState(oldState, newState, level, pos);
            return;
        }
        if (level.isClientSide) {
            /*
             * Whole-tank mode: the server performs the swap and syncs every part; no single-part
             * prediction on the client.
             */
            return;
        }

        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof FluidTankBlockEntity tankBE)) {
            replaceWithState(oldState, newState, level, pos);
            return;
        }
        FluidTankBlockEntity controller = tankBE.getControllerBE();
        if (controller == null) {
            replaceWithState(oldState, newState, level, pos);
            return;
        }

        WeatheringType target = WeatheringType.fromBlock(newState.getBlock());
        WeatheringType current = WeatheringType.fromBlock(oldState.getBlock());
        if (target == current || !isPatinaTank(oldState.getBlock())) {
            replaceWithState(oldState, newState, level, pos);
            return;
        }
        Function<BlockState, Optional<BlockState>> transition = state -> {
            BlockState variant = BlockRegistry.FLUID_TANK_SET.get(target).defaultBlockState();
            if (!(variant.getBlock() instanceof FluidTankBlock variantTank)
                    || !(state.getBlock() instanceof FluidTankBlock partTank)
                    || variantTank.getClass() != partTank.getClass()) {
                return Optional.empty();
            }
            return Optional.of(copySharedProperties(state, variant));
        };
        weatherWholeFluidTank(controller, level, transition);
    }

    private static boolean isPatinaTank(Block block) {
        return block instanceof FluidTankBlock && BlockRegistry.FLUID_TANK_SET.has(block.defaultBlockState());
    }

    /**
     * Derives the per-part transition a tool applied to the clicked block. All parts of one tank
     * multiblock share the same weathering type, so the same transition applies to every part.
     */
    private static Function<BlockState, Optional<BlockState>> toolTransition(
            BlockState current, BlockState target
    ) {
        if (sameBlock(WaxUtil.getWaxed(current), target)) {
            return WaxUtil::getWaxed;
        }
        if (sameBlock(WeatheringCopper.getPrevious(current), target)) {
            return WeatheringCopper::getPrevious;
        }
        if (sameBlock(WaxUtil.getUnwaxed(current), target)) {
            return WaxUtil::getUnwaxed;
        }
        return null;
    }

    private static boolean sameBlock(Optional<BlockState> candidate, BlockState target) {
        return candidate.isPresent() && candidate.get().getBlock() == target.getBlock();
    }

    /**
     * Moves every part of a fluid tank multiblock through the same weathering transition without
     * detaching the multiblock: the block type changes, but the controller position, width, height,
     * fluid contents and BlockEntity instances survive untouched. No temporary 1x1 tank is ever
     * formed, so the client receives a single coherent state instead of a transient per-block split.
     *
     * <p>Every state change goes through {@code setBlock} with {@code UPDATE_NONE}. During the
     * {@link #WHOLE_TANK_SWAP} window the mixin suppresses Create's {@code onPlace},
     * {@code onRemove}, {@code updateShape}, {@code neighborChanged} and
     * {@code updateIndirectNeighbourShapes}, because those hooks run on a half-converted
     * multiblock and would split it (the server branch of {@code LevelChunk#setBlockState} calls
     * {@code onRemove} for every part, and {@code FluidTankBlock#onRemove} removes the
     * BlockEntity and calls {@code ConnectivityHandler#splitMulti}). Every part keeps its
     * {@code TOP}/{@code BOTTOM}/{@code SHAPE} through {@link #copySharedProperties}; after the
     * window closes, {@link #broadcastTankPartChanges} only pushes the final block states and
     * block-entity data to the client (no second block-state pass).</p>
     *
     * <p>Used by tool interactions (axe / honeycomb / sandpaper, by hand or by deployer) and by
     * natural random-tick weathering when whole-tank weathering is enabled.</p>
     */
    public static void weatherWholeFluidTank(
            FluidTankBlockEntity controller, Level level,
            Function<BlockState, Optional<BlockState>> transition
    ) {
        BlockPos origin = controller.getBlockPos();
        int width = controller.getWidth();
        int height = controller.getHeight();
        Direction.Axis axis = controller.getMainConnectionAxis();
        /*
         * Mirrors ConnectivityHandler#splitMultiAndInvalidate: width x width x height starting at
         * the controller. Resolve every part up front, before any state changes.
         */
        List<BlockPos> partPositions = new ArrayList<>();
        for (int yOffset = 0; yOffset < height; yOffset++) {
            for (int xOffset = 0; xOffset < width; xOffset++) {
                for (int zOffset = 0; zOffset < width; zOffset++) {
                    partPositions.add(switch (axis) {
                        case X -> origin.offset(yOffset, xOffset, zOffset);
                        case Y -> origin.offset(xOffset, yOffset, zOffset);
                        case Z -> origin.offset(xOffset, zOffset, yOffset);
                    });
                }
            }
        }

        /*
         * Resolve the whole swap before touching anything. Changing a tank block state invokes
         * FluidTankBlock#onPlace, which re-runs connectivity for the untouched BlockEntity; that is
         * only safe once every part already carries the new block type.
         */
        List<BlockPos> replacePositions = new ArrayList<>();
        List<BlockState> targetStates = new ArrayList<>();
        for (BlockPos partPos : partPositions) {
            BlockState partState = level.getBlockState(partPos);
            if (!(partState.getBlock() instanceof FluidTankBlock)) {
                continue;
            }
            BlockEntity partBE = level.getBlockEntity(partPos);
            if (!(partBE instanceof FluidTankBlockEntity partTank)
                    || !isPartOfMultiblock(partTank, origin)) {
                continue;
            }
            Optional<BlockState> nextState = transition.apply(partState);
            if (nextState.isEmpty()) {
                continue;
            }
            BlockState finalState = copySharedProperties(partState, nextState.get());
            if (finalState == partState) {
                continue;
            }
            replacePositions.add(partPos);
            targetStates.add(finalState);
        }
        if (replacePositions.isEmpty()) {
            return;
        }
        /*
         * Every part of the multiblock must resolve to the same target type. If any part cannot be
         * resolved (wrong block, missing BlockEntity, not part of this multiblock, or the
         * transition yields nothing), only a subset would be swapped and the mixed weathering
         * types would be split apart by ConnectivityHandlerMixin on the first connectivity
         * refresh. Abort the whole operation instead of leaving the tank half-changed.
         */
        int expectedParts = width * width * height;
        if (replacePositions.size() != expectedParts) {
            CreatePatina.LOGGER.error(
                    "[Create: Patina] Whole-tank weathering aborted: incomplete tank at {}, "
                            + "expected={}, found={}, width={}, height={}, axis={}",
                    origin, expectedParts, replacePositions.size(), width, height, axis);
            return;
        }

        List<BlockPos> changedPositions = new ArrayList<>();
        boolean previousSwap = isWholeTankSwapInProgress();
        WHOLE_TANK_SWAP.set(true);
        try {
            for (int i = 0; i < replacePositions.size(); i++) {
                BlockPos partPos = replacePositions.get(i);
                BlockState finalState = targetStates.get(i);
                /*
                 * UPDATE_NONE: the change is queued for the client and the chunk is marked dirty,
                 * but no neighbour update and none of the immediate markAndNotifyBlock work runs.
                 * Inside the swap window the Create hooks that would otherwise react to the
                 * state change are suppressed by the mixin, so the neighbour-shape pass sees no
                 * half-converted tank either.
                 */
                boolean success = level.setBlock(partPos, finalState, Block.UPDATE_NONE);
                if (success) {
                    changedPositions.add(partPos);
                }
            }
        } finally {
            WHOLE_TANK_SWAP.set(previousSwap);
        }
        if (changedPositions.isEmpty()) {
            return;
        }
        /*
         * The swap window is closed here on purpose: every part now carries the new block type,
         * so Create's onPlace/updateShape hooks can run safely and will see a consistent tank.
         * The broadcast below pushes the final state to the client; it does not set block states
         * again (the parts already kept their TOP/BOTTOM/SHAPE through copySharedProperties).
         */
        broadcastTankPartChanges(level, changedPositions);
    }

    private static boolean isPartOfMultiblock(FluidTankBlockEntity part, BlockPos controllerPos) {
        return part.isController() ? part.getBlockPos().equals(controllerPos)
                : controllerPos.equals(part.getController());
    }

    /**
     * Broadcasts the new block states for every swapped part in one go and then refreshes every
     * part's block entity data.
     *
     * <p>The parts were changed in place with {@code Block.UPDATE_NONE}, so the multiblock was never
     * detached or reduced to 1x1 parts on either side. The client therefore receives the final block
     * states in one end-of-tick batch, followed by one block-entity packet per part: the controller's
     * packet carries Size/Height/Window/TankContent and each other part's packet carries its
     * Controller position, which the client needs to reconnect the multiblock after recreating its
     * block entities for the new block type.</p>
     *
     * <p>The broadcast deliberately runs outside the {@link #WHOLE_TANK_SWAP} window: at that
     * point every part already carries the new block type, so Create's normal shape/connectivity
     * hooks are safe and must stay active to settle the tank on the server exactly as a freshly
     * formed multiblock would be.</p>
     */
    private static void broadcastTankPartChanges(
            Level level, List<BlockPos> changedPositions
    ) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        /*
         * No second block-state pass here: every part already carries the TOP/BOTTOM/SHAPE of the
         * old part via copySharedProperties, and the geometry of a multiblock does not change with
         * its weathering type. Setting the state again outside the swap window would re-run the
         * neighbour-shape propagation against parts whose types may differ from the neighbour and
         * could trigger another connectivity refresh. Only the block states and the block-entity
         * data are pushed to the client.
         */
        /*
         * Update the client in the order SmartBlockEntity.blockChanged (Create) relies on:
         * every block state packet is queued first, then every block-entity data packet. Sending
         * a part's data before its neighbours have received their new block states lets the
         * client process controller data against a client world where the other parts still
         * carry the old weathering type.
         */
        for (BlockPos changedPos : changedPositions) {
            BlockState state = serverLevel.getBlockState(changedPos);
            LevelChunk chunk = serverLevel.getChunkAt(changedPos);
            if (chunk.getFullStatus().isOrAfter(FullChunkStatus.BLOCK_TICKING)) {
                serverLevel.sendBlockUpdated(changedPos, state, state, Block.UPDATE_CLIENTS);
            }
            BlockEntity blockEntity = serverLevel.getBlockEntity(changedPos);
            if (blockEntity instanceof FluidTankBlockEntity tank) {
                tank.setChanged();
            }
        }

        for (BlockPos changedPos : changedPositions) {
            BlockEntity blockEntity = serverLevel.getBlockEntity(changedPos);
            if (blockEntity instanceof FluidTankBlockEntity tank) {
                /*
                 * Every part syncs its own data: on the client the block state change creates a
                 * fresh FluidTankBlockEntity for each part, and a non-controller part only learns
                 * its controller position (and therefore its connected-texture association) from
                 * its own block-entity packet. The controller's packet additionally carries the
                 * Size/Height/Window/TankContent that the renderer and the connected textures use.
                 */
                tank.sendDataImmediately();
            }
        }
    }

    private static <T extends Comparable<T>> BlockState copyProperty(BlockState from, BlockState to, Property<T> property) {
        return to.setValue(property, from.getValue(property));
    }

    private static BlockState copySharedProperties(BlockState from, BlockState to) {
        for (Property<?> property : from.getProperties()) {
            if (to.hasProperty(property)) {
                to = copyProperty(from, to, property);
            }
        }
        return to;
    }
}
