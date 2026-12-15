package com.cultivera.cvera.compat.curios;

import com.cultivera.cvera.Content;
import com.cultivera.cvera.GameBindings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Submits the visible Curios head attachment to the 26.x renderer. */
public final class FlaskRenderer implements ICurioRenderer {
    private static final Identifier TEXTURE = GameBindings.parse(FlaskHeadset.TEXTURE);
    private final ModelPart flask = FlaskHeadset.bake();

    private FlaskRenderer() {}

    /** Register after the item registry is complete on a Curios client. */
    public static void register() {
        ICurioRenderer.register(Content.item("meal_flask"), FlaskRenderer::new);
    }

    @Override
    public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(
            ItemStack stack,
            SlotContext slot,
            PoseStack pose,
            SubmitNodeCollector collector,
            int light,
            S state,
            RenderLayerParent<S, M> parent,
            EntityRendererProvider.Context context,
            float headYaw,
            float headPitch) {
        if (!"head".equals(slot.identifier()) || !(parent.getModel() instanceof HeadedModel model))
            return;
        pose.pushPose();
        FlaskHeadset.position(
                pose,
                model,
                state instanceof HumanoidRenderState human && !human.headEquipment.isEmpty());
        collector.submitModelPart(
                flask,
                pose,
                RenderTypes.entityCutout(TEXTURE),
                light,
                OverlayTexture.NO_OVERLAY,
                null);
        pose.popPose();
    }
}
