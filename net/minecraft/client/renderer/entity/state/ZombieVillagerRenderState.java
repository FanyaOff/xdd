package net.minecraft.client.renderer.entity.state;

import net.minecraft.world.entity.npc.villager.VillagerData;

public class ZombieVillagerRenderState extends ZombieRenderState implements VillagerDataHolderRenderState {
  public VillagerData villagerData;
  
  public VillagerData getVillagerData() {
    return this.villagerData;
  }
}
