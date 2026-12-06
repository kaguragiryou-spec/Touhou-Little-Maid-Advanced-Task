package com.github.kaguriyou.arestock;

import com.github.kaguriyou.arestock.data.RestockTargets;
import com.mojang.serialization.JsonOps;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestHolder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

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
}
