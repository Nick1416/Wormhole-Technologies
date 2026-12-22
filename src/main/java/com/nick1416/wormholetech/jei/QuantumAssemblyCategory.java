package com.nick1416.wormholetech.jei;

import com.nick1416.wormholetech.WormholeTech;
import com.nick1416.wormholetech.registry.Registration;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;

public class QuantumAssemblyCategory implements IRecipeCategory<QuantumAssemblyWrapper> {
    public static final String UID = WormholeTech.MODID + ".quantum_assembly";

    private static final int[][] IN_POS = { { 10, 4 }, { 28, 4 }, { 10, 22 }, { 28, 22 } };
    private static final int OUT_X = 96, OUT_Y = 13;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;
    private final IDrawable arrow;

    public QuantumAssemblyCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(132, 58);
        this.icon = guiHelper.createDrawableIngredient(new ItemStack(Registration.QUANTUM_ASSEMBLY_CONTROLLER));
        this.slot = guiHelper.getSlotDrawable();
        this.arrow = guiHelper.createDrawable(
                new ResourceLocation("minecraft", "textures/gui/container/furnace.png"), 79, 35, 24, 17);
    }

    @Override
    public void drawExtras(Minecraft minecraft) {
        for (int[] p : IN_POS) slot.draw(minecraft, p[0], p[1]);
        arrow.draw(minecraft, 58, 14);
        slot.draw(minecraft, OUT_X, OUT_Y);
    }

    @Override public String getUid() { return UID; }
    @Override public String getTitle() { return I18n.format("jei.wormholetech.quantum_assembly"); }
    @Override public String getModName() { return "Wormhole Technologies"; }
    @Override public IDrawable getBackground() { return background; }
    @Nullable @Override public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayout recipeLayout, QuantumAssemblyWrapper wrapper, IIngredients ingredients) {
        IGuiItemStackGroup stacks = recipeLayout.getItemStacks();
        List<List<ItemStack>> inputs = ingredients.getInputs(VanillaTypes.ITEM);
        for (int i = 0; i < IN_POS.length; i++) {
            stacks.init(i, true, IN_POS[i][0], IN_POS[i][1]);
            if (i < inputs.size()) stacks.set(i, inputs.get(i));
        }
        stacks.init(4, false, OUT_X, OUT_Y);
        stacks.set(4, ingredients.getOutputs(VanillaTypes.ITEM).get(0));
    }
}
