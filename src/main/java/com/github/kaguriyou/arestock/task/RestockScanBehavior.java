package com.github.kaguriyou.arestock.task;

import com.github.kaguriyou.arestock.ARestock;
import com.github.kaguriyou.arestock.crafting.IngredientSpec;
import com.github.kaguriyou.arestock.crafting.RecipeSpec;
import com.github.kaguriyou.arestock.crafting.RecursiveCraftingPlanner;
import com.github.kaguriyou.arestock.crafting.RestockCraftingExecutor;
import com.github.kaguriyou.arestock.data.RestockTargets;
import com.github.kaguriyou.arestock.data.RestockTaskData;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidCheckRateTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class RestockScanBehavior extends MaidCheckRateTask {
    private static final int MAX_SCAN_BLOCKS = 32768;

    public RestockScanBehavior() {
        super(Map.of());
        setMaxCheckRate(40);
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
        if (!super.checkExtraStartConditions(level, maid)) return false;
        RestockTargets targets = Objects.requireNonNullElse(
                maid.getData(RestockTaskData.TARGETS), RestockTargets.empty()
        );
        return !targets.items().isEmpty();
    }

    @Override
    protected void start(ServerLevel level, EntityMaid maid, long gameTime) {
        RestockTargets targets = Objects.requireNonNullElse(
                maid.getData(RestockTaskData.TARGETS), RestockTargets.empty()
        );
        double radius = maid.hasRestriction() ? Math.max(1, maid.getRestrictRadius()) : 8;
        AABB area = maid.hasRestriction()
                ? new AABB(maid.getRestrictCenter()).inflate(radius, 4, radius)
                : maid.getBoundingBox().inflate(radius, 4, radius);

        int scanned = 0;
        int craftingTables = 0;
        int containerBlocks = 0;
        int blockEntities = 0;
        List<String> detectedBlocks = new ArrayList<>();
        List<IItemHandler> storages = new ArrayList<>();
        Set<IItemHandler> seenHandlers = Collections.newSetFromMap(new IdentityHashMap<>());

        for (BlockPos pos : BlockPos.betweenClosedStream(area).limit(MAX_SCAN_BLOCKS + 1L).toList()) {
            if (++scanned > MAX_SCAN_BLOCKS) {
                ARestock.LOGGER.warn("Scan limit reached for maid {}; reduce restriction radius", maid.getUUID());
                break;
            }
            if (maid.hasRestriction() && !maid.isWithinRestriction(pos)) continue;

            var state = level.getBlockState(pos);
            if (state.is(Blocks.CRAFTING_TABLE)) craftingTables++;
            if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.BARREL)) {
                containerBlocks++;
                if (detectedBlocks.size() < 12) detectedBlocks.add(pos.toShortString() + "=" + BuiltInRegistries.BLOCK.getKey(state.getBlock()));
            }
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null) blockEntities++;
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
            if (handler == null && blockEntity != null) {
                handler = blockEntity.getCapability(Capabilities.ItemHandler.BLOCK, null);
            }
            if (handler == null || !seenHandlers.add(handler)) continue;
            storages.add(handler);
        }

        List<RecipeSpec> recipes = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .map(holder -> {
                    ItemStack output = holder.value().getResultItem(level.registryAccess());
                    if (output.isEmpty()) return null;
                    List<IngredientSpec> ingredients = holder.value().getIngredients().stream()
                            .filter(ingredient -> !ingredient.isEmpty())
                            .map(ingredient -> new IngredientSpec(
                                    java.util.Arrays.stream(ingredient.getItems())
                                            .filter(stack -> !stack.isEmpty())
                                            .map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()))
                                            .toList(), 1))
                            .filter(ingredient -> !ingredient.alternatives().isEmpty())
                            .toList();
                    return new RecipeSpec(holder.id(), BuiltInRegistries.ITEM.getKey(output.getItem()),
                            output.getCount(), ingredients);
                })
                .filter(Objects::nonNull)
                .toList();

        RecursiveCraftingPlanner planner = new RecursiveCraftingPlanner(recipes);
        ARestock.LOGGER.info(
                "ARestock scan started: maid={} dimension={} blocks={} area={} hasRestriction={} restrictCenter={} restrictRadius={} maidPos={} storageHandlers={} containerBlocks={} blockEntities={} detectedBlocks={} craftingTables={} requestedItems={} recipes={} stockItemTypes={}",
                maid.getUUID(), level.dimension().location(), scanned, area, maid.hasRestriction(),
                maid.getRestrictCenter(), maid.getRestrictRadius(), maid.blockPosition(),
                storages.size(), containerBlocks, blockEntities, detectedBlocks, craftingTables,
                targets.items().size(), recipes.size(), countStock(storages).size()
        );

        if (storages.isEmpty() || craftingTables == 0) {
            ARestock.LOGGER.warn("ARestock cannot restock maid={}: accessibleContainers={}, containerBlocks={}, blockEntities={}, detectedBlocks={}, craftingTables={}.",
                    maid.getUUID(), storages.size(), containerBlocks, blockEntities, detectedBlocks, craftingTables);
            return;
        }

        for (var target : targets.items()) {
            var plan = planner.plan(target, 1, countStock(storages));
            if (plan.isEmpty()) {
                ARestock.LOGGER.info("ARestock found no crafting plan: maid={} target={} availableStockTypes={}", maid.getUUID(), target, countStock(storages).size());
                continue;
            }
            if (plan.get().steps().isEmpty()) {
                ARestock.LOGGER.info("ARestock target already stocked: maid={} target={}", maid.getUUID(), target);
                continue;
            }
            int crafted = RestockCraftingExecutor.execute(level, storages, plan.get());
            ARestock.LOGGER.info("ARestock execution maid={} target={} craftedBatches={} plannedSteps={}",
                    maid.getUUID(), target, crafted, plan.get().steps().size());
        }
    }

    private static Map<net.minecraft.resources.ResourceLocation, Integer> countStock(List<IItemHandler> storages) {
        Map<net.minecraft.resources.ResourceLocation, Integer> stock = new HashMap<>();
        for (IItemHandler handler : storages) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (!stack.isEmpty()) stock.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()), stack.getCount(), Integer::sum);
            }
        }
        return stock;
    }
}
