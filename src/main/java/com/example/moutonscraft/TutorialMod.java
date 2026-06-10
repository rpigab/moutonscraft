package com.example.moutonscraft;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(TutorialMod.MOD_ID)
public class TutorialMod {
    public static final String MOD_ID = "moutonscraft";

    public TutorialMod(FMLJavaModLoadingContext context) {
        var modEventBus = context.getModBusGroup();

        // Register our blocks
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
    }
}