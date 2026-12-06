package com.github.kaguriyou.arestock.data;

import com.github.kaguriyou.arestock.ARestock;
import com.github.tartaricacid.touhoulittlemaid.api.entity.data.TaskDataKey;
import com.github.tartaricacid.touhoulittlemaid.entity.data.TaskDataRegister;
import net.minecraft.resources.ResourceLocation;

public final class RestockTaskData {
    public static TaskDataKey<RestockTargets> TARGETS;

    private RestockTaskData() {}

    public static void register(TaskDataRegister register) {
        TARGETS = register.register(
                ResourceLocation.fromNamespaceAndPath(ARestock.MOD_ID, "restock_targets"),
                RestockTargets.CODEC
        );
    }
}
