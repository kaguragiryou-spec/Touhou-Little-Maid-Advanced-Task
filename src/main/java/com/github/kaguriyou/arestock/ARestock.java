package com.github.kaguriyou.arestock;

import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ARestock.MOD_ID)
public final class ARestock {
    public static final String MOD_ID = "arestock";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public ARestock() {
        LOGGER.info("ARestock addon initialized");
    }
}
