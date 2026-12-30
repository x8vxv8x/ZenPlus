package com.smd.zenplus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID, value = Side.CLIENT)
public final class MenuProbe {
    private static boolean done;

    @SubscribeEvent
    public static void afterDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        if (done || !(event.getGui() instanceof GuiMainMenu)) return;
        String id = System.getenv("ZENPLUS_PROBE_ID");
        if (id == null || !id.matches("[0-9a-f]{32}")) return;
        done = true;
        ZenPlus.LOGGER.info("ZENPLUS_MENU {}", id);
        Minecraft.getMinecraft().shutdown();
    }
}
