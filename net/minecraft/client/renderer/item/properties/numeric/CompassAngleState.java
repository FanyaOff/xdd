package net.minecraft.client.renderer.item.properties.numeric;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.BiFunction;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.phys.Vec3;

public class CompassAngleState extends NeedleDirectionHelper {
  public static final MapCodec<CompassAngleState> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Codec.BOOL.optionalFieldOf("wobble", Boolean.valueOf(true)).forGetter(NeedleDirectionHelper::wobble), (App)
        CompassTarget.CODEC.fieldOf("target").forGetter(CompassAngleState::target))
      .apply((Applicative)i, CompassAngleState::new));
  
  private final NeedleDirectionHelper.Wobbler wobbler;
  
  private final NeedleDirectionHelper.Wobbler noTargetWobbler;
  
  private final CompassTarget compassTarget;
  
  private final RandomSource random = RandomSource.create();
  
  public CompassAngleState(boolean wobble, CompassTarget compassTarget) {
    super(wobble);
    this.wobbler = newWobbler(0.8F);
    this.noTargetWobbler = newWobbler(0.8F);
    this.compassTarget = compassTarget;
  }
  
  protected float calculate(ItemStack itemStack, ClientLevel level, int seed, ItemOwner owner) {
    GlobalPos compassTargetPos = this.compassTarget.get(level, itemStack, owner);
    long gameTime = level.getGameTime();
    if (!isValidCompassTargetPos(owner, compassTargetPos))
      return getRandomlySpinningRotation(seed, gameTime); 
    return getRotationTowardsCompassTarget(owner, gameTime, compassTargetPos.pos());
  }
  
  private float getRandomlySpinningRotation(int seed, long gameTime) {
    if (this.noTargetWobbler.shouldUpdate(gameTime))
      this.noTargetWobbler.update(gameTime, this.random.nextFloat()); 
    float targetRotation = this.noTargetWobbler.rotation() + (float)hash(seed) / Integer.MAX_VALUE;
    return Mth.positiveModulo(targetRotation, 1.0F);
  }
  
  private float getRotationTowardsCompassTarget(ItemOwner owner, long gameTime, BlockPos compassTargetPos) {
    float angleToTarget = (float)getAngleFromEntityToPos(owner, compassTargetPos);
    float ownerYRotation = getWrappedVisualRotationY(owner);
    LivingEntity entity = owner.asLivingEntity();
    if (entity instanceof Player) {
      Player player = (Player)entity;
      if (player.isLocalPlayer() && player.level().tickRateManager().runsNormally()) {
        if (this.wobbler.shouldUpdate(gameTime))
          this.wobbler.update(gameTime, 0.5F - (ownerYRotation - 0.25F)); 
        float f = angleToTarget + this.wobbler.rotation();
        return Mth.positiveModulo(f, 1.0F);
      } 
    } 
    float targetRotation = 0.5F - (ownerYRotation - 0.25F - angleToTarget);
    return Mth.positiveModulo(targetRotation, 1.0F);
  }
  
  private static boolean isValidCompassTargetPos(ItemOwner owner, GlobalPos positionToPointTo) {
    return (positionToPointTo != null && positionToPointTo.dimension() == owner.level().dimension() && 
      positionToPointTo.pos().distToCenterSqr(owner.position()) >= 9.999999747378752E-6D);
  }
  
  private static double getAngleFromEntityToPos(ItemOwner owner, BlockPos position) {
    Vec3 target = Vec3.atCenterOf(position);
    Vec3 ownerPosition = owner.position();
    return Math.atan2(target.z() - ownerPosition.z(), target.x() - ownerPosition.x()) / 6.2831854820251465D;
  }
  
  private static float getWrappedVisualRotationY(ItemOwner owner) {
    return Mth.positiveModulo(owner.getVisualRotationYInDegrees() / 360.0F, 1.0F);
  }
  
  private static int hash(int input) {
    return input * 1327217883;
  }
  
  protected CompassTarget target() {
    return this.compassTarget;
  }
  
  public enum CompassTarget implements StringRepresentable {
    NONE("none") {
      public GlobalPos get(ClientLevel level, ItemStack itemStack, ItemOwner owner) {
        return null;
      }
    },
    LODESTONE("lodestone") {
      public GlobalPos get(ClientLevel level, ItemStack itemStack, ItemOwner owner) {
        LodestoneTracker tracker = (LodestoneTracker)itemStack.<LodestoneTracker>get(DataComponents.LODESTONE_TRACKER);
        return (tracker != null) ? (GlobalPos)tracker.target().orElse(null) : null;
      }
    },
    SPAWN("spawn") {
      public GlobalPos get(ClientLevel level, ItemStack itemStack, ItemOwner owner) {
        return level.getRespawnData().globalPos();
      }
    },
    RECOVERY("recovery") {
      public GlobalPos get(ClientLevel level, ItemStack itemStack, ItemOwner owner) {
        LivingEntity entity = (owner == null) ? null : owner.asLivingEntity();
        Player player = (Player)entity;
        return (entity instanceof Player) ? (GlobalPos)player.getLastDeathLocation().orElse(null) : null;
      }
    };
    
    public static final Codec<CompassTarget> CODEC = StringRepresentable.fromEnum(CompassTarget::values);
    
    private final String name;
    
    CompassTarget(String name) {
      this.name = name;
    }
    
    public String getSerializedName() {
      return this.name;
    }
    
    public abstract GlobalPos get(ClientLevel param1ClientLevel, ItemStack param1ItemStack, ItemOwner param1ItemOwner);
  }
}
