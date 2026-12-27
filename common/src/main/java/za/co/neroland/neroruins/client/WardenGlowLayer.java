package za.co.neroland.neroruins.client;

import com.mojang.blaze3d.vertex.PoseStack;
//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.RenderType;
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else {
/*import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
*///?}
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
//? if <1.21.2 {
/*import za.co.neroland.neroruins.guardian.WardenSentinel;
*///?}

/**
 * The Warden Sentinel's lights: the glow texture drawn full-bright over the model. It is dim in phase 1, brighter in
 * phase 2 and pulses at full strength in phase 3.
 */
//? if >=1.21.2 {
public class WardenGlowLayer extends RenderLayer<WardenRenderState, WardenModel> {
//?} else {
/*public class WardenGlowLayer extends RenderLayer<WardenSentinel, WardenModel> {
*///?}
    private static final int FULL_BRIGHT = 0xF000F0;

    //? if >=1.21.2 {
    public WardenGlowLayer(RenderLayerParent<WardenRenderState, WardenModel> parent) {
    //?} else {
    /*public WardenGlowLayer(RenderLayerParent<WardenSentinel, WardenModel> parent) {
    *///?}
        super(parent);
    }

    /** How strong the lights are, 0 to 1. */
    static float strength(int phase, float age) {
        if (phase >= 3) return 0.85F + 0.15F * Mth.sin(age * 0.5F);
        return phase == 2 ? 0.8F : 0.6F;
    }

    /**
     * ARGB for the layer. The eyes blend is translucent from 1.21.2, so the strength is the alpha there; below, the
     * blend is additive and ignores alpha, so the strength scales the colour.
     */
    static int colour(int phase, float age) {
        int k = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, strength(phase, age))));
        //? if >=1.21.2 {
        return (k << 24) | 0xFFFFFF;
        //?} else {
        /*return 0xFF000000 | (k << 16) | (k << 8) | k;
        *///?}
    }

    // The shorter submitModel forms end in the outline colour, not the tint, so the long form is used.
    //? if >=26.3 {
    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, WardenRenderState state,
            float yRot, float xRot) {
        if (state.isInvisible) return;
        collector.submitModel(this.getParentModel(), state, poseStack, RenderTypes.eyes(WardenRenderer.GLOW_TEXTURE),
                FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour(state.phase, state.ageInTicks), null,
                state.outlineColor);
    }
    //?} else if >=1.21.11 {
    /*@Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, WardenRenderState state,
            float yRot, float xRot) {
        if (state.isInvisible) return;
        collector.submitModel(this.getParentModel(), state, poseStack, RenderTypes.eyes(WardenRenderer.GLOW_TEXTURE),
                FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour(state.phase, state.ageInTicks), null,
                state.outlineColor, null);
    }
    *///?} else if >=1.21.9 {
    /*@Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, WardenRenderState state,
            float yRot, float xRot) {
        if (state.isInvisible) return;
        collector.submitModel(this.getParentModel(), state, poseStack, RenderType.eyes(WardenRenderer.GLOW_TEXTURE),
                FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour(state.phase, state.ageInTicks), null,
                state.outlineColor, null);
    }
    *///?} else if >=1.21.2 {
    /*@Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, WardenRenderState state,
            float yRot, float xRot) {
        if (state.isInvisible) return;
        VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(WardenRenderer.GLOW_TEXTURE));
        this.getParentModel().renderToBuffer(poseStack, consumer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                colour(state.phase, state.ageInTicks));
    }
    *///?} else if >=1.21 {
    /*@Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, WardenSentinel entity,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
            float headPitch) {
        if (entity.isInvisible()) return;
        VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(WardenRenderer.GLOW_TEXTURE));
        this.getParentModel().renderToBuffer(poseStack, consumer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                colour(entity.phase(), ageInTicks));
    }
    *///?} else {
    /*@Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int light, WardenSentinel entity,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw,
            float headPitch) {
        if (entity.isInvisible()) return;
        VertexConsumer consumer = buffers.getBuffer(RenderType.eyes(WardenRenderer.GLOW_TEXTURE));
        float k = Math.max(0.0F, Math.min(1.0F, strength(entity.phase(), ageInTicks)));
        this.getParentModel().renderToBuffer(poseStack, consumer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                k, k, k, 1.0F);
    }
    *///?}
}
