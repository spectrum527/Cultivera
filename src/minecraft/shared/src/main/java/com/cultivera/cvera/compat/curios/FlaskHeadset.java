package com.cultivera.cvera.compat.curios;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** Client-only flask, linen band and drinking tube in half-pixel head coordinates. */
final class FlaskHeadset {
    static final String TEXTURE = "cvera:textures/entity/meal_flask.png";

    private FlaskHeadset() {}

    static ModelPart bake() {
        var mesh = new MeshDefinition();
        var parts =
                CubeListBuilder.create()
                        // Wrap the band above the eyes, clear of the skin's hat layer.
                        .texOffs(0, 0)
                        .addBox(-9.5F, -15, -9.5F, 19, 3, 1)
                        .texOffs(0, 0)
                        .addBox(-9.5F, -15, 8.5F, 19, 3, 1)
                        .texOffs(0, 4)
                        .addBox(-9.5F, -15, -8.5F, 1, 3, 17)
                        .texOffs(0, 4)
                        .addBox(8.5F, -15, -8.5F, 1, 3, 17)
                        // Sight glass on the outside, recessed between the two steel collars.
                        .texOffs(0, 24)
                        .addBox(9, -12, -3, 6, 9, 8)
                        .texOffs(32, 24)
                        .addBox(8.5F, -14, -3.5F, 7, 2, 9)
                        .texOffs(32, 24)
                        .addBox(8.5F, -3, -3.5F, 7, 2, 9)
                        .texOffs(40, 0)
                        .addBox(10, -16, -1, 4, 2, 4)
                        // Outlet, hose along the cheek, elbow and short copper mouthpiece.
                        .texOffs(40, 6)
                        .addBox(10.5F, -5, -5, 3, 3, 2)
                        .texOffs(40, 11)
                        .addBox(11, -4.5F, -11.5F, 2, 2, 7)
                        .texOffs(32, 35)
                        .addBox(4, -4.5F, -11.5F, 7, 2, 2)
                        .texOffs(50, 35)
                        .addBox(1, -5, -12, 3, 3, 3);
        mesh.getRoot().addOrReplaceChild("flask", parts, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot().getChild("flask");
    }

    static void position(PoseStack pose, HeadedModel model, boolean helmet) {
        model.getHead().translateAndRotate(pose);
        float width = helmet ? 0.55F : 0.49F;
        pose.scale(width, 0.5F, width);
    }
}
