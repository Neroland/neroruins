package za.co.neroland.neroruins.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import za.co.neroland.neroruins.NeroRuinsCommon;
import za.co.neroland.neroruins.gate.PrecursorGateBlockEntity;
import za.co.neroland.neroruins.gate.PrecursorGateCoreBlock;
import za.co.neroland.neroruins.gate.PrecursorGates;

//? if >=1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderTypes;
//?} else {
/*import net.minecraft.client.renderer.RenderType;
*///?}
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
//? if >=26.1 {
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.CameraRenderState;
*///?}
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}

/** Draws the veil in the opening of an open Precursor Gate: nine animated tiles, lit by themselves, seen from both sides. */
//? if >=1.21.9 {
public final class PrecursorGateRenderer
        implements BlockEntityRenderer<PrecursorGateBlockEntity, PrecursorGateRenderer.State> {
//?} else {
/*public final class PrecursorGateRenderer implements BlockEntityRenderer<PrecursorGateBlockEntity> {
*///?}
    private static final Identifier VEIL =
            Identifier.fromNamespaceAndPath(NeroRuinsCommon.MOD_ID, "textures/block/precursor_gate_veil.png");
    private static final int FRAMES = 16;
    private static final int TICKS_PER_FRAME = 3;
    private static final int RANGE = 64;
    private static final int BRIGHT = 0x00F000F0;

    //? if >=1.21.9 {
    public static final class State extends BlockEntityRenderState {
        private boolean open;
        private boolean alongX;
        private int frame;
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(PrecursorGateBlockEntity gate, State state, float partialTick,
            Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(gate, state, partialTick, camera, breaking);
        state.open = open(gate.getBlockState());
        state.alongX = state.open && alongX(gate.getBlockState());
        state.frame = frame(gate);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.open) return;
        boolean alongX = state.alongX;
        int frame = state.frame;
        //? if >=1.21.11 {
        collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(VEIL),
                (last, consumer) -> veil(last, consumer, alongX, frame));
        //?} else {
        /*collector.submitCustomGeometry(pose, RenderType.entityTranslucentEmissive(VEIL),
                (last, consumer) -> veil(last, consumer, alongX, frame));
        *///?}
    }
    //?} else {
    /*@Override
    //? if >=1.21.5 {
    public void render(PrecursorGateBlockEntity gate, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay, Vec3 camera) {
    //?} else {
    /^public void render(PrecursorGateBlockEntity gate, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
    ^///?}
        if (!open(gate.getBlockState())) return;
        veil(pose.last(), buffers.getBuffer(RenderType.entityTranslucentEmissive(VEIL)), alongX(gate.getBlockState()),
                frame(gate));
    }
    *///?}

    private static boolean open(BlockState state) {
        return state.getBlock() instanceof PrecursorGateCoreBlock && state.getValue(PrecursorGateCoreBlock.OPEN);
    }

    private static boolean alongX(BlockState state) {
        return PrecursorGates.along(state.getValue(PrecursorGateCoreBlock.FACING)).getAxis() == Direction.Axis.X;
    }

    private static int frame(PrecursorGateBlockEntity gate) {
        return gate.getLevel() == null ? 0 : (int) (gate.getLevel().getGameTime() / TICKS_PER_FRAME % FRAMES);
    }

    private static void veil(PoseStack.Pose pose, VertexConsumer consumer, boolean alongX, int frame) {
        float top = (float) frame / FRAMES;
        float bottom = (float) (frame + 1) / FRAMES;
        for (int u = -1; u <= 1; u++) {
            for (int y = 1; y <= 3; y++) {
                for (int side = 0; side < 2; side++) {
                    float from = side == 0 ? u : u + 1;
                    float to = side == 0 ? u + 1 : u;
                    float normal = side == 0 ? 1.0F : -1.0F;
                    corner(pose, consumer, alongX, from, y, 0.0F, bottom, normal);
                    corner(pose, consumer, alongX, to, y, 1.0F, bottom, normal);
                    corner(pose, consumer, alongX, to, y + 1, 1.0F, top, normal);
                    corner(pose, consumer, alongX, from, y + 1, 0.0F, top, normal);
                }
            }
        }
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer consumer, boolean alongX, float u, float y,
            float texU, float texV, float normal) {
        float x = alongX ? u : 0.5F;
        float z = alongX ? 0.5F : 1.0F - u;
        float nx = alongX ? 0.0F : normal;
        float nz = alongX ? normal : 0.0F;
        //? if >=1.21 {
        consumer.addVertex(pose, x, y, z).setColor(255, 255, 255, 215).setUv(texU, texV)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(BRIGHT).setNormal(pose, nx, 0.0F, nz);
        //?} else if >=1.20.5 {
        /*consumer.vertex(pose.pose(), x, y, z).color(255, 255, 255, 215).uv(texU, texV)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(BRIGHT).normal(pose, nx, 0.0F, nz).endVertex();
        *///?} else {
        /*consumer.vertex(pose.pose(), x, y, z).color(255, 255, 255, 215).uv(texU, texV)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(BRIGHT).normal(pose.normal(), nx, 0.0F, nz).endVertex();
        *///?}
    }

    @Override
    public int getViewDistance() { return RANGE; }

    public AABB getRenderBoundingBox(PrecursorGateBlockEntity gate) {
        BlockPos pos = gate.getBlockPos();
        return new AABB(pos.getX() - 1, pos.getY(), pos.getZ() - 1, pos.getX() + 2, pos.getY() + 4, pos.getZ() + 2);
    }
}
