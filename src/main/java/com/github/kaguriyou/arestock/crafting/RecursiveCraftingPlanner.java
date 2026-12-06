package com.github.kaguriyou.arestock.crafting;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class RecursiveCraftingPlanner {
    private static final int MAX_DEPTH = 24;
    private final Map<ResourceLocation, List<RecipeSpec>> recipesByOutput;

    public RecursiveCraftingPlanner(List<RecipeSpec> recipes) {
        Map<ResourceLocation, List<RecipeSpec>> grouped = new HashMap<>();
        for (RecipeSpec recipe : recipes) {
            grouped.computeIfAbsent(recipe.output(), ignored -> new ArrayList<>()).add(recipe);
        }
        this.recipesByOutput = Map.copyOf(grouped);
    }

    public Optional<CraftingPlan> plan(ResourceLocation target, int requestedCount,
                                       Map<ResourceLocation, Integer> availableItems) {
        if (requestedCount < 1) return Optional.empty();
        Map<ResourceLocation, Integer> inventory = new HashMap<>();
        availableItems.forEach((item, count) -> {
            if (count != null && count > 0) inventory.put(item, count);
        });
        List<CraftingPlan.CraftStep> steps = new ArrayList<>();
        if (!ensure(target, requestedCount, inventory, steps, new HashSet<>(), 0)) {
            return Optional.empty();
        }
        return Optional.of(new CraftingPlan(target, requestedCount, steps, inventory));
    }

    private boolean ensure(ResourceLocation item, int required, Map<ResourceLocation, Integer> inventory,
                           List<CraftingPlan.CraftStep> steps, Set<ResourceLocation> path, int depth) {
        if (inventory.getOrDefault(item, 0) >= required) return true;
        if (depth >= MAX_DEPTH || !path.add(item)) return false;

        int missing = required - inventory.getOrDefault(item, 0);
        for (RecipeSpec recipe : recipesByOutput.getOrDefault(item, List.of())) {
            int crafts = (missing + recipe.outputCount() - 1) / recipe.outputCount();
            if (crafts < 1 || crafts > 4096) continue;

            Map<ResourceLocation, Integer> trialInventory = new HashMap<>(inventory);
            List<CraftingPlan.CraftStep> trialSteps = new ArrayList<>(steps);
            boolean possible = true;

            for (IngredientSpec ingredient : recipe.ingredients()) {
                int ingredientNeed = Math.multiplyExact(ingredient.count(), crafts);
                if (!satisfyOneAlternative(ingredient, ingredientNeed, trialInventory, trialSteps, path, depth + 1)) {
                    possible = false;
                    break;
                }
            }

            if (possible) {
                long produced = (long) recipe.outputCount() * crafts;
                if (produced > Integer.MAX_VALUE) {
                    possible = false;
                } else {
                    trialInventory.merge(item, (int) produced, Integer::sum);
                    trialSteps.add(new CraftingPlan.CraftStep(recipe, crafts));
                    inventory.clear();
                    inventory.putAll(trialInventory);
                    steps.clear();
                    steps.addAll(trialSteps);
                    path.remove(item);
                    return inventory.getOrDefault(item, 0) >= required;
                }
            }
        }

        path.remove(item);
        return false;
    }

    private boolean satisfyOneAlternative(IngredientSpec ingredient, int required,
                                          Map<ResourceLocation, Integer> inventory,
                                          List<CraftingPlan.CraftStep> steps,
                                          Set<ResourceLocation> path, int depth) {
        for (ResourceLocation alternative : ingredient.alternatives()) {
            Map<ResourceLocation, Integer> trialInventory = new HashMap<>(inventory);
            List<CraftingPlan.CraftStep> trialSteps = new ArrayList<>(steps);
            if (ensure(alternative, required, trialInventory, trialSteps, new HashSet<>(path), depth)
                    && consume(trialInventory, alternative, required)) {
                inventory.clear();
                inventory.putAll(trialInventory);
                steps.clear();
                steps.addAll(trialSteps);
                return true;
            }
        }
        return false;
    }

    private boolean consume(Map<ResourceLocation, Integer> inventory, ResourceLocation item, int count) {
        int available = inventory.getOrDefault(item, 0);
        if (available < count) return false;
        int remaining = available - count;
        if (remaining == 0) inventory.remove(item);
        else inventory.put(item, remaining);
        return true;
    }
}
