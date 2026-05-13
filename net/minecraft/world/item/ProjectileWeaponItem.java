package net.minecraft.world.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

public abstract class ProjectileWeaponItem extends Item {
  public static final Predicate<ItemStack> ARROW_ONLY = itemStack -> itemStack.is(ItemTags.ARROWS);
  
  public static final Predicate<ItemStack> ARROW_OR_FIREWORK = ARROW_ONLY.or(itemStack -> itemStack.is(Items.FIREWORK_ROCKET));
  
  public ProjectileWeaponItem(Item.Properties properties) {
    super(properties);
  }
  
  public Predicate<ItemStack> getSupportedHeldProjectiles() {
    return getAllSupportedProjectiles();
  }
  
  public static ItemStack getHeldProjectile(LivingEntity entity, Predicate<ItemStack> valid) {
    if (valid.test(entity.getItemInHand(InteractionHand.OFF_HAND)))
      return entity.getItemInHand(InteractionHand.OFF_HAND); 
    if (valid.test(entity.getItemInHand(InteractionHand.MAIN_HAND)))
      return entity.getItemInHand(InteractionHand.MAIN_HAND); 
    return ItemStack.EMPTY;
  }
  
  protected void shoot(ServerLevel level, LivingEntity shooter, InteractionHand hand, ItemStack weapon, List<ItemStack> projectiles, float power, float uncertainty, boolean isCrit, LivingEntity targetOverride) {
    float maxAngle = EnchantmentHelper.processProjectileSpread(level, weapon, shooter, 0.0F);
    float angleStep = (projectiles.size() == 1) ? 0.0F : (2.0F * maxAngle / (float)(projectiles.size() - 1));
    float angleOffset = (float)((projectiles.size() - 1) % 2) * angleStep / 2.0F;
    float direction = 1.0F;
    for (int i = 0; i < projectiles.size(); i++) {
      ItemStack projectile = projectiles.get(i);
      if (!projectile.isEmpty()) {
        float angle = angleOffset + direction * (float)((i + 1) / 2) * angleStep;
        direction = -direction;
        int index = i;
        Projectile.spawnProjectile(
            createProjectile(level, shooter, weapon, projectile, isCrit), level, projectile, projectileEntity -> 

            
            shootProjectile(shooter, projectileEntity, index, power, uncertainty, angle, targetOverride));
        weapon.hurtAndBreak(getDurabilityUse(projectile), shooter, hand.asEquipmentSlot());
        if (weapon.isEmpty())
          break; 
      } 
    } 
  }
  
  protected int getDurabilityUse(ItemStack projectile) {
    return 1;
  }
  
  protected Projectile createProjectile(Level level, LivingEntity shooter, ItemStack weapon, ItemStack projectile, boolean isCrit) {
    Item item = projectile.getItem();
    ArrowItem arrowItem1 = (ArrowItem)item, arrowItem = (item instanceof ArrowItem) ? arrowItem1 : (ArrowItem)Items.ARROW;
    AbstractArrow arrow = arrowItem.createArrow(level, projectile, shooter, weapon);
    if (isCrit)
      arrow.setCritArrow(true); 
    return arrow;
  }
  
  protected static List<ItemStack> draw(ItemStack weapon, ItemStack projectile, LivingEntity shooter) {
    if (projectile.isEmpty())
      return List.of(); 
    Level level = shooter.level();
    ServerLevel serverLevel = (ServerLevel)level;
    int numProjectiles = (level instanceof ServerLevel) ? EnchantmentHelper.processProjectileCount(serverLevel, weapon, shooter, 1) : 1;
    List<ItemStack> drawn = new ArrayList<>(numProjectiles);
    ItemStack projectileCopy = projectile.copy();
    for (int i = 0; i < numProjectiles; i++) {
      ItemStack drawnStack = useAmmo(weapon, (i == 0) ? projectile : projectileCopy, shooter, (i > 0));
      if (!drawnStack.isEmpty())
        drawn.add(drawnStack); 
    } 
    return drawn;
  }
  
  protected static ItemStack useAmmo(ItemStack weapon, ItemStack projectile, LivingEntity holder, boolean forceInfinite) {
    assert false : "Decompilation failed at line #115 -> offsets [0]";
    assert false : "Decompilation failed at line #116 -> offsets [46]";
    assert false : "Decompilation failed at line #117 -> offsets [55]";
    assert false : "Decompilation failed at line #119 -> offsets [59]";
    assert false : "Decompilation failed at line #120 -> offsets [64]";
    assert false : "Decompilation failed at line #121 -> offsets [71]";
    assert false : "Decompilation failed at line #122 -> offsets [83]";
    assert false : "Decompilation failed at line #124 -> offsets [86]";
    assert false : "Decompilation failed at line #125 -> offsets [94]";
    assert false : "Decompilation failed at line #127 -> offsets [114]";
    assert false : "Decompilation failed at line #129 -> offsets [123]";
  }
  
  public abstract Predicate<ItemStack> getAllSupportedProjectiles();
  
  public abstract int getDefaultProjectileRange();
  
  protected abstract void shootProjectile(LivingEntity paramLivingEntity1, Projectile paramProjectile, int paramInt, float paramFloat1, float paramFloat2, float paramFloat3, LivingEntity paramLivingEntity2);
}
