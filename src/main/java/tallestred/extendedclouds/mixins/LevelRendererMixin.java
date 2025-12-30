package tallestred.extendedclouds.mixins;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tallestred.extendedclouds.Config;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Shadow
    @javax.annotation.Nullable
    private ClientLevel level;
    @Shadow
    private int ticks;
    @Shadow
    private int prevCloudX;
    @Shadow
    private int prevCloudY;
    @Shadow
    private int prevCloudZ;
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private Vec3 prevCloudColor;
    @Shadow
    @javax.annotation.Nullable
    private CloudStatus prevCloudsType;
    @Shadow
    private boolean generateClouds;
    @Shadow
    @javax.annotation.Nullable
    private VertexBuffer cloudBuffer;
    private float oldFogEnd = 0;

    @Shadow
    protected abstract BufferBuilder.RenderedBuffer buildClouds(BufferBuilder bufferBuilder, double x, double y, double z, Vec3 cloudColor);

    @Shadow
    private int lastViewDistance;
    @Shadow @Final private static ResourceLocation CLOUDS_LOCATION;
    private final BufferBuilder cloudTesselator = new BufferBuilder(1000);
    private Future<BufferBuilder.RenderedBuffer> cloudBuildTask = null;
    private final ExecutorService cloudMesher = Executors.newSingleThreadExecutor(r -> new Thread(r, "CloudMesher"));
    private static final float CLOUD_SIZE = 12.0F;
    private int cloudsMeshX = 0;
    private int cloudsMeshY = 0;
    private int cloudsMeshZ = 0;
    private int cloudMeshTargetX = 0;
    private int cloudMeshTargetY = 0;
    private int cloudMeshTargetZ = 0;

    /**
     * @author notequalalpha/tallestred
     * @reason to render clouds on another thread
     */
    @Overwrite
    public void  renderClouds(PoseStack p_254145_, Matrix4f p_254537_, float p_254364_, double p_253843_, double p_253663_, double p_253795_) {
        if (level.effects().renderClouds(level, ticks, p_254364_, p_254145_, p_253843_, p_253663_, p_253795_, p_254537_))
            return;
        float f = this.level.effects().getCloudHeight();
        if (!Float.isNaN(f)) {
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.enableDepthTest();
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.depthMask(true);
            float f1 = 12.0F;
            float f2 = 4.0F;
            double d0 = 2.0E-4D;
            double d1 = (double)(((float)this.ticks + p_254364_) * 0.03F);
            double d2 = (p_253843_ + d1) / 12.0D;
            double d3 = (double)(f - (float)p_253663_ + 0.33F);
            double d4 = p_253795_ / 12.0D + (double)0.33F;
            float f3 = (float)(d2 - (double)Mth.floor(d2));
            float f4 = (float)(d3 / 4.0D - (double)Mth.floor(d3 / 4.0D)) * 4.0F;
            float f5 = (float)(d4 - (double)Mth.floor(d4));
            Vec3 vec3 = this.level.getCloudColor(p_254364_);
            int i = (int)Math.floor(d2);
            int j = (int)Math.floor(d3 / 4.0D);
            int k = (int)Math.floor(d4);
            if (i != this.prevCloudX || j != this.prevCloudY || k != this.prevCloudZ || this.minecraft.options.getCloudsType() != this.prevCloudsType || this.prevCloudColor.distanceToSqr(vec3) > 2.0E-4D) {
                this.prevCloudX = i;
                this.prevCloudY = j;
                this.prevCloudZ = k;
                this.prevCloudColor = vec3;
                this.prevCloudsType = this.minecraft.options.getCloudsType();
                this.generateClouds = true;
            }

            if (this.cloudBuildTask != null) {
                if (cloudBuildTask.isDone()) {
                    try {
                        if (this.cloudBuffer != null) {
                            this.cloudBuffer.close();
                        }

                        this.cloudBuffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
                        BufferBuilder.RenderedBuffer builtBuffer = cloudBuildTask.get();
                        this.cloudBuffer.bind();
                        this.cloudBuffer.upload(builtBuffer);
                        VertexBuffer.unbind();

                        this.cloudsMeshX = this.cloudMeshTargetX;
                        this.cloudsMeshY = this.cloudMeshTargetY;
                        this.cloudsMeshZ = this.cloudMeshTargetZ;
                        this.cloudBuildTask = null;
                    } catch (InterruptedException | ExecutionException e) {
                        throw new RuntimeException(e);
                    }
                }
            } else {
                if (this.generateClouds) {
                    this.cloudMeshTargetX = i;
                    this.cloudMeshTargetY = j;
                    this.cloudMeshTargetZ = k;
                    this.cloudBuildTask = this.cloudMesher.submit(() -> {
                        this.cloudTesselator.clear();
                        return this.buildClouds(this.cloudTesselator,  d2, d3, d4, vec3);
                    });
                    this.generateClouds = false;
                }
            }

            RenderSystem.setShader(GameRenderer::getPositionTexColorNormalShader);
            RenderSystem.setShaderTexture(0, CLOUDS_LOCATION);
            FogRenderer.levelFogColor();
            p_254145_.pushPose();
            p_254145_.scale(12.0F, 1.0F, 12.0F);
            p_254145_.translate((-f3) + (this.cloudsMeshX - i), f4 - ((this.cloudsMeshY - j) * 4.0), (-f5) + (this.cloudsMeshZ - k));
            if (this.cloudBuffer != null) {
                this.cloudBuffer.bind();
                int l = this.prevCloudsType == CloudStatus.FANCY ? 0 : 1;

                for(int i1 = l; i1 < 2; ++i1) {
                    if (i1 == 0) {
                        RenderSystem.colorMask(false, false, false, false);
                    } else {
                        RenderSystem.colorMask(true, true, true, true);
                    }

                    ShaderInstance shaderinstance = RenderSystem.getShader();
                    this.cloudBuffer.drawWithShader(p_254145_.last().pose(), p_254537_, shaderinstance);
                }

                VertexBuffer.unbind();
            }

            p_254145_.popPose();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    @Inject(
            method = "renderClouds",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V"
            )
    )
    private void fixFoxStart(PoseStack p_254145_, Matrix4f p_254537_, float p_254364_, double p_253843_, double p_253663_, double p_253795_, CallbackInfo ci) {
        oldFogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogEnd((float) (oldFogEnd * Config.COMMON.cloudDistanceMultiplier.get()));
    }

    @Inject(
            method = "renderClouds",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"
            )
    )
    private void fixFoxEnd(PoseStack p_254145_, Matrix4f p_254537_, float p_254364_, double p_253843_, double p_253663_, double p_253795_, CallbackInfo ci) {
        RenderSystem.setShaderFogEnd(oldFogEnd);
    }

    @ModifyConstant(
            method = "buildClouds",
            constant = @Constant(intValue = -3)
    )
    private int fancyForStart(int constant) {
        return -(viewDistanceModified() - 1);
    }

    @ModifyConstant(
            method = "buildClouds",
            constant = @Constant(intValue = 4)
    )
    private int fancyForEnd(int constant) {
        return viewDistanceModified();
    }

    @ModifyConstant(
            method = "buildClouds",
            constant = @Constant(intValue = -32)
    )
    private int fastForStart(int constant) {
        return -(viewDistanceModified() * 4);
    }

    @ModifyConstant(
            method = "buildClouds",
            constant = @Constant(intValue = 32)
    )
    private int fastForEnd(int constant) {
        return (viewDistanceModified() * 4);
    }

    //config support for distance scaling
    private int viewDistanceModified() {
        return (int) (lastViewDistance * Config.COMMON.cloudDistanceMultiplier.get());
    }
}