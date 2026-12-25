package com.handvision;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

@Mod(HandVisionMod.MODID)
public class HandVisionMod {
    public static final String MODID = "handvision";

    public HandVisionMod() {
        Network.register();
        VisionMappings.loadFromFile();
        MinecraftForge.EVENT_BUS.register(new ProgressHandler());
    }
}
