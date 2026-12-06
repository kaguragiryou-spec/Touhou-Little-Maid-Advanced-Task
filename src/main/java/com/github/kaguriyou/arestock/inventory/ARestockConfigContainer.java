package com.github.kaguriyou.arestock.inventory;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import com.github.tartaricacid.touhoulittlemaid.inventory.container.task.TaskConfigContainer;

public final class ARestockConfigContainer extends TaskConfigContainer {
    public static final MenuType<ARestockConfigContainer> TYPE = IMenuTypeExtension.create(
            (windowId, inventory, data) -> new ARestockConfigContainer(windowId, inventory, data.readInt())
    );

    public ARestockConfigContainer(int id, Inventory inventory, int entityId) {
        super(TYPE, id, inventory, entityId);
    }
}
