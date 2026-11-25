package io.github.mechtasnezhevna.createpatina;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.stress.BlockStressValues;
import io.github.mechtasnezhevna.createpatina.util.WeatheringType;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class PatinaConfig {

    public static final PatinaConfig CONFIG;
    public static final ModConfigSpec SPEC;
    public static final Client CLIENT;
    public static final ModConfigSpec CLIENT_SPEC;

    public final ModConfigSpec.ConfigValue<Boolean> ENABLE_FLUID_INTERFACE_CROSS_MATCHING;
    public final ModConfigSpec.ConfigValue<Boolean> OXIDIZE_WHOLE_FLUID_TANK;
    public final ModConfigSpec.ConfigValue<Boolean> WEATHER_WHOLE_FLUID_TANK_WITH_TOOLS;
    public final ModConfigSpec.ConfigValue<Boolean> IS_RANDOM_TICK_WEATHERING_ENABLED;

    public final ModConfigSpec.ConfigValue<Boolean> ENABLE_OXIDIZED_COMPONENT_STRESS_PENALTY;
    public final ModConfigSpec.ConfigValue<Double> PUMP_STRESS_IMPACT_EXPOSED;
    public final ModConfigSpec.ConfigValue<Double> PUMP_STRESS_IMPACT_WEATHERED;
    public final ModConfigSpec.ConfigValue<Double> PUMP_STRESS_IMPACT_OXIDIZED;
    public final ModConfigSpec.ConfigValue<Integer> PUMP_HEAD_EXPOSED;
    public final ModConfigSpec.ConfigValue<Integer> PUMP_HEAD_WEATHERED;
    public final ModConfigSpec.ConfigValue<Integer> PUMP_HEAD_OXIDIZED;
    public final ModConfigSpec.ConfigValue<Double> STEAM_ENGINE_STRESS_EXPOSED;
    public final ModConfigSpec.ConfigValue<Double> STEAM_ENGINE_STRESS_WEATHERED;
    public final ModConfigSpec.ConfigValue<Double> STEAM_ENGINE_STRESS_OXIDIZED;

    static {
        Pair<PatinaConfig, ModConfigSpec> serverPair = new ModConfigSpec.Builder().configure(PatinaConfig::new);
        Pair<Client, ModConfigSpec> clientPair = new ModConfigSpec.Builder().configure(Client::new);

        CONFIG = serverPair.getLeft();
        SPEC = serverPair.getRight();
        CLIENT = clientPair.getLeft();
        CLIENT_SPEC = clientPair.getRight();
    }

    private PatinaConfig(ModConfigSpec.Builder builder) {

        ENABLE_FLUID_INTERFACE_CROSS_MATCHING = builder
                .translation("createpatina.config.enable_portable_fluid_interface_cross_matching")
                .comment("If true, portable fluid interfaces with different weathering states can be matched to each other.")
                .define("enablePortableFluidInterfaceCrossMatching", true);

        OXIDIZE_WHOLE_FLUID_TANK = builder
                .translation("createpatina.config.oxidize_whole_fluid_tank")
                .comment("If true, natural weathering advances the entire fluid tank multiblock at once, so large tanks no longer split into separate weathered pieces.")
                .define("oxidizeWholeFluidTank", true);

        WEATHER_WHOLE_FLUID_TANK_WITH_TOOLS = builder
                .translation("createpatina.config.weather_whole_fluid_tank_with_tools")
                .comment("If true, waxing, de-waxing or scraping a fluid tank block with a honeycomb, axe or sandpaper (by hand or by a deployer) applies to the entire tank multiblock at once, so large tanks never split apart.")
                .define("weatherWholeFluidTankWithTools", true);

        IS_RANDOM_TICK_WEATHERING_ENABLED = builder
                .translation("createpatina.config.is_random_tick_weathering_enabled")
                .comment("If false, unoxidized copper blocks from Create and the weathering variants added by Create: Patina no longer oxidize on random ticks, so their weathering state can only be changed with tools.")
                .define("IsRandomTickWeatheringEnabled", true);

        ENABLE_OXIDIZED_COMPONENT_STRESS_PENALTY = builder
                .translation("createpatina.config.enable_oxidized_component_stress_penalty")
                .comment("If true, weathering variants of the Mechanical Pump consume more stress and push fluids less far, and weathering variants of the Steam Engine generate less stress, scaling with their oxidation stage. Waxed variants follow their underlying unwaxed stage. While false, the values below are ignored and all weathering variants behave exactly like their unaffected counterpart.")
                .define("enableOxidizedComponentStressPenalty", false);

        PUMP_STRESS_IMPACT_EXPOSED = builder
                .translation("createpatina.config.pump_stress_impact_exposed")
                .comment("The Mechanical Pump's stress impact in SU at the exposed stage. Reference: the unaffected pump consumes 4.0 SU. Applies only while Enable Oxidized Component Stress Penalty is true.")
                .define("pumpStressImpactExposed", 4.4);
        PUMP_STRESS_IMPACT_WEATHERED = builder
                .translation("createpatina.config.pump_stress_impact_weathered")
                .comment("The Mechanical Pump's stress impact in SU at the weathered stage. Reference: the unaffected pump consumes 4.0 SU. Applies only while Enable Oxidized Component Stress Penalty is true.")
                .define("pumpStressImpactWeathered", 5.0);
        PUMP_STRESS_IMPACT_OXIDIZED = builder
                .translation("createpatina.config.pump_stress_impact_oxidized")
                .comment("The Mechanical Pump's stress impact in SU at the oxidized stage. Reference: the unaffected pump consumes 4.0 SU. Applies only while Enable Oxidized Component Stress Penalty is true.")
                .define("pumpStressImpactOxidized", 6.0);

        PUMP_HEAD_EXPOSED = builder
                .translation("createpatina.config.pump_head_exposed")
                .comment("The Mechanical Pump's head at the exposed stage: the maximum height in blocks it can lift fluids, independent of its speed. Reference: the unaffected pump has a head of 16 (Create's default pump range). Applies only while Enable Oxidized Component Stress Penalty is true.")
                .define("pumpHeadExposed", 14);
        PUMP_HEAD_WEATHERED = builder
                .translation("createpatina.config.pump_head_weathered")
                .comment("The Mechanical Pump's head at the weathered stage: the maximum height in blocks it can lift fluids, independent of its speed. Reference: the unaffected pump has a head of 16 (Create's default pump range). Applies only while Enable Oxidized Component Stress Penalty is true.")
                .define("pumpHeadWeathered", 12);
        PUMP_HEAD_OXIDIZED = builder
                .translation("createpatina.config.pump_head_oxidized")
                .comment("The Mechanical Pump's head at the oxidized stage: the maximum height in blocks it can lift fluids, independent of its speed. Reference: the unaffected pump has a head of 16 (Create's default pump range). Applies only while Enable Oxidized Component Stress Penalty is true.")
                .define("pumpHeadOxidized", 10);

        STEAM_ENGINE_STRESS_EXPOSED = builder
                .translation("createpatina.config.steam_engine_stress_exposed")
                .comment("The Steam Engine's stress capacity at the exposed stage (the same unit Create uses; generated stress scales with speed and efficiency). Reference: the unaffected engine has a capacity of 1024. Applies only while Enable Oxidized Component Stress Penalty is true.")
                .define("steamEngineStressExposed", 920.0);
        STEAM_ENGINE_STRESS_WEATHERED = builder
                .translation("createpatina.config.steam_engine_stress_weathered")
                .comment("The Steam Engine's stress capacity at the weathered stage (the same unit Create uses; generated stress scales with speed and efficiency). Reference: the unaffected engine has a capacity of 1024. Applies only while Enable Oxidized Component Stress Penalty is true.")
                .define("steamEngineStressWeathered", 820.0);
        STEAM_ENGINE_STRESS_OXIDIZED = builder
                .translation("createpatina.config.steam_engine_stress_oxidized")
                .comment("The Steam Engine's stress capacity at the oxidized stage (the same unit Create uses; generated stress scales with speed and efficiency). Reference: the unaffected engine has a capacity of 1024. Applies only while Enable Oxidized Component Stress Penalty is true.")
                .define("steamEngineStressOxidized", 665.0);
    }

    public boolean isOxidizedComponentStressPenaltyEnabled() {
        return ENABLE_OXIDIZED_COMPONENT_STRESS_PENALTY.get();
    }

    /**
     * The Mechanical Pump's absolute stress impact in SU for the given weathering type.
     * Returns Create's base value while the penalty is disabled or the type is unaffected.
     * Waxed variants follow their underlying unwaxed stage.
     */
    public double getPumpStressImpact(WeatheringType type) {
        double base = BlockStressValues.getImpact(AllBlocks.MECHANICAL_PUMP.get());
        if (!isOxidizedComponentStressPenaltyEnabled()) {
            return base;
        }
        return switch (underlyingStage(type)) {
            case EXPOSED -> PUMP_STRESS_IMPACT_EXPOSED.get();
            case WEATHERED -> PUMP_STRESS_IMPACT_WEATHERED.get();
            case OXIDIZED -> PUMP_STRESS_IMPACT_OXIDIZED.get();
            default -> base;
        };
    }

    /**
     * The Steam Engine's absolute stress capacity for the given weathering type.
     * Returns Create's base value while the penalty is disabled or the type is unaffected.
     * Waxed variants follow their underlying unwaxed stage.
     */
    public double getSteamEngineStress(WeatheringType type) {
        double base = BlockStressValues.getCapacity(AllBlocks.STEAM_ENGINE.get());
        if (!isOxidizedComponentStressPenaltyEnabled()) {
            return base;
        }
        return switch (underlyingStage(type)) {
            case EXPOSED -> STEAM_ENGINE_STRESS_EXPOSED.get();
            case WEATHERED -> STEAM_ENGINE_STRESS_WEATHERED.get();
            case OXIDIZED -> STEAM_ENGINE_STRESS_OXIDIZED.get();
            default -> base;
        };
    }

    /**
     * The Mechanical Pump's head for the given weathering type: the maximum height in blocks it
     * can lift fluids (its effective range), independent of its speed. The mixin only consults this
     * while the penalty is enabled; the unaffected stage keeps Create's global pump range
     * ({@code globalRange}), and while disabled every stage keeps it too.
     * Waxed variants follow their underlying unwaxed stage.
     */
    public int getPumpHead(WeatheringType type, int globalRange) {
        if (!isOxidizedComponentStressPenaltyEnabled()) {
            return globalRange;
        }
        return switch (underlyingStage(type)) {
            case EXPOSED -> PUMP_HEAD_EXPOSED.get();
            case WEATHERED -> PUMP_HEAD_WEATHERED.get();
            case OXIDIZED -> PUMP_HEAD_OXIDIZED.get();
            default -> globalRange;
        };
    }

    private WeatheringType underlyingStage(WeatheringType type) {
        WeatheringType unwaxed = type.getUnWaxed();
        return unwaxed == null ? type : unwaxed;
    }

    public static class Client {

        public final ModConfigSpec.ConfigValue<Boolean> COLLAPSE_PATINA_SETS_IN_JEI;

        private Client(ModConfigSpec.Builder builder) {
            COLLAPSE_PATINA_SETS_IN_JEI = builder
                    .translation("createpatina.config.collapse_patina_sets_in_jei")
                    .comment("If true, JEI shows each PatinaSet as its unaffected block with an interactive variant popup.")
                    .worldRestart()
                    .define("collapsePatinaSetsInJei", false);
        }
    }

}
