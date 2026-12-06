package com.github.kaguriyou.arestock.data;

import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record RestockTargets(List<ResourceLocation> items) {
    public static final Codec<RestockTargets> CODEC = ResourceLocation.CODEC.listOf()
            .xmap(RestockTargets::new, RestockTargets::items);

    public RestockTargets {
        items = List.copyOf(items);
    }

    public static RestockTargets empty() {
        return new RestockTargets(List.of());
    }
}
