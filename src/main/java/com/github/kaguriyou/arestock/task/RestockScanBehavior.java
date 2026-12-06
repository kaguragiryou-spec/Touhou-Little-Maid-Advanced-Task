package com.github.kaguriyou.arestock.task;

import com.github.kaguriyou.arestock.ARestock;
import com.github.kaguriyou.arestock.data.RestockTargets;
import com.github.kaguriyou.arestock.data.RestockTaskData;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidCheckRateTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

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
    protected void tick(ServerLevel level, EntityMaid maid, long gameTime) {
        double radius = maid.hasRestriction() ? Math.max(1, maid.getRestrictRadius()) : 8;
        AABB area = maid.hasRestriction()
                ? new AABB(maid.getRestrictCenter()).inflate(radius, 4, radius)
                : maid.getBoundingBox().inflate(radius, 4, radius);

        int scanned = 0;
        int storageCount = 0;
        int craftingTables = 0;
        long storedTargetItems = 0;

        for (BlockPos pos : BlockPos.betweenClosedStream(area).toList()) {
            if (++scanned > MAX_SCAN_BLOCKS) {
                ARestock.LOGGER.warn("Scan limit reached for maid {}; reduce restriction radius", maid.getUUID());
                break;
            }
            if (maid.hasRestriction() && !maid.isWithinRestriction(pos)) continue;

            if (level.getBlockState(pos).is(Blocks.CRAFTING_TABLE)) {
                craftingTables++;
            }

            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
            if (handler == null) continue;
            storageCount++;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                var stack = handler.getStackInSlot(slot);
                if (stack.isEmpty()) continue;
                for (var target : maid.getData(RestockTaskData.TARGETS).items()) {
                    if (stack.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(target))) {
                        storedTargetItems += stack.getCount();
                    }
                }
            }
        }

        ARestock.LOGGER.debug(
                "ARestock scan maid={} dimension={} blocks={} storageHandlers={} craftingTables={} requestedItems={} existingRequestedCount={}",
                maid.getUUID(), level.dimension().location(), scanned, storageCount, craftingTables,
                maid.getData(RestockTaskData.TARGETS).items().size(), storedTargetItems
        );
        if (storageCount == 0 || craftingTables == 0) {
            ARestock.LOGGER.debug("ARestock requires at least one accessible container and crafting table inside the restriction area");
        }
    }
}
