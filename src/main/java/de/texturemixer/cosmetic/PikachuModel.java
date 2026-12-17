package de.texturemixer.cosmetic;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

final class PikachuModel extends EntityModel<PikachuState> {
    private final ModelPart body, head, leftEar, rightEar, tail, leftEye, rightEye, leftGlint, rightGlint;
    PikachuModel() { this(create()); }
    private PikachuModel(ModelPart root) {
        super(root);
        body = root.getChild("body"); head = body.getChild("head");
        leftEar = head.getChild("left_ear"); rightEar = head.getChild("right_ear");
        tail = body.getChild("tail");
        leftEye = head.getChild("eye_l"); rightEye = head.getChild("eye_r");
        leftGlint = leftEye.getChild("glint"); rightGlint = rightEye.getChild("glint");
    }
    private static CubeListBuilder box(int material, float x,float y,float z,float w,float h,float d) {
        return CubeListBuilder.create().texOffs(0, material * 32 + 1).addBox(x,y,z,w,h,d);
    }
    private static ModelPart create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", box(0,-3,-7,-2,6,7,4), PartPose.ZERO);
        body.addOrReplaceChild("belly",box(1,-2,-5.2f,-2.08f,4,4,0.2f),PartPose.ZERO);
        for (int sign : new int[]{-1,1}) {
            body.addOrReplaceChild("foot"+sign,box(0,-1.4f,-1,-2.7f,2.8f,1.5f,4),PartPose.offset(sign*2,0,0));
            body.addOrReplaceChild("arm"+sign,box(0,-0.7f,0,-0.8f,1.4f,3.3f,1.6f),
                PartPose.offsetAndRotation(sign*2.8f,-6,-1, -0.28f,0,sign*-0.16f));
        }
        PartDefinition head = body.addOrReplaceChild("head",box(0,-3.5f,-5,-3,7,5.5f,5.5f),PartPose.offset(0,-6.7f,-0.3f));
        for (int sign : new int[]{-1,1}) {
            String suffix = sign == -1 ? "r" : "l";
            PartDefinition eye = head.addOrReplaceChild("eye_"+suffix,box(2,-0.7f,-0.9f,-0.2f,1.4f,1.8f,0.35f),
                PartPose.offset(sign*1.75f,-2.8f,-3.13f));
            eye.addOrReplaceChild("glint",box(4,-0.35f,-0.65f,-0.24f,0.55f,0.55f,0.2f),PartPose.ZERO);
            head.addOrReplaceChild("cheek"+sign,box(3,-0.75f,-0.6f,-0.15f,1.5f,1.2f,0.25f),PartPose.offset(sign*2.6f,-1.0f,-3.13f));
            PartDefinition ear = head.addOrReplaceChild(sign == -1 ? "right_ear" : "left_ear",
                box(0,-.72f,-5.5f,-.48f,1.44f,5.5f,.96f),
                PartPose.offsetAndRotation(sign*2.1f,-4.5f,0, -0.08f,0,sign*0.26f));
            // Rounded capsule contour, retaining the original ear length and pivots.
            ear.addOrReplaceChild("soft_sides",box(0,-.9f,-4.85f,-.34f,1.8f,4.35f,.68f),PartPose.ZERO);
            ear.addOrReplaceChild("tip",box(2,-.76f,-6.3f,-.46f,1.52f,1.05f,.92f),PartPose.ZERO);
            ear.addOrReplaceChild("tip_round",box(2,-.64f,-6.85f,-.39f,1.28f,.60f,.78f),PartPose.ZERO);
            ear.addOrReplaceChild("tip_cap",box(2,-.44f,-7.26f,-.29f,.88f,.46f,.58f),PartPose.ZERO);
            ear.addOrReplaceChild("tip_end",box(2,-.22f,-7.5f,-.18f,.44f,.28f,.36f),PartPose.ZERO);
            ear.addOrReplaceChild("inside",box(1,-.38f,-4.8f,-.53f,.76f,4,.1f),PartPose.ZERO);
        }
        head.addOrReplaceChild("nose",box(2,-0.3f,-0.3f,-0.3f,0.6f,0.4f,0.4f),PartPose.offset(0,-1.5f,-3.1f));
        head.addOrReplaceChild("mouth",box(2,-0.55f,0,-0.1f,1.1f,0.18f,0.18f),PartPose.offset(0,-0.65f,-3.1f));
        body.addOrReplaceChild("tail",box(5,-.4f,-1.4f,-.35f,.8f,1.4f,.7f),PartPose.offset(0,-2,3));
        return PikachuTail.install(LayerDefinition.create(mesh,64,192).bakeRoot());
    }
    @Override public void setupAnim(PikachuState state) {
        super.setupAnim(state);
        float t = state.ageInTicks;
        body.y = Mth.sin(t*0.09f)*0.10f;
        body.zRot = Mth.sin(t*0.045f)*0.015f;
        head.yRot = Mth.sin(t*0.025f)*0.14f;
        head.xRot = Mth.sin(t*0.038f)*0.055f;
        head.zRot = Mth.sin(t*0.019f)*0.07f;
        float cycle = t % 170;
        float twitch = cycle > 135 && cycle < 155 ? Mth.sin((cycle-135)*Mth.PI/10)*0.11f : 0;
        leftEar.zRot += twitch; rightEar.xRot += twitch*0.65f;
        tail.yRot = Mth.sin(t*0.08f)*0.14f; tail.xScale=state.left?1:-1; tail.x=state.left?1.8f:-1.8f;
        float blinkPhase = t % 97;
        float openness = blinkPhase < 5 ? Math.max(0.07f,Math.abs(blinkPhase-2.5f)/2.5f) : 1;
        leftEye.yScale = rightEye.yScale = openness;
        leftGlint.visible = rightGlint.visible = openness > 0.5f;
    }
}





