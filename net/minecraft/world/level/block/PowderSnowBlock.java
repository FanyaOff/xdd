package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PowderSnowBlock extends Block implements BucketPickup {
  public static final MapCodec<PowderSnowBlock> CODEC = simpleCodec(PowderSnowBlock::new);
  
  private static final float HORIZONTAL_PARTICLE_MOMENTUM_FACTOR = 0.083333336F;
  
  private static final float IN_BLOCK_HORIZONTAL_SPEED_MULTIPLIER = 0.9F;
  
  private static final float IN_BLOCK_VERTICAL_SPEED_MULTIPLIER = 1.5F;
  
  private static final float NUM_BLOCKS_TO_FALL_INTO_BLOCK = 2.5F;
  
  public MapCodec<PowderSnowBlock> codec() {
    return CODEC;
  }
  
  private static final VoxelShape FALLING_COLLISION_SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 0.8999999761581421D, 1.0D);
  
  private static final double MINIMUM_FALL_DISTANCE_FOR_SOUND = 4.0D;
  
  private static final double MINIMUM_FALL_DISTANCE_FOR_BIG_SOUND = 7.0D;
  
  public PowderSnowBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  protected boolean skipRendering(BlockState state, BlockState neighborState, Direction direction) {
    if (neighborState.is(this))
      return true; 
    return super.skipRendering(state, neighborState, direction);
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (!(entity instanceof LivingEntity) || entity.getInBlockState().is(this)) {
      entity.makeStuckInBlock(state, new Vec3(0.8999999761581421D, 1.5D, 0.8999999761581421D));
      if (level.isClientSide()) {
        RandomSource random = level.getRandom();
        boolean isMoving = (entity.xOld != entity.getX() || entity.zOld != entity.getZ());
        if (isMoving && random.nextBoolean())
          level.addParticle(ParticleTypes.SNOWFLAKE, entity.getX(), (double)(pos.getY() + 1), entity.getZ(), (double)(Mth.randomBetween(random, -1.0F, 1.0F) * 0.083333336F), 0.05000000074505806D, (double)(Mth.randomBetween(random, -1.0F, 1.0F) * 0.083333336F)); 
      } 
    } 
    BlockPos position = pos.immutable();
    effectApplier.runBefore(InsideBlockEffectType.EXTINGUISH, e -> {
          if (level instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            if (e.isOnFire() && (serverLevel.getGameRules().get(GameRules.MOB_GRIEFING) || e instanceof net.minecraft.world.entity.player.Player) && e.mayInteract(serverLevel, position))
              level.destroyBlock(position, false); 
          } 
        });
    effectApplier.apply(InsideBlockEffectType.FREEZE);
    effectApplier.apply(InsideBlockEffectType.EXTINGUISH);
  }
  
  public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
    LivingEntity livingEntity;
    if (fallDistance >= 4.0D && entity instanceof LivingEntity) {
      livingEntity = (LivingEntity)entity;
    } else {
      return;
    } 
    LivingEntity.Fallsounds entityFallsounds = livingEntity.getFallSounds();
    SoundEvent fallSound = (fallDistance < 7.0D) ? entityFallsounds.small() : entityFallsounds.big();
    entity.playSound(fallSound, 1.0F, 1.0F);
  }
  
  protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
    VoxelShape collisionShape = getCollisionShape(state, level, pos, CollisionContext.of(entity));
    return collisionShape.isEmpty() ? Shapes.block() : collisionShape;
  }
  
  protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    if (!context.isPlacement() && context instanceof EntityCollisionContext) {
      EntityCollisionContext entityCollisionContext = (EntityCollisionContext)context;
      Entity entity = entityCollisionContext.getEntity();
      if (entity != null) {
        if (entity.fallDistance > 2.5D)
          return FALLING_COLLISION_SHAPE; 
        boolean isFallingBlock = entity instanceof net.minecraft.world.entity.item.FallingBlockEntity;
        if (isFallingBlock || (canEntityWalkOnPowderSnow(entity) && context.isAbove(Shapes.block(), pos, false) && !context.isDescending()))
          return super.getCollisionShape(state, level, pos, context); 
      } 
    } 
    return Shapes.empty();
  }
  
  protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return Shapes.empty();
  }
  
  public static boolean canEntityWalkOnPowderSnow(Entity entity) {
    if (entity.is(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS))
      return true; 
    if (entity instanceof LivingEntity) {
      LivingEntity livingEntity = (LivingEntity)entity;
      return livingEntity.getItemBySlot(EquipmentSlot.FEET).is(Items.LEATHER_BOOTS);
    } 
    return false;
  }
  
  public ItemStack pickupBlock(LivingEntity user, LevelAccessor level, BlockPos pos, BlockState state) {
    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
    if (!level.isClientSide())
      level.levelEvent(2001, pos, Block.getId(state)); 
    return new ItemStack(Items.POWDER_SNOW_BUCKET);
  }
  
  public Optional<SoundEvent> getPickupSound() {
    return Optional.of(SoundEvents.BUCKET_FILL_POWDER_SNOW);
  }
  
  protected boolean isPathfindable(BlockState state, PathComputationType type) {
    return true;
  }
}
