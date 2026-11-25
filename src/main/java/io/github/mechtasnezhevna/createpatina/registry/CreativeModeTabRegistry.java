package io.github.mechtasnezhevna.createpatina.registry;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import io.github.mechtasnezhevna.createpatina.util.WeatheringType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static io.github.mechtasnezhevna.createpatina.CreatePatina.MODID;

public class CreativeModeTabRegistry {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final Supplier<CreativeModeTab> CREATEPATINA_TAB = CREATIVE_MODE_TABS.register("createpatina_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.createpatina"))
                    .icon(BlockRegistry.ITEM_DRAIN_SET.getEntry(WeatheringType.WEATHERED)::asStack)
                    .build()
    );

    public static void register(IEventBus bus) {
        CREATIVE_MODE_TABS.register(bus);
    }

    public static void editPatinaTab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTab() == CREATEPATINA_TAB.get()) {
            for (WeatheringType type : WeatheringType.values()) {
                if (type == WeatheringType.UNAFFECTED) {
                    ItemStack fullBacktank = new ItemStack(AllItems.COPPER_BACKTANK.asItem());
                    fullBacktank.set(AllDataComponents.BACKTANK_AIR, BacktankUtil.maxAirWithoutEnchants());
                    e.accept(fullBacktank, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                    continue;
                }
                e.remove(new ItemStack(ItemRegistry.PLACEABLE_BACKTANKS.get(type).asItem()), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                e.remove(new ItemStack(ItemRegistry.ARMOR_BACKTANKS.get(type).asItem()), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                ItemStack fullBacktank = new ItemStack(ItemRegistry.ARMOR_BACKTANKS.get(type).asItem());
                fullBacktank.set(AllDataComponents.BACKTANK_AIR, BacktankUtil.maxAirWithoutEnchants());
                e.accept(fullBacktank, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            }
            e.remove(new ItemStack(ItemRegistry.INCOMPLETE_PATINA_CLOCK.asItem()),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);

            // Like Create's backtank (which starts without air), the Patina Clock's base
            // components are maxed out so crafted clocks and /give start empty. The creative
            // inventory instead shows a fully charged clock.
            e.remove(new ItemStack(ItemRegistry.PATINA_CLOCK.asItem()),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            ItemStack fullClock = new ItemStack(ItemRegistry.PATINA_CLOCK.asItem());
            fullClock.setDamageValue(0);
            e.accept(fullClock, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);

            insertBefore(e, BlockRegistry.ITEM_DRAIN_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.ITEM_DRAIN);
            insertBefore(e, BlockRegistry.MECHANICAL_PUMP_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.MECHANICAL_PUMP);
            insertBefore(e, BlockRegistry.FLUID_PIPE_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.FLUID_PIPE);
            insertBefore(e, BlockRegistry.COPPER_CASING_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.COPPER_CASING);
            insertBefore(e, BlockRegistry.COPPER_LADDER_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.COPPER_LADDER);
            insertBefore(e, BlockRegistry.COPPER_SCAFFOLD_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.COPPER_SCAFFOLD);
            insertBefore(e, BlockRegistry.COPPER_BARS_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.COPPER_BARS);
            insertBefore(e, BlockRegistry.COPPER_VALVE_HANDLE_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.COPPER_VALVE_HANDLE);
            insertBefore(e, BlockRegistry.FLUID_VALVE_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.FLUID_VALVE);
            insertBefore(e, BlockRegistry.SMART_FLUID_PIPE_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.SMART_FLUID_PIPE);
            insertBefore(e, BlockRegistry.COPPER_TABLE_CLOTH_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.COPPER_TABLE_CLOTH);
            insertBefore(e, BlockRegistry.COPPER_DOOR_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.COPPER_DOOR);
            insertBefore(e, BlockRegistry.STEAM_ENGINE_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.STEAM_ENGINE);
            insertBefore(e, BlockRegistry.STEAM_WHISTLE_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.STEAM_WHISTLE);
            insertBefore(e, BlockRegistry.SPOUT_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.SPOUT);
            insertBefore(e, BlockRegistry.PORTABLE_FLUID_INTERFACE_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.PORTABLE_FLUID_INTERFACE);
            insertBefore(e, BlockRegistry.HOSE_PULLEY_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.HOSE_PULLEY);
            insertBefore(e, BlockRegistry.FLUID_TANK_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.FLUID_TANK);
            insertBefore(e, BlockRegistry.STOCK_LINK_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.STOCK_LINK);
            insertBefore(e, BlockRegistry.DISPLAY_LINK_SET.getEntry(WeatheringType.EXPOSED), AllBlocks.DISPLAY_LINK);
        }
    }



    private static void insertBefore(BuildCreativeModeTabContentsEvent e, ItemProviderEntry<?, ?> existingEntry, ItemProviderEntry<?, ?> newEntry, CreativeModeTab.TabVisibility visibility) {
        e.insertBefore(existingEntry.asStack(), newEntry.asStack(), visibility);
    }

    private static void insertBefore(BuildCreativeModeTabContentsEvent e, ItemProviderEntry<?, ?> existingEntry, ItemProviderEntry<?, ?> newEntry) {
        insertBefore(e, existingEntry, newEntry, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
    }

    private static void insertAfter(BuildCreativeModeTabContentsEvent e, ItemProviderEntry<?, ?> existingEntry, ItemProviderEntry<?, ?> newEntry, CreativeModeTab.TabVisibility visibility) {
        e.insertAfter(existingEntry.asStack(), newEntry.asStack(), visibility);
    }

    private static void insertAfter(BuildCreativeModeTabContentsEvent e, ItemProviderEntry<?, ?> existingEntry, ItemProviderEntry<?, ?> newEntry) {
        insertAfter(e, existingEntry, newEntry, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
    }

}
