package com.smd.zenplus;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION,
        dependencies = "required-after:crafttweaker;required-after:zenutils")
public class ZenPlus {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        if (System.getenv("ZENPLUS_PROBE_ID") != null) {
            crafttweaker.CraftTweakerAPI.registerClass(CallbackProbe.class);
            crafttweaker.CraftTweakerAPI.registerClass(CallbackProbe.Damage.class);
        }
        LOGGER.info("ZenPlus {} loaded", Tags.VERSION);
    }

}
