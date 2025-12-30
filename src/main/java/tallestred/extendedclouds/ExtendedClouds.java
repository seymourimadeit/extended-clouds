package tallestred.extendedclouds;

import tallestred.extendedclouds.config.Config;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(ExtendedClouds.MODID)
public class ExtendedClouds {
    public static final String MODID = "extendedclouds";

    public ExtendedClouds(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC);
    }
}
