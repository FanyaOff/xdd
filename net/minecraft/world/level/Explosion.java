package net.minecraft.world.level;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public interface Explosion {
  static DamageSource getDefaultDamageSource(Level level, Entity source) {
    return level.damageSources().explosion(source, getIndirectSourceEntity(source));
  }
  
  static LivingEntity getIndirectSourceEntity(Entity source) {
    assert false : "Decompilation failed at line #18 -> offsets [0, 108]";
    assert false : "Decompilation failed at line #19 -> offsets [40]";
    assert false : "Decompilation failed at line #20 -> offsets [52]";
    assert false : "Decompilation failed at line #21 -> offsets [63]";
    assert false : "Decompilation failed at line #22 -> offsets [104]";
  }
  
  ServerLevel level();
  
  BlockInteraction getBlockInteraction();
  
  LivingEntity getIndirectSourceEntity();
  
  Entity getDirectSourceEntity();
  
  float radius();
  
  Vec3 center();
  
  boolean canTriggerBlocks();
  
  boolean shouldAffectBlocklikeEntities();
  
  public enum BlockInteraction {
    KEEP(false),
    DESTROY(true),
    DESTROY_WITH_DECAY(true),
    TRIGGER_BLOCK(false);
    
    private final boolean shouldAffectBlocklikeEntities;
    
    BlockInteraction(boolean shouldAffectBlocklikeEntities) {
      this.shouldAffectBlocklikeEntities = shouldAffectBlocklikeEntities;
    }
    
    public boolean shouldAffectBlocklikeEntities() {
      return this.shouldAffectBlocklikeEntities;
    }
  }
}
