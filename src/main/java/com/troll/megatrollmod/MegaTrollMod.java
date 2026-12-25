package com.troll.megatrollmod;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod(MegaTrollMod.MODID)
public class MegaTrollMod {
    public static final String MODID = "megatrollmod";
    public static boolean TROLL_ENABLED = true;

    public MegaTrollMod() {
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new TrollEventsHandler());
        MinecraftForge.EVENT_BUS.register(new TrollRouletteEngine());
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        TrollCommands.register(event.getDispatcher());
    }
}