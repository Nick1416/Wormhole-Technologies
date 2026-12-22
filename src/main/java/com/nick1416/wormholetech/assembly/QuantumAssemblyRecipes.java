package com.nick1416.wormholetech.assembly;

import com.nick1416.wormholetech.ModConfig;
import com.nick1416.wormholetech.registry.Registration;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Recipes for the 3x3x3 Quantum Assembly Chamber multiblock. */
public final class QuantumAssemblyRecipes {
    private QuantumAssemblyRecipes() {}

    public static final class Ingredient {
        public final String ore;
        public final ItemStack exact;
        public final int count;

        private Ingredient(String ore, ItemStack exact, int count) {
            this.ore = ore;
            this.exact = exact;
            this.count = count;
        }

        public static Ingredient ore(String oreName, int count) {
            return new Ingredient(oreName, ItemStack.EMPTY, count);
        }

        public static Ingredient item(Item item, int count) {
            return new Ingredient(null, new ItemStack(item, count), count);
        }

        public static Ingredient stack(ItemStack stack) {
            return new Ingredient(null, stack.copy(), stack.getCount());
        }

        public boolean matches(ItemStack s) {
            if (s.isEmpty()) return false;
            if (ore != null) {
                int id = OreDictionary.getOreID(ore);
                for (int o : OreDictionary.getOreIDs(s)) {
                    if (o == id) return true;
                }
                return false;
            }
            return s.getItem() == exact.getItem()
                    && (exact.getMetadata() == OreDictionary.WILDCARD_VALUE || s.getMetadata() == exact.getMetadata());
        }

        /** Display stacks for JEI (with the required count). */
        public List<ItemStack> displayStacks() {
            if (ore != null) {
                List<ItemStack> out = new ArrayList<ItemStack>();
                for (ItemStack s : OreDictionary.getOres(ore)) {
                    ItemStack copy = s.copy();
                    if (copy.getMetadata() == OreDictionary.WILDCARD_VALUE) copy.setItemDamage(0);
                    copy.setCount(count);
                    out.add(copy);
                }
                if (!out.isEmpty()) return out;
            }
            ItemStack copy = exact.copy();
            copy.setCount(count);
            return Collections.singletonList(copy);
        }
    }

    public static final class Recipe {
        public final List<Ingredient> inputs;
        public final ItemStack output;
        public final int ticks;
        public final int rfMultiplier;

        public Recipe(List<Ingredient> inputs, ItemStack output, int ticks, int rfMultiplier) {
            this.inputs = Collections.unmodifiableList(inputs);
            this.output = output;
            this.ticks = ticks;
            this.rfMultiplier = Math.max(1, rfMultiplier);
        }

        public int rfPerTick() {
            return Math.max(1, ModConfig.quantumAssemblyRfPerTick * rfMultiplier);
        }

        public long totalRf() {
            return (long) rfPerTick() * ticks;
        }
    }

    private static List<Recipe> cache;

    public static List<Recipe> all() {
        if (cache != null) return cache;
        List<Recipe> list = new ArrayList<Recipe>();

        // 1. Quantum Circuit x16 (primary chamber-exclusive recipe)
        list.add(new Recipe(
                Arrays.asList(
                        Ingredient.ore("ingotNaquadah", 2),
                        Ingredient.ore("dustRedstone", 4),
                        Ingredient.item(Items.REPEATER, 2),
                        Ingredient.item(Items.COMPARATOR, 1)),
                new ItemStack(Registration.QUANTUM_CIRCUIT, 16),
                200, 1));

        // 2. Prysmian Logic Frame x2 (high-efficiency chamber assembly; crafting table still makes 1)
        list.add(new Recipe(
                Arrays.asList(
                        Ingredient.item(Registration.QUANTUM_CIRCUIT, 4),
                        Ingredient.ore("gemPrysmian", 4),
                        Ingredient.ore("ingotNaquadah", 1)),
                new ItemStack(Registration.PRYSMIAN_LOGIC_FRAME, 2),
                200, 1));

        // 3. Nanite Core x2 (high-efficiency chamber assembly; crafting table still makes 1)
        list.add(new Recipe(
                Arrays.asList(
                        Ingredient.item(Registration.NANITE_CLUSTER, 4),
                        Ingredient.stack(new ItemStack(Blocks.EMERALD_BLOCK, 4)),
                        Ingredient.item(Registration.QUANTUM_CIRCUIT, 2)),
                new ItemStack(Registration.NANITE_CORE, 2),
                300, 1));

        // 4. Time Dilated Chip x1 (high-efficiency chamber assembly; uses half the naquadah & clocks)
        list.add(new Recipe(
                Arrays.asList(
                        Ingredient.item(Registration.NANITE_CORE, 1),
                        Ingredient.ore("ingotNaquadah", 2),
                        Ingredient.item(Items.CLOCK, 2)),
                new ItemStack(Registration.TIME_DILATED_CHIP, 1),
                400, 1));

        cache = Collections.unmodifiableList(list);
        return cache;
    }

    /** Returns the first recipe whose ingredients are all present in input slots [0..inputSlots-1]. */
    public static Recipe match(IItemHandler inv, int inputSlots) {
        for (Recipe r : all()) {
            if (canConsume(r, inv, inputSlots)) return r;
        }
        return null;
    }

    public static boolean canConsume(Recipe r, IItemHandler inv, int inputSlots) {
        int[] avail = new int[inputSlots];
        for (int i = 0; i < inputSlots; i++) avail[i] = inv.getStackInSlot(i).getCount();
        for (Ingredient ing : r.inputs) {
            int need = ing.count;
            for (int i = 0; i < inputSlots && need > 0; i++) {
                if (avail[i] <= 0) continue;
                if (ing.matches(inv.getStackInSlot(i))) {
                    int take = Math.min(avail[i], need);
                    avail[i] -= take;
                    need -= take;
                }
            }
            if (need > 0) return false;
        }
        return true;
    }

    public static void consume(Recipe r, IItemHandler inv, int inputSlots) {
        for (Ingredient ing : r.inputs) {
            int need = ing.count;
            for (int i = 0; i < inputSlots && need > 0; i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty() || !ing.matches(s)) continue;
                int take = Math.min(s.getCount(), need);
                inv.extractItem(i, take, false);
                need -= take;
            }
        }
    }
}
