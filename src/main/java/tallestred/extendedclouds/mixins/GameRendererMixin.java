package tallestred.extendedclouds.mixins;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tallestred.extendedclouds.config.Config;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getDepthFar", at = @At("RETURN"), cancellable = true)
    private void extend_distance(CallbackInfoReturnable<Float> cir) {
        if (Config.COMMON.extendFrustum.get()) {
            cir.setReturnValue((float) (cir.getReturnValue() * Config.COMMON.cloudDistanceMultiplier.get()));
        }
    }
}