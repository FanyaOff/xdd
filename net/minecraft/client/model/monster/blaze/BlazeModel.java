package net.minecraft.client.model.monster.blaze;

import java.util.Arrays;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

public class BlazeModel extends EntityModel<LivingEntityRenderState> {
  private final ModelPart[] upperBodyParts;
  
  private final ModelPart head;
  
  public BlazeModel(ModelPart root) {
    super(root);
    this.head = root.getChild("head");
    this.upperBodyParts = new ModelPart[12];
    Arrays.setAll(this.upperBodyParts, i -> root.getChild(getPartName(i)));
  }
  
  private static String getPartName(int i) {
    return "part" + i;
  }
  
  public static LayerDefinition createBodyLayer() {
    MeshDefinition mesh = new MeshDefinition();
    PartDefinition root = mesh.getRoot();
    root.addOrReplaceChild("head", 
        CubeListBuilder.create()
        .texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
    float angle = 0.0F;
    CubeListBuilder rod = CubeListBuilder.create()
      .texOffs(0, 16).addBox(0.0F, 0.0F, 0.0F, 2.0F, 8.0F, 2.0F);
    for (int k = 0; k < 4; k++) {
      float x = Mth.cos((double)angle) * 9.0F;
      float y = -2.0F + Mth.cos((double)((float)(k * 2) * 0.25F));
      float z = Mth.sin((double)angle) * 9.0F;
      root.addOrReplaceChild(getPartName(k), rod, PartPose.offset(x, y, z));
      angle += 1.5707964F;
    } 
    angle = 0.7853982F;
    for (int j = 4; j < 8; j++) {
      float x = Mth.cos((double)angle) * 7.0F;
      float y = 2.0F + Mth.cos((double)((float)(j * 2) * 0.25F));
      float z = Mth.sin((double)angle) * 7.0F;
      root.addOrReplaceChild(getPartName(j), rod, PartPose.offset(x, y, z));
      angle += 1.5707964F;
    } 
    angle = 0.47123894F;
    for (int i = 8; i < 12; i++) {
      float x = Mth.cos((double)angle) * 5.0F;
      float y = 11.0F + Mth.cos((double)((float)i * 1.5F * 0.5F));
      float z = Mth.sin((double)angle) * 5.0F;
      root.addOrReplaceChild(getPartName(i), rod, PartPose.offset(x, y, z));
      angle += 1.5707964F;
    } 
    return LayerDefinition.create(mesh, 64, 32);
  }
  
  public void setupAnim(LivingEntityRenderState state) {
    super.setupAnim(state);
    float angle = state.ageInTicks * 3.1415927F * -0.1F;
    for (int k = 0; k < 4; k++) {
      (this.upperBodyParts[k]).y = -2.0F + Mth.cos((double)(((float)(k * 2) + state.ageInTicks) * 0.25F));
      (this.upperBodyParts[k]).x = Mth.cos((double)angle) * 9.0F;
      (this.upperBodyParts[k]).z = Mth.sin((double)angle) * 9.0F;
      angle += 1.5707964F;
    } 
    angle = 0.7853982F + state.ageInTicks * 3.1415927F * 0.03F;
    for (int j = 4; j < 8; j++) {
      (this.upperBodyParts[j]).y = 2.0F + Mth.cos((double)(((float)(j * 2) + state.ageInTicks) * 0.25F));
      (this.upperBodyParts[j]).x = Mth.cos((double)angle) * 7.0F;
      (this.upperBodyParts[j]).z = Mth.sin((double)angle) * 7.0F;
      angle += 1.5707964F;
    } 
    angle = 0.47123894F + state.ageInTicks * 3.1415927F * -0.05F;
    for (int i = 8; i < 12; i++) {
      (this.upperBodyParts[i]).y = 11.0F + Mth.cos((double)(((float)i * 1.5F + state.ageInTicks) * 0.5F));
      (this.upperBodyParts[i]).x = Mth.cos((double)angle) * 5.0F;
      (this.upperBodyParts[i]).z = Mth.sin((double)angle) * 5.0F;
      angle += 1.5707964F;
    } 
    this.head.yRot = state.yRot * 0.017453292F;
    this.head.xRot = state.xRot * 0.017453292F;
  }
}
