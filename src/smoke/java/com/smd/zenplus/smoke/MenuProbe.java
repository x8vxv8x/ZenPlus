package com.smd.zenplus.smoke;

import com.smd.zenplus.ZenPlus;
import crafttweaker.CraftTweakerAPI;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod(modid = "zenplussmoke", version = "1", clientSideOnly = true, dependencies = "required-after:zenplus")
public final class MenuProbe {
    private boolean done;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        CraftTweakerAPI.registerClass(CallbackProbe.class);
        CraftTweakerAPI.registerClass(CallbackProbe.Damage.class);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void afterDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (done || !(event.getGui() instanceof GuiMainMenu)) return;
        String id = System.getenv("ZENPLUS_PROBE_ID");
        if (id == null || !id.matches("[0-9a-f]{32}")) return;
        done = true;
        ZenPlus.LOGGER.info("ZENPLUS_MENU {}", id);
        Minecraft.getMinecraft().shutdown();
    }
}
