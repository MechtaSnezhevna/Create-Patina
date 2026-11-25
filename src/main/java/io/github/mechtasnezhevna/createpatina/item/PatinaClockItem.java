package io.github.mechtasnezhevna.createpatina.item;

import io.github.mechtasnezhevna.createpatina.PatinaConfig;
import io.github.mechtasnezhevna.createpatina.block.PatinaBlock;
import io.github.mechtasnezhevna.createpatina.registry.util.CopperRegistries;
import io.github.mechtasnezhevna.createpatina.util.OxidizeUtil;
import io.github.mechtasnezhevna.createpatina.util.WeatheringType;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

public class PatinaClockItem extends Item {

    public static final int MAX_DURABILITY = 256;

    /**
     * Durability restored by one 100 mB fill of water or honey. A full recharge cycle
     * (100 mB of water, then 100 mB of honey) therefore restores 128 durability.
     */
    public static final int CHARGE_PER_FILL = 64;
    public static final int WATER_CHARGE_AMOUNT = 100;
    public static final int HONEY_CHARGE_AMOUNT = 100;

    /**
     * Custom-data key marking a clock that has already been filled with water and is
     * therefore ready for the honey fill of the fixed water-then-honey cycle.
     */
    private static final String CLOCK_PRIMED_KEY = "createpatina:clock_primed";

    /**
     * Whether the clock is empty (0 durability remaining). An empty clock is not destroyed
     * like other items - it behaves like an elytra and simply cannot be used until it is
     * recharged by filling it with water and honey.
     */
    public static boolean isDepleted(ItemStack stack) {
        return stack.getDamageValue() >= stack.getMaxDamage();
    }

    /**
     * Whether the clock has been filled with water (100 mB) and is ready for the honey
     * fill of the fixed water-then-honey recharge cycle.
     */
    public static boolean isPrimed(ItemStack stack) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return data.copyTag().getBoolean(CLOCK_PRIMED_KEY);
    }

    public static void setPrimed(ItemStack stack, boolean primed) {
        if (primed) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack,
                    tag -> tag.putBoolean(CLOCK_PRIMED_KEY, true));
        } else {
            CustomData.update(DataComponents.CUSTOM_DATA, stack,
                    tag -> tag.remove(CLOCK_PRIMED_KEY));
        }
    }

    /**
     * Applies one 100 mB fill of water or honey to a recharged clock, enforcing the fixed
     * order: water on a dry clock restores 64 durability and primes it; honey on a primed
     * clock restores another 64 and un-primes it. Every other combination (honey on a dry
     * clock, water on a wet clock) does nothing - the spout skips those fills entirely, so
     * no fluid is consumed. The output receives the input's components, so enchantments and
     * other data survive the fill.
     */
    public static void applyRecharge(ItemStack input, ItemStack output, boolean water, boolean honey) {
        boolean primed = isPrimed(input);
        int newDamage = input.getDamageValue();
        if (water && !primed) {
            newDamage -= CHARGE_PER_FILL;
            primed = true;
        } else if (honey && primed) {
            newDamage -= CHARGE_PER_FILL;
            primed = false;
        }
        output.applyComponents(input.getComponents());
        output.setDamageValue(Math.max(0, newDamage));
        setPrimed(output, primed);
    }

    /**
     * Whether a 100 mB fill of water (or honey) would actually restore durability to this
     * clock, mirroring applyRecharge: water only helps a dry, not-full clock; honey only
     * helps a primed, not-full clock. The spout skips fills that would not change the
     * clock, so wrong-order or pointless fills never waste fluid.
     */
    public static boolean canRecharge(ItemStack stack, boolean water) {
        return (isPrimed(stack) == !water) && stack.getDamageValue() > 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        if (canRecharge(stack, false)) {
            tooltipComponents.add(Component.translatable("message.createpatina.patina_clock.next_honey"));
        }
    }

    private static final WeatheringType[][] SETTINGS = {
            {
                    WeatheringType.UNAFFECTED,
                    WeatheringType.EXPOSED,
                    WeatheringType.WEATHERED,
                    WeatheringType.OXIDIZED
            },
            {
                    WeatheringType.WAXED,
                    WeatheringType.WAXED_EXPOSED,
                    WeatheringType.WAXED_WEATHERED,
                    WeatheringType.WAXED_OXIDIZED
            }
    };

    public PatinaClockItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        return canInteractWith(state)
                ? InteractionResult.sidedSuccess(context.getLevel().isClientSide)
                : InteractionResult.PASS;
    }

    public static boolean canInteractWith(BlockState state) {
        return canAdjustState(state) || getNext(state).isPresent();
    }

    /**
     * Whether the given block is the copper table cloth (Create's unaffected block or any of the
     * Create: Patina weathering variants). Plain right-clicks with the clock on these blocks place
     * the clock onto the table instead of running the weathering actions.
     */
    public static boolean isCopperTableCloth(BlockState state) {
        if (!(state.getBlock() instanceof PatinaBlock)) {
            return false;
        }
        return BuiltInRegistries.BLOCK.getKey(state.getBlock())
                .getPath()
                .contains("copper_table_cloth");
    }

    // verified: NeoForge 21.1.228 PlayerInteractEvent.RightClickBlock source, 2026-07-26
    public static void suppressImmediateServerInteraction(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide
                || !(event.getItemStack().getItem() instanceof PatinaClockItem)
                || !canInteractWith(event.getLevel().getBlockState(event.getPos()))) {
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    public static boolean canAdjustState(BlockState state) {
        if (!(state.getBlock() instanceof PatinaBlock)) {
            return false;
        }

        Holder<Block> holder = state.getBlock().builtInRegistryHolder();
        return CopperRegistries.getWeatheringView().containsKey(holder)
                || CopperRegistries.getWeatheringView().containsValue(holder)
                || CopperRegistries.getWaxableView().containsKey(holder)
                || CopperRegistries.getWaxableView().containsValue(holder);
    }

    public static void applyShortAction(ServerPlayer player, BlockPos pos, ItemStack itemStack) {
        Level level = player.level();
        BlockState state = level.getBlockState(pos);
        getNext(state).ifPresent(nextState -> {
            replaceState(player, itemStack, pos, state, nextState);
            damageClock(player, itemStack);
        });
    }

    public static void applySelectedState(ServerPlayer player, BlockPos pos, ItemStack itemStack, int row, int value) {
        if (row < 0 || row >= SETTINGS.length || value < 0 || value >= SETTINGS[row].length) {
            return;
        }

        Level level = player.level();
        BlockState oldState = level.getBlockState(pos);
        if (!canAdjustState(oldState)) {
            return;
        }

        findStateForType(oldState, SETTINGS[row][value])
                .filter(newState -> !newState.is(oldState.getBlock()))
                .ifPresent(newState -> {
                    replaceState(player, itemStack, pos, oldState, newState);
                    damageClock(player, itemStack);
                });
    }

    public static int rowFor(WeatheringType type) {
        return type.isWaxed() ? 1 : 0;
    }

    public static int valueFor(WeatheringType type) {
        return switch (type) {
            case UNAFFECTED, WAXED -> 0;
            case EXPOSED, WAXED_EXPOSED -> 1;
            case WEATHERED, WAXED_WEATHERED -> 2;
            case OXIDIZED, WAXED_OXIDIZED -> 3;
        };
    }

    public static WeatheringType typeFor(int row, int value) {
        if (row < 0 || row >= SETTINGS.length || value < 0 || value >= SETTINGS[row].length) {
            return WeatheringType.UNAFFECTED;
        }
        return SETTINGS[row][value];
    }

    private static void replaceState(
            ServerPlayer player, ItemStack itemStack, BlockPos pos, BlockState oldState, BlockState newState
    ) {
        CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(player, pos, itemStack);
        OxidizeUtil.applySelectionWeathering(oldState, newState, player.level(), pos,
                PatinaConfig.CONFIG.WEATHER_WHOLE_FLUID_TANK_WITH_TOOLS.get());
        player.level().gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
    }

    private static void damageClock(ServerPlayer player, ItemStack itemStack) {
        if (player.hasInfiniteMaterials()) {
            return;
        }
        // Manually applied instead of hurtAndBreak so that reaching 0 durability never
        // destroys the clock (elytra behaviour); the damage is simply capped at max.
        if (itemStack.getDamageValue() < itemStack.getMaxDamage()) {
            itemStack.setDamageValue(itemStack.getDamageValue() + 1);
        }
    }

    /**
     * Like the elytra, the Patina Clock is never destroyed by the vanilla damage pipeline:
     * external damage stops one point short of the maximum, so an empty clock survives and
     * can simply be recharged.
     */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<Item> onBroken) {
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        return Math.min(amount, Math.max(remaining - 1, 0));
    }

    private static Optional<BlockState> findStateForType(BlockState state, WeatheringType targetType) {
        PatinaBlock patinaBlock = (PatinaBlock) state.getBlock();
        WeatheringType currentType = patinaBlock.getType();
        Holder<Block> current = state.getBlock().builtInRegistryHolder();

        if (currentType.isWaxed()) {
            Optional<Holder<Block>> unwaxed = findKeyByValue(CopperRegistries.getWaxableView(), current);
            if (unwaxed.isEmpty()) {
                return Optional.empty();
            }
            current = unwaxed.get();
        }

        int currentStage = valueFor(currentType);
        for (int i = 0; i < currentStage; i++) {
            Optional<Holder<Block>> previous = findKeyByValue(CopperRegistries.getWeatheringView(), current);
            if (previous.isEmpty()) {
                return Optional.empty();
            }
            current = previous.get();
        }

        int targetStage = valueFor(targetType);
        for (int i = 0; i < targetStage; i++) {
            Holder<Block> next = CopperRegistries.getWeatheringView().get(current);
            if (next == null) {
                return Optional.empty();
            }
            current = next;
        }

        if (targetType.isWaxed()) {
            Holder<Block> waxed = CopperRegistries.getWaxableView().get(current);
            if (waxed == null) {
                return Optional.empty();
            }
            current = waxed;
        }

        return Optional.of(current.value().defaultBlockState());
    }

    private static Optional<Holder<Block>> findKeyByValue(
            Map<Holder<Block>, Holder<Block>> map, Holder<Block> value
    ) {
        return map.entrySet().stream()
                .filter(entry -> entry.getValue().equals(value))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    private static Optional<BlockState> getNext(BlockState state) {
        return WeatheringCopper.getNext(state.getBlock()).map((p_154896_) -> p_154896_.withPropertiesOf(state));
    }
}
