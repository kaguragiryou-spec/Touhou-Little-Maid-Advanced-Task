package com.github.kaguriyou.arestock.crafting;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record RecipeSpec(ResourceLocation id, ResourceLocation output, int outputCount,
                         List<IngredientSpec> ingredients) {
    public RecipeSpec {
        if (outputCount < 1) throw new IllegalArgumentException("Recipe output count must be positive");
        ingredients = List.copyOf(ingredients);
    }
}
