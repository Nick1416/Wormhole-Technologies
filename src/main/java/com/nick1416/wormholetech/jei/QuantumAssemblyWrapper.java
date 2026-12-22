package com.nick1416.wormholetech.jei;

import com.nick1416.wormholetech.assembly.QuantumAssemblyRecipes;
import com.nick1416.wormholetech.util.TextArgs;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class QuantumAssemblyWrapper implements IRecipeWrapper {
    private final QuantumAssemblyRecipes.Recipe recipe;

    public QuantumAssemblyWrapper(QuantumAssemblyRecipes.Recipe recipe) {
        this.recipe = recipe;
    }

    public QuantumAssemblyRecipes.Recipe recipe() {
        return recipe;
    }

    @Override
    public void getIngredients(IIngredients ingredients) {
        List<List<ItemStack>> inputs = new ArrayList<List<ItemStack>>();
        for (QuantumAssemblyRecipes.Ingredient ing : recipe.inputs) {
            inputs.add(ing.displayStacks());
        }
        ingredients.setInputLists(VanillaTypes.ITEM, inputs);
        ingredients.setOutput(VanillaTypes.ITEM, recipe.output.copy());
    }

    @Override
    public void drawInfo(Minecraft mc, int recipeWidth, int recipeHeight, int mouseX, int mouseY) {
        String info = I18n.format("jei.wormholetech.quantum_assembly.cost",
                TextArgs.rf(recipe.rfPerTick()),
                TextArgs.duration(recipe.ticks),
                TextArgs.rf(recipe.totalRf()));
        int w = mc.fontRenderer.getStringWidth(info);
        mc.fontRenderer.drawString(info, (recipeWidth - w) / 2, 46, 0xFF404040);
    }
}
