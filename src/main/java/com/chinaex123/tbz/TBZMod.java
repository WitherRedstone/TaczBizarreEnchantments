package com.chinaex123.tbz;

import com.chinaex123.tbz.common.config.TBZClientConfig;
import com.chinaex123.tbz.common.config.TBZServerConfig;
import com.chinaex123.tbz.common.init.TBZBlockEntities;
import com.chinaex123.tbz.common.init.TBZBlocks;
import com.chinaex123.tbz.common.init.TBZCreativeTabs;
import com.chinaex123.tbz.common.init.TBZEnchantments;
import com.chinaex123.tbz.common.init.TBZItems;
import com.chinaex123.tbz.common.init.TBZMenuTypes;
import com.chinaex123.tbz.common.network.PacketHandler;
import com.chinaex123.tbz.common.network.hud.HUDPacketHandler;
import com.chinaex123.tbz.common.recoil.modifier.EyeOfStormEyeRecoilModifier;
import com.chinaex123.tbz.common.recoil.modifier.FirmlyPlantedRecoilModifier;
import com.chinaex123.tbz.common.recoil.modifier.RangefinderRecoilModifier;
import com.chinaex123.tbz.common.init.TBZVillagerProfessions;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(TBZMod.MOD_ID)
@SuppressWarnings("removal")
public class TBZMod {
    public static final String MOD_ID = "tbz";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TBZMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, TBZServerConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, TBZClientConfig.SPEC);
        TBZEnchantments.ENCHANTMENTS.register(modEventBus);
        PacketHandler.register();
        HUDPacketHandler.register();

        TBZItems.register(modEventBus);
        TBZBlocks.register(modEventBus);
        TBZBlockEntities.register(modEventBus);
        TBZMenuTypes.register(modEventBus);
        TBZVillagerProfessions.register(modEventBus);

        FirmlyPlantedRecoilModifier.register();
        EyeOfStormEyeRecoilModifier.register();
        RangefinderRecoilModifier.register();

        TBZCreativeTabs.CREATIVE_MODE_TAB.register(modEventBus);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}