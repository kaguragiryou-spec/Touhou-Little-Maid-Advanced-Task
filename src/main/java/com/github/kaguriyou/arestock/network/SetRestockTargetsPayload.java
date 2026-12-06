package com.github.kaguriyou.arestock.network;

import com.github.kaguriyou.arestock.data.RestockTargets;
import com.github.kaguriyou.arestock.data.RestockTaskData;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record SetRestockTargetsPayload(int entityId, List<ResourceLocation> items) implements CustomPacketPayload {
    public static final Type<SetRestockTargetsPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("arestock", "set_restock_targets")
    );
    private static final StreamCodec<ByteBuf, List<ResourceLocation>> ITEMS_CODEC =
            ByteBufCodecs.fromCodec(ResourceLocation.CODEC.listOf());
    public static final StreamCodec<ByteBuf, SetRestockTargetsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetRestockTargetsPayload::entityId,
            ITEMS_CODEC, SetRestockTargetsPayload::items,
            SetRestockTargetsPayload::new
    );

    public SetRestockTargetsPayload {
        items = List.copyOf(items);
    }

    public static void handle(SetRestockTargetsPayload payload, IPayloadContext context) {
        if (!context.flow().isServerbound()) return;
        context.enqueueWork(() -> {
            Player sender = context.player();
            Entity entity = sender.level().getEntity(payload.entityId());
            if (!(entity instanceof EntityMaid maid) || !maid.isOwnedBy(sender)) return;
            List<ResourceLocation> valid = payload.items().stream()
                    .filter(BuiltInRegistries.ITEM::containsKey)
                    .distinct()
                    .limit(32)
                    .toList();
            maid.setAndSyncData(RestockTaskData.TARGETS, new RestockTargets(valid));
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
