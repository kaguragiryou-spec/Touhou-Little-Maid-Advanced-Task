package com.github.kaguriyou.arestock.client;

import com.github.kaguriyou.arestock.ARestock;
import com.github.kaguriyou.arestock.inventory.ARestockConfigContainer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = ARestock.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ARestockClientEvents {
    private ARestockClientEvents() {}

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ARestockConfigContainer.TYPE, ARestockConfigScreen::new);
    }
}
