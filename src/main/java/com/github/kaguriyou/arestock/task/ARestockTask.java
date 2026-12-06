package com.github.kaguriyou.arestock.task;

import com.github.kaguriyou.arestock.ARestock;
import com.github.kaguriyou.arestock.data.RestockTaskData;
import com.github.kaguriyou.arestock.inventory.ARestockConfigContainer;
import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.inventory.container.AbstractMaidContainer;
import com.mojang.datafixers.util.Pair;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class ARestockTask implements IMaidTask {
    public static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(ARestock.MOD_ID, "arestock");

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public ItemStack getIcon() {
        return Items.CHEST.getDefaultInstance();
    }

    @Override
    @Nullable
    public SoundEvent getAmbientSound(EntityMaid maid) {
        return null;
    }

    @Override
    public List<Pair<Integer, BehaviorControl<? super EntityMaid>>> createBrainTasks(EntityMaid maid) {
        return List.of(Pair.of(5, new RestockScanBehavior()));
    }

    @Override
    public MenuProvider getTaskConfigGuiProvider(EntityMaid maid) {
        int entityId = maid.getId();
        return new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("gui.arestock.title");
            }

            @Override
            public AbstractMaidContainer createMenu(int id, Inventory inventory, Player player) {
                return new ARestockConfigContainer(id, inventory, entityId);
            }

            @Override
            public boolean shouldTriggerClientSideContainerClosingOnOpen() {
                return false;
            }
        };
    }

    @Override
    public String getMaidActionSummary() {
        return "Restock configured item targets by crafting them from materials stored in chests inside the maid's restriction area.";
    }
}
