package com.github.kaguriyou.arestock;

import com.github.kaguriyou.arestock.crafting.IngredientSpec;
import com.github.kaguriyou.arestock.crafting.RecipeSpec;
import com.github.kaguriyou.arestock.crafting.RecursiveCraftingPlanner;
import com.github.kaguriyou.arestock.data.RestockTargets;
import com.mojang.serialization.JsonOps;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestHolder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

@GameTestHolder(ARestock.MOD_ID)
public final class ARestockGameTests {
    private ARestockGameTests() {}

    @GameTest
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

    @GameTest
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
}
