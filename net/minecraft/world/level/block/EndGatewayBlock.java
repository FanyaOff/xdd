package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

public class EndGatewayBlock extends BaseEntityBlock implements Portal {
  public static final MapCodec<EndGatewayBlock> CODEC = simpleCodec(EndGatewayBlock::new);
  
  public MapCodec<EndGatewayBlock> codec() {
    return CODEC;
  }
  
  protected EndGatewayBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
    return new TheEndGatewayBlockEntity(worldPosition, blockState);
  }
  
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
    return createTickerHelper(type, BlockEntityTypes.END_GATEWAY, level.isClientSide() ? TheEndGatewayBlockEntity::beamAnimationTick : TheEndGatewayBlockEntity::portalTick);
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    TheEndGatewayBlockEntity theEndGatewayBlockEntity;
    BlockEntity blockEntity = level.getBlockEntity(pos);
    if (blockEntity instanceof TheEndGatewayBlockEntity) {
      theEndGatewayBlockEntity = (TheEndGatewayBlockEntity)blockEntity;
    } else {
      return;
    } 
    int particleCount = theEndGatewayBlockEntity.getParticleAmount();
    for (int i = 0; i < particleCount; i++) {
      double x = (double)pos.getX() + random.nextDouble();
      double y = (double)pos.getY() + random.nextDouble();
      double z = (double)pos.getZ() + random.nextDouble();
      double xa = (random.nextDouble() - 0.5D) * 0.5D;
      double ya = (random.nextDouble() - 0.5D) * 0.5D;
      double za = (random.nextDouble() - 0.5D) * 0.5D;
      int flip = random.nextInt(2) * 2 - 1;
      if (random.nextBoolean()) {
        z = (double)pos.getZ() + 0.5D + 0.25D * (double)flip;
        za = (double)(random.nextFloat() * 2.0F * (float)flip);
      } else {
        x = (double)pos.getX() + 0.5D + 0.25D * (double)flip;
        xa = (double)(random.nextFloat() * 2.0F * (float)flip);
      } 
      level.addParticle(ParticleTypes.PORTAL, x, y, z, xa, ya, za);
    } 
  }
  
  protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
    return ItemStack.EMPTY;
  }
  
  protected boolean canBeReplaced(BlockState state, Fluid fluid) {
    return false;
  }
  
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (entity.canUsePortal(false)) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (!level.isClientSide() && blockEntity instanceof TheEndGatewayBlockEntity) {
        TheEndGatewayBlockEntity endGatewayBlockEntity = (TheEndGatewayBlockEntity)blockEntity;
        if (!endGatewayBlockEntity.isCoolingDown()) {
          entity.setAsInsidePortal(this, pos);
          TheEndGatewayBlockEntity.triggerCooldown(level, pos, state, endGatewayBlockEntity);
        } 
      } 
    } 
  }
  
  public TeleportTransition getPortalDestination(ServerLevel currentLevel, Entity entity, BlockPos portalEntryPos) {
    TheEndGatewayBlockEntity endGatewayBlockEntity;
    BlockEntity blockEntity = currentLevel.getBlockEntity(portalEntryPos);
    if (blockEntity instanceof TheEndGatewayBlockEntity) {
      endGatewayBlockEntity = (TheEndGatewayBlockEntity)blockEntity;
    } else {
      return null;
    } 
    Vec3 teleportPosition = endGatewayBlockEntity.getPortalPosition(currentLevel, portalEntryPos);
    if (teleportPosition == null)
      return null; 
    if (entity instanceof net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl)
      return new TeleportTransition(currentLevel, teleportPosition, Vec3.ZERO, 0.0F, 0.0F, 




          
          Set.of(), TeleportTransition.PLACE_PORTAL_TICKET); 
    return new TeleportTransition(currentLevel, teleportPosition, Vec3.ZERO, 0.0F, 0.0F, 




        
        Relative.union(new Set[] { Relative.DELTA, Relative.ROTATION }), TeleportTransition.PLACE_PORTAL_TICKET);
  }
  
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.INVISIBLE;
  }
}
