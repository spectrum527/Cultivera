package com.cultivera.cvera.compat.curios;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.GameBindings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Draws the wearable only when Curios requests a visible head attachment. */
public final class FlaskRenderer implements ICurioRenderer {
    private static final ResourceLocation TEXTURE = GameBindings.parse(FlaskHeadset.TEXTURE);
    private final ModelPart flask = FlaskHeadset.bake();

    private FlaskRenderer() {}

    /** Register after the item registry is complete on a Curios client. */
    public static void register() {
        CuriosRendererRegistry.register(Content.item("meal_flask"), FlaskRenderer::new);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack,
            SlotContext slot,
            PoseStack pose,
            RenderLayerParent<T, M> parent,
            MultiBufferSource buffers,
            int light,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float age,
            float headYaw,
            float headPitch) {
        if (!"head".equals(slot.identifier()) || !(parent.getModel() instanceof HeadedModel model))
            return;
        pose.pushPose();
        FlaskHeadset.position(
                pose, model, !slot.entity().getItemBySlot(EquipmentSlot.HEAD).isEmpty());
        flask.render(
                pose,
                buffers.getBuffer(RenderType.entityCutout(TEXTURE)),
                light,
                OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
