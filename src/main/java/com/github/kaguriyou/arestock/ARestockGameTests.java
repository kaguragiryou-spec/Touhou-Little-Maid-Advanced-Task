package com.github.kaguriyou.arestock;

import com.github.kaguriyou.arestock.crafting.IngredientSpec;
import com.github.kaguriyou.arestock.crafting.RecipeSpec;
import com.github.kaguriyou.arestock.crafting.RecursiveCraftingPlanner;
import com.github.kaguriyou.arestock.crafting.RestockCraftingExecutor;
import com.github.kaguriyou.arestock.data.RestockTargets;
import com.mojang.serialization.JsonOps;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.Map;

@GameTest(template = "empty")Holder(ARestock.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ARestockGameTests {
    private ARestockGameTests() {}

    @GameTest(template = "empty")
    public static void restockTargetCodecRoundTrip(GameTestHelper helper) {
        RestockTargets expected = new RestockTargets(List.of(
                ResourceLocation.withDefaultNamespace("torch"),
                ResourceLocation.withDefaultNamespace("stick")
        ));
        var encoded = RestockTargets.CODEC.encodeStart(JsonOps.INSTANCE, expected);
        if (encoded.error().isPresent()) {
            helper.fail("Restock target encode failed: " + encoded.error().get().message());
            return;
        }
        var decoded = RestockTargets.CODEC.parse(JsonOps.INSTANCE, encoded.result().orElseThrow());
        if (decoded.result().isEmpty() || !decoded.result().orElseThrow().equals(expected)) {
            helper.fail("Restock target codec did not round-trip");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recursiveLogToPlanksToSticksPlan(GameTestHelper helper) {
        ResourceLocation log = ResourceLocation.withDefaultNamespace("oak_log");
        ResourceLocation planks = ResourceLocation.withDefaultNamespace("oak_planks");
        ResourceLocation sticks = ResourceLocation.withDefaultNamespace("stick");

        RecipeSpec planksRecipe = new RecipeSpec(
                ResourceLocation.fromNamespaceAndPath("arestock_test", "planks"),
                planks, 4, List.of(new IngredientSpec(List.of(log), 1))
        );
        RecipeSpec sticksRecipe = new RecipeSpec(
                ResourceLocation.fromNamespaceAndPath("arestock_test", "sticks"),
                sticks, 4, List.of(new IngredientSpec(List.of(planks), 2))
        );

        var plan = new RecursiveCraftingPlanner(List.of(planksRecipe, sticksRecipe))
                .plan(sticks, 4, Map.of(log, 1));

        if (plan.isEmpty() || plan.get().steps().size() != 2
                || plan.get().projectedInventory().getOrDefault(sticks, 0) != 4
                || plan.get().projectedInventory().getOrDefault(log, 0) != 0) {
            helper.fail("Recursive crafting planner failed the log -> planks -> sticks scenario");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recursiveCraftingConsumesAndDepositsItems(GameTestHelper helper) {
        ResourceLocation log = ResourceLocation.withDefaultNamespace("oak_log");
        ResourceLocation planks = ResourceLocation.withDefaultNamespace("oak_planks");
        ResourceLocation sticks = ResourceLocation.withDefaultNamespace("stick");
        List<RecipeSpec> recipes = List.of(
                new RecipeSpec(ResourceLocation.withDefaultNamespace("oak_planks"), planks, 4,
                        List.of(new IngredientSpec(List.of(log), 1))),
                new RecipeSpec(ResourceLocation.withDefaultNamespace("stick"), sticks, 4,
                        List.of(new IngredientSpec(List.of(planks), 2)))
        );
        var plan = new RecursiveCraftingPlanner(recipes).plan(sticks, 4, Map.of(log, 1));
        if (plan.isEmpty()) {
            helper.fail("Could not create the log -> planks -> sticks execution plan");
            return;
        }

        ItemStackHandler storage = new ItemStackHandler(9);
        storage.setStackInSlot(0, Items.OAK_LOG.getDefaultInstance());
        int completed = RestockCraftingExecutor.execute((ServerLevel) helper.getLevel(), List.of(storage), plan.get());
        int sticksInStorage = 0;
        for (int slot = 0; slot < storage.getSlots(); slot++) {
            if (storage.getStackInSlot(slot).is(Items.STICK)) {
                sticksInStorage += storage.getStackInSlot(slot).getCount();
            }
        }
        if (completed != 2 || sticksInStorage != 4) {
            helper.fail("Expected two craft operations and four deposited sticks; got operations="
                    + completed + ", sticks=" + sticksInStorage);
            return;
        }
        helper.succeed();
    }

}
