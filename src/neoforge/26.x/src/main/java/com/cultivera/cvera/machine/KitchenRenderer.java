package com.cultivera.cvera.machine;

import com.cultivera.cvera.GameBindings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Submits one immutable kitchen frame per working appliance on 26.x clients. */
@EventBusSubscriber(modid = "cvera", value = Dist.CLIENT)
public final class KitchenRenderer
        implements BlockEntityRenderer<MachineNode, KitchenRenderer.State> {
    private final RenderType layer =
            RenderTypes.entityCutoutCull(GameBindings.parse(KitchenMotion.SHEET));

    /** Bind after machine registration. */
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Machines.type(), context -> new KitchenRenderer());
    }

    @Override
    public boolean shouldRender(MachineNode node, Vec3 camera) {
        return KitchenFrame.active(node) && BlockEntityRenderer.super.shouldRender(node, camera);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            MachineNode node, State state, float tick, Vec3 camera, CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(node, state, tick, camera, crumbling);
        state.frame = KitchenFrame.capture(node, tick);
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        var frame = state.frame;
        if (frame == null) return;
        int light = state.lightCoords;
        collector.submitCustomGeometry(
                pose,
                layer,
                (entry, vertices) ->
                        frame.draw(
                                (x, y, z, u, v, nx, ny, nz) ->
                                        vertices.addVertex(entry.pose(), x, y, z)
                                                .setColor(255, 255, 255, 255)
                                                .setUv(u, v)
                                                .setOverlay(OverlayTexture.NO_OVERLAY)
                                                .setLight(light)
                                                .setNormal(entry, nx, ny, nz)));
    }

    static final class State extends BlockEntityRenderState {
        KitchenFrame frame;
    }
}
