package net.minecraft.client.model.animal.wolf;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.util.Mth;

public abstract class WolfModel extends EntityModel<WolfRenderState> {
  protected final ModelPart head;
  
  protected final ModelPart body;
  
  protected final ModelPart rightHindLeg;
  
  protected final ModelPart leftHindLeg;
  
  protected final ModelPart rightFrontLeg;
  
  protected final ModelPart leftFrontLeg;
  
  protected final ModelPart tail;
  
  public WolfModel(ModelPart root) {
    super(root);
    this.head = root.getChild("head");
    this.body = root.getChild("body");
    this.rightHindLeg = root.getChild("right_hind_leg");
    this.leftHindLeg = root.getChild("left_hind_leg");
    this.rightFrontLeg = root.getChild("right_front_leg");
    this.leftFrontLeg = root.getChild("left_front_leg");
    this.tail = root.getChild("tail");
  }
  
  public void setupAnim(WolfRenderState state) {
    super.setupAnim(state);
    float animationPos = state.walkAnimationPos;
    float animationSpeed = state.walkAnimationSpeed;
    if (state.isAngry) {
      this.tail.yRot = 0.0F;
    } else {
      this.tail.yRot = Mth.cos((double)(animationPos * 0.6662F)) * 1.4F * animationSpeed;
    } 
    if (state.isSitting) {
      setSittingPose(state);
    } else {
      this.rightHindLeg.xRot = Mth.cos((double)(animationPos * 0.6662F)) * 1.4F * animationSpeed;
      this.leftHindLeg.xRot = Mth.cos((double)(animationPos * 0.6662F + 3.1415927F)) * 1.4F * animationSpeed;
      this.rightFrontLeg.xRot = Mth.cos((double)(animationPos * 0.6662F + 3.1415927F)) * 1.4F * animationSpeed;
      this.leftFrontLeg.xRot = Mth.cos((double)(animationPos * 0.6662F)) * 1.4F * animationSpeed;
    } 
    shakeOffWater(state);
    this.head.xRot = state.xRot * 0.017453292F;
    this.head.yRot = state.yRot * 0.017453292F;
    this.tail.xRot = state.tailAngle;
  }
  
  protected void shakeOffWater(WolfRenderState state) {
    this.body.zRot = state.getBodyRollAngle(-0.16F);
  }
  
  protected void setSittingPose(WolfRenderState state) {
    float ageScale = state.ageScale;
    this.body.y += 4.0F * ageScale;
    this.body.z -= 2.0F * ageScale;
    this.body.xRot = 0.7853982F;
    this.tail.y += 9.0F * ageScale;
    this.tail.z -= 2.0F * ageScale;
    this.rightHindLeg.y += 6.7F * ageScale;
    this.rightHindLeg.z -= 5.0F * ageScale;
    this.rightHindLeg.xRot = 4.712389F;
    this.leftHindLeg.y += 6.7F * ageScale;
    this.leftHindLeg.z -= 5.0F * ageScale;
    this.leftHindLeg.xRot = 4.712389F;
    this.rightFrontLeg.xRot = 5.811947F;
    this.rightFrontLeg.x += 0.01F * ageScale;
    this.rightFrontLeg.y += 1.0F * ageScale;
    this.leftFrontLeg.xRot = 5.811947F;
    this.leftFrontLeg.x -= 0.01F * ageScale;
    this.leftFrontLeg.y += 1.0F * ageScale;
  }
}
