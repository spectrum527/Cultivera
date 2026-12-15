package com.cultivera.cvera.machine;

import com.cultivera.cvera.GameBindings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Renders the moving kitchen fittings on NeoForge clients only. */
@EventBusSubscriber(modid = "cvera", value = Dist.CLIENT)
public final class KitchenRenderer implements BlockEntityRenderer<MachineNode> {
    private final RenderType layer =
            RenderType.entityCutout(GameBindings.parse(KitchenMotion.SHEET));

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
    public void render(
            MachineNode node,
            float tick,
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            int overlay) {
        var frame = KitchenFrame.capture(node, tick);
        if (frame == null) return;
        var vertices = buffers.getBuffer(layer);
        var entry = pose.last();
        frame.draw(
                (x, y, z, u, v, nx, ny, nz) ->
                        vertices.addVertex(entry.pose(), x, y, z)
                                .setColor(255, 255, 255, 255)
                                .setUv(u, v)
                                .setOverlay(overlay)
                                .setLight(light)
                                .setNormal(entry, nx, ny, nz));
    }
}
