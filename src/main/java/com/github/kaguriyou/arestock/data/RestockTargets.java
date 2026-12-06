package com.github.kaguriyou.arestock.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record RestockTargets(List<ResourceLocation> items) {
    public static final Codec<RestockTargets> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(ResourceLocation.CODEC.listOf().fieldOf("items").forGetter(RestockTargets::items))
                    .apply(instance, RestockTargets::new)
    );

    public RestockTargets {
        items = List.copyOf(items);
    }

    public static RestockTargets empty() {
        return new RestockTargets(List.of());
    }
}
