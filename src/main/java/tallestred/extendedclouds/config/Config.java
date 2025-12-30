package tallestred.extendedclouds.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC = BUILDER.build();

    public static final CommonConfig COMMON;
    public static final ModConfigSpec COMMON_SPEC;

    static {
        {
            final Pair<CommonConfig, ModConfigSpec> specPair = new ModConfigSpec.Builder().configure(CommonConfig::new);
            COMMON = specPair.getLeft();
            COMMON_SPEC = specPair.getRight();
        }
    }


    public static class CommonConfig {
        public final ModConfigSpec.DoubleValue cloudDistanceMultiplier;
        public final ModConfigSpec.BooleanValue extendFrustum;

        public CommonConfig(ModConfigSpec.Builder builder) {
            this.cloudDistanceMultiplier = builder.defineInRange("Cloud distance multiplier", 4.0, 0.0, Float.MAX_VALUE);
            this.extendFrustum = builder.define("Extend frustum", true);
        }
    }
}
