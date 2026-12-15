package com.cultivera.cvera.machine;

import com.cultivera.cvera.GameBindings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Renders the moving kitchen fittings on Forge clients only. */
@Mod.EventBusSubscriber(modid = "cvera", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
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
                        vertices.vertex(entry.pose(), x, y, z)
                                .color(255, 255, 255, 255)
                                .uv(u, v)
                                .overlayCoords(overlay)
                                .uv2(light)
                                .normal(entry.normal(), nx, ny, nz)
                                .endVertex());
    }
}
