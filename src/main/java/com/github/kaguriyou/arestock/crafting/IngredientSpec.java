package com.github.kaguriyou.arestock.crafting;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record IngredientSpec(List<ResourceLocation> alternatives, int count) {
    public IngredientSpec {
        alternatives = List.copyOf(alternatives);
        if (alternatives.isEmpty()) throw new IllegalArgumentException("Ingredient must have at least one alternative");
        if (count < 1) throw new IllegalArgumentException("Ingredient count must be positive");
    }
}
