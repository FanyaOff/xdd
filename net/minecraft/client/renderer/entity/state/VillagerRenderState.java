package net.minecraft.client.renderer.entity.state;

import net.minecraft.world.entity.npc.villager.VillagerData;

public class VillagerRenderState extends HoldingEntityRenderState implements VillagerDataHolderRenderState {
  public boolean isUnhappy;
  
  public VillagerData villagerData;
  
  public VillagerData getVillagerData() {
    return this.villagerData;
  }
}
