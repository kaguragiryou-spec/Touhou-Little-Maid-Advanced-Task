package com.github.kaguriyou.arestock;

import com.github.kaguriyou.arestock.inventory.ARestockConfigContainer;
import com.github.kaguriyou.arestock.network.SetRestockTargetsPayload;
import com.github.tartaricacid.touhoulittlemaid.api.ILittleMaid;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

@Mod(ARestock.MOD_ID)
public final class ARestock {
    public static final String MOD_ID = "arestock";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);
    public static final Supplier<MenuType<ARestockConfigContainer>> RESTOCK_CONFIG_MENU =
            MENUS.register("restock_config", () -> ARestockConfigContainer.TYPE);

    public ARestock(IEventBus modEventBus) {
        MENUS.register(modEventBus);
        modEventBus.addListener(this::registerPayloads);
        LOGGER.info("ARestock addon initialized; TLM compatibility extension will register the restock task");
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(SetRestockTargetsPayload.TYPE, SetRestockTargetsPayload.STREAM_CODEC,
                SetRestockTargetsPayload::handle);
    }
}
