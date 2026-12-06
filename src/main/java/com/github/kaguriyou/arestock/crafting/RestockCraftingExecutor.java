package com.github.kaguriyou.arestock.crafting;

import com.github.kaguriyou.arestock.ARestock;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class RestockCraftingExecutor {
    private static final int MAX_CRAFTS_PER_SCAN = 16;

    private RestockCraftingExecutor() {}

    public static int execute(ServerLevel level, List<IItemHandler> storages, CraftingPlan plan) {
        int completed = 0;
        for (CraftingPlan.CraftStep step : plan.steps()) {
            RecipeHolder<?> holder = level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)
                    .stream().filter(candidate -> candidate.id().equals(step.recipe().id())).findFirst().orElse(null);
            if (holder == null || !(holder.value() instanceof CraftingRecipe recipe)) {
                ARestock.LOGGER.warn("ARestock recipe unavailable or unsupported: {}", step.recipe().id());
                return completed;
            }
            for (int batch = 0; batch < step.crafts() && completed < MAX_CRAFTS_PER_SCAN; batch++) {
                if (!craftOnce(level, storages, recipe)) {
                    ARestock.LOGGER.debug("ARestock paused; ingredients, recipe match, or output storage unavailable for recipe={}", step.recipe().id());
                    return completed;
                }
                completed++;
            }
            if (completed >= MAX_CRAFTS_PER_SCAN) return completed;
        }
        return completed;
    }

    private static boolean craftOnce(ServerLevel level, List<IItemHandler> storages, CraftingRecipe recipe) {
        List<ItemStack> grid = makeGrid(storages, recipe);
        if (grid == null) return false;
        CraftingInput input = CraftingInput.of(3, 3, grid);
        if (!recipe.matches(input, level)) return false;

        ItemStack output = recipe.assemble(input, level.registryAccess());
        if (output.isEmpty()) return false;
        NonNullList<ItemStack> remainders = recipe.getRemainingItems(input);
        List<ItemStack> outputs = new ArrayList<>();
        outputs.add(output.copy());
        for (ItemStack remainder : remainders) {
            if (!remainder.isEmpty()) outputs.add(remainder.copy());
        }

        List<ItemStack> required = grid.stream().filter(stack -> !stack.isEmpty())
                .map(ItemStack::copy).toList();
        List<ItemStack> extracted = extract(storages, required);
        if (extracted == null) return false;

        List<ItemStack> insertedOutputs = new ArrayList<>();
        for (ItemStack result : outputs) {
            ItemStack remainder = insert(storages, result);
            int insertedCount = result.getCount() - remainder.getCount();
            if (insertedCount > 0) insertedOutputs.add(result.copyWithCount(insertedCount));
            if (!remainder.isEmpty()) {
                removeInserted(storages, insertedOutputs);
                restore(storages, extracted);
                ARestock.LOGGER.error("ARestock output insertion failed; rolled back inserted outputs and ingredients where possible");
                return false;
            }
        }
        return true;
    }

    private static List<ItemStack> makeGrid(List<IItemHandler> storages, CraftingRecipe recipe) {
        List<ItemStack> grid = new ArrayList<>(java.util.Collections.nCopies(9, ItemStack.EMPTY));
        Map<ResourceLocation, Integer> virtualStock = countStock(storages);
        NonNullList<Ingredient> ingredients = recipe.getIngredients();

        if (recipe instanceof ShapedRecipe shaped) {
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            if (width > 3 || height > 3) return null;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    Ingredient ingredient = ingredients.get(y * width + x);
                    if (ingredient.isEmpty()) continue;
                    ItemStack chosen = chooseIngredient(storages, ingredient, virtualStock);
                    if (chosen.isEmpty()) return null;
                    grid.set(y * 3 + x, chosen);
                }
            }
        } else {
            int slot = 0;
            for (Ingredient ingredient : ingredients) {
                if (ingredient.isEmpty()) continue;
                if (slot >= 9) return null;
                ItemStack chosen = chooseIngredient(storages, ingredient, virtualStock);
                if (chosen.isEmpty()) return null;
                grid.set(slot++, chosen);
            }
        }
        return grid;
    }

    private static ItemStack chooseIngredient(List<IItemHandler> storages, Ingredient ingredient,
                                              Map<ResourceLocation, Integer> virtualStock) {
        for (ItemStack candidate : ingredient.getItems()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(candidate.getItem());
            if (virtualStock.getOrDefault(id, 0) <= 0) continue;
            for (IItemHandler handler : storages) {
                for (int slot = 0; slot < handler.getSlots(); slot++) {
                    ItemStack stack = handler.getStackInSlot(slot);
                    if (!stack.isEmpty() && ingredient.test(stack)
                            && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id)) {
                        virtualStock.computeIfPresent(id, (key, count) -> count <= 1 ? null : count - 1);
                        return stack.copyWithCount(1);
                    }
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static Map<ResourceLocation, Integer> countStock(List<IItemHandler> storages) {
        Map<ResourceLocation, Integer> stock = new HashMap<>();
        for (IItemHandler handler : storages) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (!stack.isEmpty()) stock.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()), stack.getCount(), Integer::sum);
            }
        }
        return stock;
    }

    private static List<ItemStack> extract(List<IItemHandler> storages, List<ItemStack> required) {
        List<ItemStack> extracted = new ArrayList<>();
        for (ItemStack ingredient : required) {
            boolean found = false;
            for (IItemHandler handler : storages) {
                for (int slot = 0; slot < handler.getSlots(); slot++) {
                    ItemStack present = handler.getStackInSlot(slot);
                    if (present.isEmpty() || !ItemStack.isSameItemSameComponents(present, ingredient)) continue;
                    ItemStack taken = handler.extractItem(slot, 1, false);
                    if (!taken.isEmpty()) {
                        extracted.add(taken);
                        found = true;
                        break;
                    }
                }
                if (found) break;
            }
            if (!found) {
                restore(storages, extracted);
                return null;
            }
        }
        return extracted;
    }

    private static void removeInserted(List<IItemHandler> storages, List<ItemStack> stacks) {
        for (ItemStack inserted : stacks) {
            int remaining = inserted.getCount();
            for (IItemHandler handler : storages) {
                for (int slot = 0; slot < handler.getSlots() && remaining > 0; slot++) {
                    ItemStack present = handler.getStackInSlot(slot);
                    if (present.isEmpty() || !ItemStack.isSameItemSameComponents(present, inserted)) continue;
                    ItemStack removed = handler.extractItem(slot, remaining, false);
                    remaining -= removed.getCount();
                }
                if (remaining == 0) break;
            }
            if (remaining > 0) ARestock.LOGGER.error("ARestock rollback could not remove {} inserted items of {}", remaining, inserted);
        }
    }

    private static void restore(List<IItemHandler> storages, List<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            ItemStack leftover = insert(storages, stack);
            if (!leftover.isEmpty()) ARestock.LOGGER.error("ARestock could not fully roll back items: {}", leftover);
        }
    }

    private static ItemStack insert(List<IItemHandler> storages, ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (IItemHandler handler : storages) {
            for (int slot = 0; slot < handler.getSlots() && !remaining.isEmpty(); slot++) {
                remaining = handler.insertItem(slot, remaining, false);
            }
            if (remaining.isEmpty()) break;
        }
        return remaining;
    }
}
