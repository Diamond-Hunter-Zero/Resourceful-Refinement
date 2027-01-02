package com.resourceful_refinement.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ServerConfig {
    /** Upper bound for every stress impact / capacity entry */
    public static final int MAX_STRESS = 65536;

    public static final ModConfigSpec.Builder CONFIG_BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue DEBUG_RECIPE_SELECTION;

    public static final ModConfigSpec.IntValue BUILDABLE_WELD_INTERVAL;
    public static final ModConfigSpec.IntValue BUILDABLE_CONVERSION_GRACE;
    public static final ModConfigSpec.IntValue BUILDABLE_PLACEMENT_REACH;

    public static final ModConfigSpec.DoubleValue CHILLED_COOLANT_CONSUMPTION;
    public static final ModConfigSpec.DoubleValue COOLED_COOLANT_CONSUMPTION;
    public static final ModConfigSpec.DoubleValue PASSIVE_COOLANT_CONSUMPTION;
    public static final ModConfigSpec.DoubleValue HEATED_COOLANT_CONSUMPTION;
    public static final ModConfigSpec.DoubleValue SUPERHEATED_COOLANT_CONSUMPTION;

    public static final ModConfigSpec.BooleanValue GLARE_DEBUG_LOGGING;
    public static final ModConfigSpec.IntValue GLARE_LOS_CHECKS_PER_TICK;
    public static final ModConfigSpec.IntValue GLARE_LINK_SYNC_INTERVAL;
    public static final ModConfigSpec.IntValue GLARE_LUX_HISTORY_SAMPLE_INTERVAL;
    public static final ModConfigSpec.IntValue GLARE_LUX_HISTORY_SAMPLES;
    public static final ModConfigSpec.IntValue GLARE_TELEMETRY_TERMINAL_LUX;
    public static final ModConfigSpec.IntValue PUG_TANK_CAPACITY_MB;
    public static final ModConfigSpec.IntValue PUG_BASE_FUEL_MB;
    public static final ModConfigSpec.IntValue PUG_FUEL_PER_STEP_MB;
    public static final ModConfigSpec.IntValue PUG_FUEL_STEP_BLOCKS;
    public static final ModConfigSpec.IntValue PUG_CROSS_DIMENSION_FUEL_MB;
    public static final ModConfigSpec.IntValue PUG_BASE_TRAVEL_TICKS;
    public static final ModConfigSpec.IntValue PUG_TRAVEL_TICKS_PER_STEP;
    public static final ModConfigSpec.IntValue PUG_TRAVEL_STEP_BLOCKS;
    public static final ModConfigSpec.IntValue PUG_CROSS_DIMENSION_TRAVEL_TICKS;
    public static final ModConfigSpec.BooleanValue RESEARCH_ENABLED;
    public static final ModConfigSpec.BooleanValue RESEARCH_GLOBAL_UNLOCKS;
    public static final ModConfigSpec.IntValue RESEARCH_TERMINAL_CYCLE_TICKS;
    public static final ModConfigSpec.BooleanValue PUG_LAUNCHPAD_CHUNK_LOADING;

    public static final ModConfigSpec.BooleanValue CHUNK_LOADERS_ENABLED;
    public static final ModConfigSpec.IntValue BASIC_CHUNK_LOADER_RADIUS;
    public static final ModConfigSpec.IntValue ADVANCED_CHUNK_LOADER_RADIUS;

    public static final ModConfigSpec.IntValue LIQUID_LUCK_BASE;
    public static final ModConfigSpec.IntValue LIQUID_LUCK_INCREMENT_RATE;

    public static final ModConfigSpec.DoubleValue ADVANCED_PUMP_STRENGTH;

    public static final ModConfigSpec.IntValue GLARE_EMITTER_RPM;
    public static final ModConfigSpec.IntValue GLARE_EMITTER_STRESS;
    public static final ModConfigSpec.IntValue GLARE_EMITTER_LUX;
    public static final ModConfigSpec.IntValue KINETIC_RECEIVER_RPM;
    public static final ModConfigSpec.IntValue KINETIC_RECEIVER_CAPACITY;
    public static final ModConfigSpec.IntValue KINETIC_RECEIVER_LUX;

    public static final ModConfigSpec.IntValue REFINERY_STRESS;
    public static final ModConfigSpec.IntValue FRACKING_STRESS;
    public static final ModConfigSpec.IntValue SIEVE_STRESS;
    public static final ModConfigSpec.IntValue FORGE_STRESS;
    public static final ModConfigSpec.IntValue ADVANCED_PUMP_STRESS;
    public static final ModConfigSpec.IntValue MILKING_STATION_STRESS;
    public static final ModConfigSpec.IntValue BUCKET_EXCAVATOR_STRESS;
    public static final ModConfigSpec.IntValue CYCLOTRON_STRESS;
    public static final ModConfigSpec.IntValue TESLA_COIL_STRESS;
    public static final ModConfigSpec.IntValue MECHANICAL_STAMPER_STRESS;
    public static final ModConfigSpec.IntValue CONVEYOR_ROTATOR_STRESS;
    public static final ModConfigSpec.IntValue BASIC_CHUNK_LOADER_STRESS;
    public static final ModConfigSpec.IntValue ADVANCED_CHUNK_LOADER_STRESS;
    public static final ModConfigSpec.IntValue BUCKET_EXCAVATOR_MIN_RPM;
    public static final ModConfigSpec.IntValue CHUNK_LOADER_MIN_RPM;
    public static final ModConfigSpec.IntValue DRILL_PYLON_MIN_RPM;
    public static final ModConfigSpec.IntValue FRACKING_PUMP_BASE_RPM;
    public static final ModConfigSpec.IntValue FRACKING_PUMP_RPM_PER_RING;
    public static final ModConfigSpec.IntValue DRILL_PYLON_HEAD_STRESS;
    public static final ModConfigSpec.IntValue DRILL_PYLON_STRESS;

    public static final ModConfigSpec.IntValue RESONATOR_SCAN_RADIUS_BASE_CHUNKS;
    public static final ModConfigSpec.IntValue RESONATOR_SCAN_RADIUS_LOW_CHUNKS;
    public static final ModConfigSpec.IntValue RESONATOR_SCAN_RADIUS_MID_CHUNKS;
    public static final ModConfigSpec.IntValue RESONATOR_SCAN_RADIUS_HIGH_CHUNKS;
    public static final ModConfigSpec.IntValue RESONATOR_PING_RANGE_CHUNKS;
    public static final ModConfigSpec.IntValue RESONATOR_PING_CHARGE_COST;

    public static final ModConfigSpec.IntValue HOVERPACK_LAUNCH_CHARGE_COST;
    public static final ModConfigSpec.DoubleValue HOVERPACK_LAUNCH_VERTICAL;
    public static final ModConfigSpec.DoubleValue HOVERPACK_LAUNCH_FORWARD_GROUND;
    public static final ModConfigSpec.DoubleValue HOVERPACK_LAUNCH_FORWARD_AIR;
    public static final ModConfigSpec.DoubleValue HOVERPACK_GRADE_THRUST_STEP;

    public static final ModConfigSpec.IntValue RAILGUN_CHARGE_COST;
    public static final ModConfigSpec.DoubleValue RAILGUN_RANGE;
    public static final ModConfigSpec.DoubleValue RAILGUN_DAMAGE;

    public static final ModConfigSpec.IntValue EXPLOSIVE_LURE_HITS;


    static {
        /*CONFIG_BUILDER.push("Config Section 1");
        EXAMPLE_SETTING = CONFIG_BUILDER
                .comment("Defines a server-side setting (Value between 1 and 100)")
                .defineInRange("exampleSetting", 20, 1, 100);
        CONFIG_BUILDER.pop();*/


        // Coolant Consumption
        CONFIG_BUILDER.push("Radiator Parameters");

        CHILLED_COOLANT_CONSUMPTION = CONFIG_BUILDER
                .comment("The rate at which Chilled conduction fluids are consumed (Value between 0 and 1000)")
                .comment("Decimal values below 1 will be treated as percentile chances to consume 1 mb")
                .defineInRange("chilled_coolant_consumption", 0.25f, 0f, 1000f);

        COOLED_COOLANT_CONSUMPTION = CONFIG_BUILDER
                .comment("The rate at which Cooled conduction fluids are consumed (Value between 0 and 1000)")
                .comment("Decimal values below 1 will be treated as percentile chances to consume 1 mb")
                .defineInRange("cooled_coolant_consumption", 1f, 0f, 1000f);

        PASSIVE_COOLANT_CONSUMPTION = CONFIG_BUILDER
                .comment("The rate at which Passive conduction fluids are consumed (Value between 0 and 1000)")
                .comment("Decimal values below 1 will be treated as percentile chances to consume 1 mb")
                .defineInRange("passive_coolant_consumption", 0.35f, 0f, 1000f);

        HEATED_COOLANT_CONSUMPTION = CONFIG_BUILDER
                .comment("The rate at which Heated conduction fluids are consumed (Value between 0 and 1000)")
                .comment("Decimal values below 1 will be treated as percentile chances to consume 1 mb")
                .defineInRange("heated_coolant_consumption", 0.4f, 0f, 1000f);

        SUPERHEATED_COOLANT_CONSUMPTION = CONFIG_BUILDER
                .comment("The rate at which Superheated conduction fluids are consumed (Value between 0 and 1000)")
                .comment("Decimal values below 1 will be treated as percentile chances to consume 1 mb")
                .defineInRange("superheated_coolant_consumption", 0.8f, 0f, 1000f);

        CONFIG_BUILDER.pop();


        // GLARE Parameters
        CONFIG_BUILDER.push("GLARE Networks");
        GLARE_DEBUG_LOGGING = CONFIG_BUILDER
                .comment("Logs GLARE topology, reconciliation, and line-of-sight mutations for diagnostics")
                .define("debug_logging", false);
        GLARE_LOS_CHECKS_PER_TICK = CONFIG_BUILDER
                .comment("Maximum GLARE links examined for line-of-sight changes per dimension tick")
                .defineInRange("los_checks_per_tick", 32, 1, 4096);
        GLARE_LINK_SYNC_INTERVAL = CONFIG_BUILDER
                .comment("Ticks between GLARE link render synchronization packets")
                .defineInRange("link_sync_interval", 20, 1, 200);
        GLARE_LUX_HISTORY_SAMPLE_INTERVAL = CONFIG_BUILDER
                .comment("Ticks between GLARE network Lux history samples")
                .defineInRange("lux_history_sample_interval", 40, 1, 20 * 60);
        GLARE_LUX_HISTORY_SAMPLES = CONFIG_BUILDER
                .comment("Maximum Lux history samples retained per GLARE network")
                .defineInRange("lux_history_samples", 16, 1, 256);
        CONFIG_BUILDER.pop();


        // PUG Parameters
        CONFIG_BUILDER.push("PUG Logistics");
        PUG_TANK_CAPACITY_MB = CONFIG_BUILDER
                .comment("Launchpad fuel tank capacity in millibuckets")
                .defineInRange("tank_capacity_mb", 16_000, 1_000, 1_000_000);
        PUG_BASE_FUEL_MB = CONFIG_BUILDER
                .comment("Fuel charged for every launch before distance and dimension costs")
                .defineInRange("base_fuel_mb", 500, 0, 1_000_000);
        PUG_FUEL_PER_STEP_MB = CONFIG_BUILDER
                .comment("Fuel charged for each started distance step")
                .defineInRange("fuel_per_step_mb", 500, 0, 1_000_000);
        PUG_FUEL_STEP_BLOCKS = CONFIG_BUILDER
                .comment("Horizontal blocks in one fuel distance step")
                .defineInRange("fuel_step_blocks", 1_000, 1, 30_000_000);
        PUG_CROSS_DIMENSION_FUEL_MB = CONFIG_BUILDER
                .comment("Additional fuel charged when source and destination dimensions differ")
                .defineInRange("cross_dimension_fuel_mb", 2_000, 0, 1_000_000);
        PUG_BASE_TRAVEL_TICKS = CONFIG_BUILDER
                .comment("Base flight duration in ticks (400 ticks = 20 seconds)")
                .defineInRange("base_travel_ticks", 400, 0, Integer.MAX_VALUE);
        PUG_TRAVEL_TICKS_PER_STEP = CONFIG_BUILDER
                .comment("Ticks added for each started travel distance step")
                .defineInRange("travel_ticks_per_step", 20, 0, Integer.MAX_VALUE);
        PUG_TRAVEL_STEP_BLOCKS = CONFIG_BUILDER
                .comment("Horizontal blocks in one travel-time distance step")
                .defineInRange("travel_step_blocks", 50, 1, 30_000_000);
        PUG_CROSS_DIMENSION_TRAVEL_TICKS = CONFIG_BUILDER
                .comment("Additional flight duration when dimensions differ (2400 ticks = 120 seconds)")
                .defineInRange("cross_dimension_travel_ticks", 2_400, 0, Integer.MAX_VALUE);
        PUG_LAUNCHPAD_CHUNK_LOADING = CONFIG_BUILDER
                .comment("Whether assembled Launchpads force-load (and tick) every chunk their 3x3 footprint covers")
                .comment("When disabled, PUGs still launch to unloaded pads; arrivals wait in the queue until the")
                .comment("destination pad is loaded by a nearby player")
                .define("launchpad_chunk_loading", true);
        CONFIG_BUILDER.pop();

        CONFIG_BUILDER.push("Research System");
        RESEARCH_ENABLED = CONFIG_BUILDER
                .comment("Whether research nodes lock recipes. Does nothing without a datapack that adds research nodes")
                .define("research.enabled", true);
        RESEARCH_GLOBAL_UNLOCKS = CONFIG_BUILDER
                .comment("Share research between every player, so that anyone can use any Research Terminal. Rewards are still claimed by each player")
                .define("research.global_unlocks", false);
        RESEARCH_TERMINAL_CYCLE_TICKS = CONFIG_BUILDER
                .comment("Ticks required for a Research Terminal to process one item or one bucket of fluid")
                .defineInRange("research.terminal_cycle_ticks", 1200, 1, Integer.MAX_VALUE);
        CONFIG_BUILDER.pop();

        // Chunk Loaders
        CONFIG_BUILDER.push("Chunk Loaders");
        CHUNK_LOADERS_ENABLED = CONFIG_BUILDER
                .comment("Whether the Basic and Advanced Chunk Loaders force-load chunks at all")
                .comment("When disabled they never become operational, consume no fuel or Lux, and say so in their tooltips")
                .define("chunk_loaders_enabled", true);
        BASIC_CHUNK_LOADER_RADIUS = CONFIG_BUILDER
                .comment("Chunk radius around a Basic Chunk Loader that it keeps loaded (1 = a 3x3 chunk area)")
                .defineInRange("basic_chunk_loader_radius", 1, 0, 8);
        ADVANCED_CHUNK_LOADER_RADIUS = CONFIG_BUILDER
                .comment("Chunk radius around an Advanced Chunk Loader that it keeps loaded (2 = a 5x5 chunk area)")
                .defineInRange("advanced_chunk_loader_radius", 2, 0, 8);
        CONFIG_BUILDER.pop();


        // Coating Parameters
        CONFIG_BUILDER.push("Coating Parameters");

        LIQUID_LUCK_BASE = CONFIG_BUILDER
                .comment("The base enchantment power Liquid Luck coatings set on a tool (Value between 0 and 256)")
                .defineInRange("liquid_luck_base", 2, 0, 256);

        LIQUID_LUCK_INCREMENT_RATE = CONFIG_BUILDER
                .comment("The amount by which Liquid Luck coatings increase existing enchantment power, if the existing enchantment is above the base value (Value between 0 and 256)")
                .defineInRange("liquid_luck_increment_rate", 1, 0, 256);

        CONFIG_BUILDER.pop();


        // Kinetic Parameters
        CONFIG_BUILDER.push("Kinetics");

        ADVANCED_PUMP_STRENGTH = CONFIG_BUILDER
                .comment("The pumping-distance multiplier for the Advanced Pump (Value between 0 and 1000)")
                .defineInRange("advanced_pump_strength", 2f, 0f, 1000f);


        // GLARE Lux Allocations
        GLARE_EMITTER_RPM = CONFIG_BUILDER
                .comment("The rotation speed (RPM) a GLARE Emitter requires to operate, (Value between 1 and 4096)")
                .comment("The total SU required by an emitter should be equal to or greater than the total SU producible by the maximum number of Kinetic Receivers it can support")
                .comment("(i.e. EMITTER_RPM * EMITTER_STRESS >= (RECEIVER_RPM * RECEIVER_CAPACITY * EMITTER_LUX) / RECEIVER_LUX)")
                .defineInRange("glare_emitter_rpm", 32, 1, 4096);

        GLARE_EMITTER_STRESS = CONFIG_BUILDER
                .comment("The stress capacity a GLARE Emitter consumes while powered, (Value between 1 and 65536)")
                .defineInRange("glare_emitter_stress", 64, 1, MAX_STRESS);

        GLARE_EMITTER_LUX = CONFIG_BUILDER
                .comment("The amount of Lux a GLARE Emitter produces when operational (Value between 0 and 1000000)")
                .defineInRange("glare_emitter_lux", 16, 0, 1000000);

        KINETIC_RECEIVER_RPM = CONFIG_BUILDER
                .comment("The rotation speed (RPM) a GLARE Kinetic Receiver outputs on its back face while powered (Value between 0 and 4096)")
                .defineInRange("kinetic_receiver_rpm", 32, 0, 4096);

        KINETIC_RECEIVER_CAPACITY = CONFIG_BUILDER
                .comment("The stress capacity multiplier a GLARE Kinetic Receiver provides while powered, (Value between 1 and 65536)")
                .defineInRange("kinetic_receiver_stress", 4, 1, MAX_STRESS);

        KINETIC_RECEIVER_LUX = CONFIG_BUILDER
                .comment("The amount of Lux a GLARE Kinetic Receiver allocates from its network to run (Value between 0 and 1000000)")
                .defineInRange("kinetic_receiver_lux", 1, 0, 1000000);

        // Machine Minimum Speeds
        BUCKET_EXCAVATOR_MIN_RPM = CONFIG_BUILDER
                .comment("The minimum rotation speed (RPM) a Bucket Excavator requires to operate (Value between 1 and 4096)")
                .comment("Speeds above this scale the excavation rate proportionally")
                .defineInRange("bucket_excavator_min_rpm", 128, 1, 4096);

        CHUNK_LOADER_MIN_RPM = CONFIG_BUILDER
                .comment("The minimum rotation speed (RPM) Basic and Advanced Chunk Loaders require to operate (Value between 1 and 4096)")
                .defineInRange("chunk_loader_min_rpm", 64, 1, 4096);

        DRILL_PYLON_MIN_RPM = CONFIG_BUILDER
                .comment("The minimum rotation speed (RPM) a Drill Pylon (assembled or standalone head) requires to operate (Value between 1 and 4096)")
                .defineInRange("drill_pylon_min_rpm", 64, 1, 4096);

        FRACKING_PUMP_BASE_RPM = CONFIG_BUILDER
                .comment("The minimum rotation speed (RPM) a Fracking Pump with a single ring requires to operate (Value between 1 and 4096)")
                .comment("Required RPM = base_rpm + (rings - 1) * rpm_per_ring")
                .defineInRange("fracking_pump_base_rpm", 64, 1, 4096);

        FRACKING_PUMP_RPM_PER_RING = CONFIG_BUILDER
                .comment("The additional rotation speed (RPM) a Fracking Pump requires for each ring beyond the first (Value between 0 and 4096)")
                .defineInRange("fracking_pump_rpm_per_ring", 64, 0, 4096);

        // Machine Stress Impacts
        REFINERY_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Refinery per RPM, (Value between 0 and 65536)")
                .defineInRange("refinery_stress", 12, 0, MAX_STRESS);

        FRACKING_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Fracking Pump per RPM, (Value between 0 and 65536)")
                .defineInRange("fracking_pump_stress", 16, 0, MAX_STRESS);

        SIEVE_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Mechanical Fluid Sieve per RPM, (Value between 0 and 65536)")
                .defineInRange("mechanical_sieve_stress", 4, 0, MAX_STRESS);

        FORGE_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Mechanical Forge Mould per RPM, (Value between 0 and 65536)")
                .defineInRange("mechanical_forge_mould_stress", 8, 0, MAX_STRESS);

        ADVANCED_PUMP_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Advanced Pump per RPM, (Value between 0 and 65536)")
                .defineInRange("advanced_pump_stress", 8, 0, MAX_STRESS);

        MILKING_STATION_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Milking Station per RPM, (Value between 0 and 65536)")
                .defineInRange("milking_station_stress", 4, 0, MAX_STRESS);

        BUCKET_EXCAVATOR_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Bucket Excavator per RPM, (Value between 0 and 65536)")
                .defineInRange("bucket_excavator_stress", 16, 0, MAX_STRESS);

        CYCLOTRON_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Cyclotron per RPM, (Value between 0 and 65536)")
                .defineInRange("cyclotron_stress", 32, 0, MAX_STRESS);

        TESLA_COIL_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Tesla Coil per RPM, (Value between 0 and 65536)")
                .defineInRange("tesla_coil_stress", 4, 0, MAX_STRESS);

        MECHANICAL_STAMPER_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Mechanical Stamper per RPM, (Value between 0 and 65536)")
                .defineInRange("mechanical_stamper_stress", 4, 0, MAX_STRESS);

        CONVEYOR_ROTATOR_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Conveyor Rotator per RPM, (Value between 0 and 65536)")
                .defineInRange("conveyor_rotator_stress", 2, 0, MAX_STRESS);

        BASIC_CHUNK_LOADER_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Basic Chunk Loader per RPM, (Value between 0 and 65536)")
                .defineInRange("basic_chunk_loader_stress", 16, 0, MAX_STRESS);

        ADVANCED_CHUNK_LOADER_STRESS = CONFIG_BUILDER
                .comment("The stress impact of the Advanced Chunk Loader per RPM, (Value between 0 and 65536)")
                .defineInRange("advanced_chunk_loader_stress", 32, 0, MAX_STRESS);

        DRILL_PYLON_HEAD_STRESS = CONFIG_BUILDER
                .comment("The stress impact of an unassembled (standalone) Drill Pylon Head, (Value between 0 and 65536)")
                .defineInRange("drill_pylon_head_stress", 16, 0, MAX_STRESS);

        DRILL_PYLON_STRESS = CONFIG_BUILDER
                .comment("The total stress impact of an assembled Drill Pylon, (Value between 0 and 65536)")
                .comment("Split evenly across its two kinetic inputs (each takes this value / 2); use an even value, such as a power of 2")
                .defineInRange("drill_pylon_stress", 32, 0, MAX_STRESS);

        GLARE_TELEMETRY_TERMINAL_LUX = CONFIG_BUILDER
                .comment("The amount of Lux a GLARE Telemetry Terminal allocates from its network to operate (Value between 0 and 1000000)")
                .defineInRange("telemetry_terminal_lux", 1, 0, 1000000);

        CONFIG_BUILDER.pop();


        // Resource Resonator Parameters
        CONFIG_BUILDER.push("Resource Resonator");
        CONFIG_BUILDER.comment("Maximum radius, in chunks, the Resource Resonator predicts world-generation features within.",
                "The effective radius is set by the installed Prism Cell's grade; larger values scan a wider area per",
                "press but return more pins (Value between 1 and 512)");
        RESONATOR_SCAN_RADIUS_BASE_CHUNKS = CONFIG_BUILDER
                .comment("Scan radius with no Prism Cell installed (scanning still works, at reduced range)")
                .defineInRange("scan_radius_base_chunks", 8, 1, 512);
        RESONATOR_SCAN_RADIUS_LOW_CHUNKS = CONFIG_BUILDER
                .comment("Scan radius with a Low-Grade Prism Cell installed")
                .defineInRange("scan_radius_low_chunks", 16, 1, 512);
        RESONATOR_SCAN_RADIUS_MID_CHUNKS = CONFIG_BUILDER
                .comment("Scan radius with a Mid-Grade Prism Cell installed")
                .defineInRange("scan_radius_mid_chunks", 32, 1, 512);
        RESONATOR_SCAN_RADIUS_HIGH_CHUNKS = CONFIG_BUILDER
                .comment("Scan radius with a High-Grade (or Creative) Prism Cell installed")
                .defineInRange("scan_radius_high_chunks", 48, 1, 512);
        RESONATOR_PING_RANGE_CHUNKS = CONFIG_BUILDER
                .comment("Maximum distance, in chunks, from a Resource Resonator at which a radar pin may deploy a",
                        "Ping Beacon. The target chunk must also be loaded (Value between 1 and 512)")
                .defineInRange("ping_range_chunks", 10, 1, 512);
        RESONATOR_PING_CHARGE_COST = CONFIG_BUILDER
                .comment("Prism Cell charge consumed each time the Resource Resonator deploys a Ping Beacon.",
                        "With no installed cell, or insufficient charge, the ping fails (Value between 0 and 1000000)")
                .defineInRange("ping_charge_cost", 1000, 0, 1_000_000);
        CONFIG_BUILDER.pop();


        // Hoverpack Parameters
        CONFIG_BUILDER.push("Hoverpack");
        HOVERPACK_LAUNCH_CHARGE_COST = CONFIG_BUILDER
                .comment("Prism Cell charge consumed by each Hoverpack launch. With no installed cell, or insufficient",
                        "charge, the launch fails (Value between 0 and 1000000)")
                .defineInRange("launch_charge_cost", 250, 0, 1_000_000);
        HOVERPACK_LAUNCH_VERTICAL = CONFIG_BUILDER
                .comment("Upward velocity (blocks/tick) applied by a ground launch, before grade scaling.",
                        "Grade scaling multiplies this (Value between 0 and 10)")
                .defineInRange("launch_vertical_impulse", 1.1, 0.0, 10.0);
        HOVERPACK_LAUNCH_FORWARD_GROUND = CONFIG_BUILDER
                .comment("Forward velocity (blocks/tick) along the look vector added by a ground launch, before grade",
                        "scaling (Value between 0 and 10)")
                .defineInRange("launch_forward_ground", 0.35, 0.0, 10.0);
        HOVERPACK_LAUNCH_FORWARD_AIR = CONFIG_BUILDER
                .comment("Scalar on the firework-style forward boost applied when launching while already gliding,",
                        "before grade scaling. 1.0 matches a vanilla firework rocket (Value between 0 and 10)")
                .defineInRange("launch_forward_air", 1.0, 0.0, 10.0);
        HOVERPACK_GRADE_THRUST_STEP = CONFIG_BUILDER
                .comment("Cumulative thrust increase per Prism Cell grade above Low (Low x1, Mid x(1+step),",
                        "High/Creative x(1+step)^2). Default 0.25 = +25% per grade (Value between 0 and 4)")
                .defineInRange("grade_thrust_step", 0.25, 0.0, 4.0);
        CONFIG_BUILDER.pop();


        // Railgun Parameters
        CONFIG_BUILDER.push("Railgun");
        RAILGUN_CHARGE_COST = CONFIG_BUILDER
                .comment("Prism Cell charge consumed by each Railgun shot. With no installed cell, or insufficient",
                        "charge, the Railgun will not charge (Value between 0 and 1000000)")
                .defineInRange("charge_cost", 500, 0, 1_000_000);
        RAILGUN_RANGE = CONFIG_BUILDER
                .comment("Maximum beam length in blocks. A shot that hits no block within this distance ends at it",
                        "(Value between 4 and 256)")
                .defineInRange("range", 32.0, 4.0, 256.0);
        RAILGUN_DAMAGE = CONFIG_BUILDER
                .comment("Damage dealt to each living entity on the beam, per pulse. The beam pulses on firing and",
                        "every 0.25s after, for 1s (Value between 0 and 1000)")
                .defineInRange("damage", 3.0, 0.0, 1000.0);
        CONFIG_BUILDER.pop();


        // Buildables
        CONFIG_BUILDER.push("Buildables");

        BUILDABLE_WELD_INTERVAL = CONFIG_BUILDER
                .comment("Ticks a player welds for each item added to a frame (Value between 1 and 200)")
                .defineInRange("weld_interval", 4, 1, 200);
        BUILDABLE_CONVERSION_GRACE = CONFIG_BUILDER
                .comment("Ticks for which players can't break a frame after it replaces a broken machine, so that one long",
                        "click doesn't destroy both (Value between 0 and 200)")
                .defineInRange("conversion_grace", 10, 0, 200);
        BUILDABLE_PLACEMENT_REACH = CONFIG_BUILDER
                .comment("How many blocks away players can place frames with the Build Tool (Value between 4 and 128)")
                .defineInRange("placement_reach", 32, 4, 128);
        CONFIG_BUILDER.pop();


        // Lure Parameters
        CONFIG_BUILDER.push("Lures");
        EXPLOSIVE_LURE_HITS = CONFIG_BUILDER
                .comment("How many hits an Explosive Lure takes to detonate, counting the one that sets it off (Value between 1 and 100)")
                .defineInRange("explosive_lure_hits", 2, 1, 100);
        CONFIG_BUILDER.pop();


        // Debug
        CONFIG_BUILDER.push("Debug");

        DEBUG_RECIPE_SELECTION = CONFIG_BUILDER
                .comment("Logs every machine recipe lookup with all matching candidates and the chosen recipe")
                .comment("Verbose - enable only while diagnosing recipe conflicts")
                .define("debug_recipe_selection", false);

        CONFIG_BUILDER.pop();


        // Build config
        SPEC = CONFIG_BUILDER.build();
    }

    /** Reads a config value, falling back to its default before the server config has loaded (e.g. item tooltips at startup) */
    public static int getOrDefault(ModConfigSpec.IntValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static boolean getOrDefault(ModConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }
}
