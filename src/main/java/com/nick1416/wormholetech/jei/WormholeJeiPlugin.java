package com.nick1416.wormholetech.jei;

import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.registry.Registration;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.IJeiHelpers;
import mezz.jei.api.IJeiRuntime;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

@JEIPlugin
public class WormholeJeiPlugin implements IModPlugin {
    private static IJeiRuntime RUNTIME;

    /** Opens JEI's recipe (uses=false) or uses (uses=true) view for the stack. Only call when JEI is loaded. */
    public static void showRecipes(ItemStack stack, boolean uses) {
        if (RUNTIME == null || stack.isEmpty()) return;
        RUNTIME.getRecipesGui().show(RUNTIME.getRecipeRegistry().createFocus(
                uses ? mezz.jei.api.recipe.IFocus.Mode.INPUT : mezz.jei.api.recipe.IFocus.Mode.OUTPUT, stack));
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        IJeiHelpers helpers = registry.getJeiHelpers();
        IGuiHelper guiHelper = helpers.getGuiHelper();
        registry.addRecipeCategories(new ExplosionRefineCategory(guiHelper));
        registry.addRecipeCategories(new OreDropCategory(guiHelper));
        registry.addRecipeCategories(new HighEnergyRefineCategory(guiHelper));
        registry.addRecipeCategories(new QuantumAssemblyCategory(guiHelper));
        if (com.nick1416.wormholetech.pressurizer.PressurizerRecipe.hasAluminum())
            registry.addRecipeCategories(new PressurizerCategory(guiHelper));
    }

    @Override
    public void register(IModRegistry registry) {
        for (Item legacy : new Item[] { Registration.DERELICT_COORDINATES, Registration.INTERGALACTIC_COORDINATES })
            registry.getJeiHelpers().getIngredientBlacklist().addIngredientToBlacklist(new ItemStack(legacy));
        for (Item hide : com.nick1416.wormholetech.mode.Fallbacks.hidden())
            registry.getJeiHelpers().getIngredientBlacklist().addIngredientToBlacklist(new ItemStack(hide));
        for (com.nick1416.wormholetech.drone.DroneProgram p : com.nick1416.wormholetech.drone.DroneProgram.VALUES) {
            if (!p.isAvailable()) {
                registry.getJeiHelpers().getIngredientBlacklist().addIngredientToBlacklist(new ItemStack(Registration.XENOLITH_CHIP, 1, p.ordinal()));
                if (p.isMiner()) registry.getJeiHelpers().getIngredientBlacklist().addIngredientToBlacklist(new ItemStack(Registration.ITEM_MINER_DRONE, 1, p.ordinal()));
            }
        }

        registry.handleRecipes(ExplosionRefineRecipe.class, ExplosionRefineWrapper::new, ExplosionRefineCategory.UID);
        registry.addRecipes(ExplosionRefineRecipe.createRecipes(), ExplosionRefineCategory.UID);

        registry.handleRecipes(OreDropRecipe.class, OreDropWrapper::new, OreDropCategory.UID);
        registry.addRecipes(OreDropRecipe.createRecipes(), OreDropCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(Registration.UNSTABLE_NAQUADAH_BLOCK), OreDropCategory.UID);

        if (com.nick1416.wormholetech.pressurizer.PressurizerRecipe.hasAluminum()) {
            registry.handleRecipes(PressurizerCategory.Wrapper.class, w -> w, PressurizerCategory.UID);
            registry.addRecipes(PressurizerCategory.recipes(), PressurizerCategory.UID);
            registry.addRecipeCatalyst(new ItemStack(Registration.PRESSURIZER), PressurizerCategory.UID);
            registry.addRecipeClickArea(com.nick1416.wormholetech.pressurizer.GuiPressurizer.class, 117, 36, 24, 16, PressurizerCategory.UID);
            info(registry, Registration.ITEM_PRESSURIZER, "hydrothermal_pressurizer", 2);
        }

        registry.handleRecipes(HighEnergyRefineRecipe.class, HighEnergyRefineWrapper::new, HighEnergyRefineCategory.UID);
        registry.addRecipes(HighEnergyRefineRecipe.createRecipes(), HighEnergyRefineCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(Registration.HIGH_ENERGY_REFINER), HighEnergyRefineCategory.UID);
        registry.handleRecipes(com.nick1416.wormholetech.assembly.QuantumAssemblyRecipes.Recipe.class,
                QuantumAssemblyWrapper::new, QuantumAssemblyCategory.UID);
        registry.addRecipes(com.nick1416.wormholetech.assembly.QuantumAssemblyRecipes.all(), QuantumAssemblyCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(Registration.QUANTUM_ASSEMBLY_CONTROLLER), QuantumAssemblyCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(Registration.QUANTUM_ASSEMBLY_FRAME), QuantumAssemblyCategory.UID);
        registry.addRecipeClickArea(com.nick1416.wormholetech.assembly.GuiQuantumAssembly.class, 72, 46, 52, 10,
                QuantumAssemblyCategory.UID);
        for (Item item : new Item[] { Registration.ITEM_QUANTUM_ASSEMBLY_CONTROLLER, Registration.ITEM_QUANTUM_ASSEMBLY_FRAME }) {
            addInfo(registry, new ItemStack(item), VanillaTypes.ITEM,
                    "jei.wormholetech.quantum_assembly.build",
                    "tooltip.wormholetech.quantum_assembly_controller.detail.2",
                    "tooltip.wormholetech.quantum_assembly_controller.detail.3",
                    "tooltip.wormholetech.quantum_assembly_controller.detail.4",
                    "jei.wormholetech.quantum_assembly.glass",
                    "tooltip.wormholetech.quantum_assembly_controller.detail.5",
                    "tooltip.wormholetech.quantum_assembly_controller.detail.6");
        }
        // Clicking the progress arrow in the refiner GUI opens this category.
        registry.addRecipeClickArea(com.nick1416.wormholetech.gui.GuiHighEnergyRefiner.class, 79, 36, 24, 16,
                HighEnergyRefineCategory.UID);

        info(registry, Registration.ITEM_RF_GENERATOR, "rf_generator", 0);
        info(registry, Registration.ITEM_REPOSITORY, "repository_of_knowledge", 2);
        info(registry, Registration.ITEM_REFINED_NAQUADAH_BLOCK, "refined_naquadah_block", 0);
        info(registry, Registration.ITEM_NAQUADAH_GENERATOR, "naquadah_generator", 4);
        info(registry, Registration.ITEM_UNSTABLE_NAQUADAH_BLOCK, "unstable_naquadah_block", 2);
        info(registry, Registration.ITEM_NAQUADAH_ORE, "naquadah_ore", 2);
        info(registry, Registration.REFINED_NAQUADAH, "refined_naquadah", 0);
        info(registry, Registration.UNSTABLE_NAQUADAH, "unstable_naquadah", 2);
        info(registry, Registration.PRYSMIAN, "prysmian", 0);
        info(registry, Registration.ITEM_PRYSMIAN_BLOCK, "prysmian_block", 0);
        info(registry, Registration.ITEM_UNSTABLE_PRYSMIAN_BLOCK, "unstable_prysmian_block", 0);
        info(registry, Registration.QUANTUM_CIRCUIT, "quantum_circuit", 0);
        info(registry, Registration.ITEM_PRYSMIAN_LOGIC_FRAME, "prysmian_logic_frame", 1);
        info(registry, Registration.ITEM_NAQUADAH_REACTOR, "naquadah_reactor", 2);
        info(registry, Registration.UNSTABLE_NAQUADAH_REACTOR, "unstable_naquadah_reactor", 0);
        info(registry, Registration.AETHERIUS, "aetherius", 1);
        info(registry, Registration.ITEM_RELATIVISTIC_COMPUTER, "relativistic_computer", 3);
        info(registry, Registration.ITEM_COMPRESSED_NAQUADAH, "compressed_naquadah", 1);
        info(registry, Registration.ITEM_HIGH_ENERGY_REFINER, "high_energy_refiner", 1);
        info(registry, Registration.ITEM_DIALING_COMPUTER, "dialing_computer", 1);
        info(registry, Registration.TIME_DILATED_CHIP, "time_dilated_chip", 2);
        info(registry, Registration.EMERALD_NUGGET, "emerald_nugget", 1);
        info(registry, Registration.SILICON, "silicon", 0);
        info(registry, Registration.TITANIUM_INGOT, "titanium_ingot", 1);
        addInfo(registry, com.nick1416.wormholetech.fluid.HydrothermalFluid.bucket(), VanillaTypes.FLUID,
                "jei.wormholetech.hydrothermal_fluid.info");
        addInfo(registry, net.minecraftforge.fluids.FluidUtil.getFilledBucket(com.nick1416.wormholetech.fluid.HydrothermalFluid.bucket()), VanillaTypes.ITEM,
                "jei.wormholetech.hydrothermal_fluid.info");
        info(registry, Registration.ITEM_QUANTUM_FIELD_MODULATOR, "quantum_field_modulator", 3);
        info(registry, Registration.NANITE_CORE, "nanite_core", 3);
        ItemStack droneEgg = new ItemStack(net.minecraft.init.Items.SPAWN_EGG);
        net.minecraft.item.ItemMonsterPlacer.applyEntityIdToItemStack(droneEgg, new net.minecraft.util.ResourceLocation(com.nick1416.wormholetech.WormholeTech.MODID, "xenolith_drone"));
        addInfo(registry, droneEgg, VanillaTypes.ITEM, "tooltip.wormholetech.xenolith_drone.summary", "tooltip.wormholetech.xenolith_drone.detail.1");
        info(registry, Registration.ITEM_XENOLITH_ORE, "xenolith_ore", 1);
        info(registry, Registration.ITEM_TITANIUM_ORE, "titanium_ore", 1);
        info(registry, Registration.ITEM_CHROMIUM_ORE, "chromium_ore", 1);
        if (com.nick1416.wormholetech.ModConfig.aluminumOreGenerationEnabled) {
            net.minecraft.block.state.IBlockState aluminum = com.nick1416.wormholetech.world.AluminumOreGenerator.aluminumState();
            if (aluminum != null) addInfo(registry,
                    new ItemStack(aluminum.getBlock(), 1, aluminum.getBlock().getMetaFromState(aluminum)),
                    VanillaTypes.ITEM, "jei.wormholetech.aluminum_ore");
        }
        info(registry, Registration.RAW_XENOLITH, "raw_xenolith", 1);
        info(registry, Registration.INACTIVE_DRONE, "inactive_xenolith_drone", 1);
        ItemStack miningEgg = new ItemStack(net.minecraft.init.Items.SPAWN_EGG);
        net.minecraft.item.ItemMonsterPlacer.applyEntityIdToItemStack(miningEgg, new net.minecraft.util.ResourceLocation(com.nick1416.wormholetech.WormholeTech.MODID, "vorani_mining_drone"));
        addInfo(registry, miningEgg, VanillaTypes.ITEM, "tooltip.wormholetech.vorani_mining_drone.summary",
                "tooltip.wormholetech.vorani_mining_drone.detail.1", "tooltip.wormholetech.vorani_mining_drone.detail.2");
        for (com.nick1416.wormholetech.drone.DroneProgram p : com.nick1416.wormholetech.drone.DroneProgram.VALUES)
            if (p.isAvailable()) addInfo(registry, new ItemStack(Registration.XENOLITH_CHIP, 1, p.ordinal()), VanillaTypes.ITEM,
                    "tooltip.wormholetech.xenolith_chip.summary", "tooltip.wormholetech.xenolith_chip.detail.1");
        for (com.nick1416.wormholetech.drone.DroneProgram p : com.nick1416.wormholetech.drone.DroneProgram.MINER_PROGRAMS)
            if (p.isAvailable()) addInfo(registry, new ItemStack(Registration.ITEM_MINER_DRONE, 1, p.ordinal()), VanillaTypes.ITEM,
                    "tooltip.wormholetech.miner_drone.summary", "tooltip.wormholetech.miner_drone.detail.1",
                    p.whereKey(), "tooltip.wormholetech.drone_modulator");
        info(registry, Registration.ITEM_NEUTRONIUM_ORE, "neutronium_ore", 1);
        info(registry, Registration.NEUTRONIUM_INGOT, "neutronium_ingot", 0);
        info(registry, Registration.NEUTRONIUM_SUPERCONDUCTOR, "neutronium_superconductor", 0);
        addInfo(registry, new ItemStack(Registration.COMPANION_DRONE, 1, 0), VanillaTypes.ITEM,
                "tooltip.wormholetech.defensive_drone.summary", "tooltip.wormholetech.defensive_drone.detail.1", "tooltip.wormholetech.drone_modulator");
        addInfo(registry, new ItemStack(Registration.COMPANION_DRONE, 1, 1), VanillaTypes.ITEM,
                "tooltip.wormholetech.research_drone.summary", "tooltip.wormholetech.research_drone.detail.1", "tooltip.wormholetech.drone_modulator");
        info(registry, Registration.ITEM_XENOLITH, "xenolith", 1);
        info(registry, Registration.ITEM_XENOLITH_TILES, "xenolith_tiles", 1);
        info(registry, Registration.ITEM_XENO_LAMP, "xeno_lamp", 1);
        info(registry, Registration.ITEM_ANCIENT_GATE_FRAME, "ancient_gate_frame", 0);
        info(registry, Registration.GATE_LOCATOR, "gate_locator", 0);
        info(registry, Registration.DISRUPTOR, "disruptor", 2);
        info(registry, Registration.ITEM_NATURAL_NAQUADAH_ORE, "naquadah_ore_natural", 0);
        info(registry, Registration.ITEM_NAQUADAH_CRYSTAL, "naquadah_crystal", 1);
        addInfo(registry, new ItemStack(net.minecraft.init.Blocks.BEDROCK), VanillaTypes.ITEM,
                "jei.wormholetech.bedrock.info");
        addInfo(registry, new ItemStack(com.nick1416.wormholetech.item.HardDiamond.PICKAXE), VanillaTypes.ITEM,
                "jei.wormholetech.bedrock.info");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        RUNTIME = runtime;
    }

    /**
     * JEI shows info lines without String.format, so a lang "%%" would appear literally. Format each
     * key here (the same way item tooltips are) and hand JEI the finished text.
     */
    private static void addInfo(IModRegistry registry, ItemStack stack, Object type, String... keys) {
        registry.addIngredientInfo(stack, VanillaTypes.ITEM, lines(keys));
    }

    private static void addInfo(IModRegistry registry, net.minecraftforge.fluids.FluidStack fluid, mezz.jei.api.recipe.IIngredientType<net.minecraftforge.fluids.FluidStack> type, String... keys) {
        registry.addIngredientInfo(fluid, type, lines(keys));
    }

    private static String[] lines(String... keys) {
        String[] lines = new String[keys.length];
        for (int i = 0; i < keys.length; i++) lines[i] = net.minecraft.client.resources.I18n.format(keys[i], com.nick1416.wormholetech.util.TextArgs.args(keys[i]));
        return lines;
    }

    private static void info(IModRegistry registry, Item item, String path, int detailCount) {
        String[] keys = new String[1 + detailCount];
        keys[0] = "tooltip.wormholetech." + path + ".summary";
        for (int i = 1; i <= detailCount; i++) {
            keys[i] = "tooltip.wormholetech." + path + ".detail." + i;
        }
        addInfo(registry, new ItemStack(item), VanillaTypes.ITEM, keys);
    }
}
