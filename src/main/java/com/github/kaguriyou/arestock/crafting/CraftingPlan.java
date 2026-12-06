package com.github.kaguriyou.arestock.crafting;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

public record CraftingPlan(ResourceLocation target, int requestedCount, List<CraftStep> steps,
                           Map<ResourceLocation, Integer> projectedInventory) {
    public CraftingPlan {
        steps = List.copyOf(steps);
        projectedInventory = Map.copyOf(projectedInventory);
    }

    public record CraftStep(RecipeSpec recipe, int crafts) {}
}
