package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public abstract class AbstractCandleBlock extends Block {
  public static final int LIGHT_PER_CANDLE = 3;
  
  public static final BooleanProperty LIT = BlockStateProperties.LIT;
  
  protected AbstractCandleBlock(BlockBehaviour.Properties properties) {
    super(properties);
  }
  
  public static boolean isLit(BlockState state) {
    return (state.hasProperty(LIT) && (state.is(BlockTags.CANDLES) || state.is(BlockTags.CANDLE_CAKES)) && (Boolean)state.getValue(LIT));
  }
  
  protected void onProjectileHit(Level level, BlockState state, BlockHitResult blockHit, Projectile projectile) {
    if (!level.isClientSide() && projectile.isOnFire() && canBeLit(state))
      setLit(level, state, blockHit.getBlockPos(), true); 
  }
  
  protected boolean canBeLit(BlockState state) {
    return !((Boolean)state.getValue(LIT));
  }
  
  public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
    if (!((Boolean)state.getValue(LIT)))
      return; 
    getParticleOffsets(state).forEach(particlePos -> addParticlesAndSound(level, particlePos.add((double)pos.getX(), (double)pos.getY(), (double)pos.getZ()), random));
  }
  
  private static void addParticlesAndSound(Level level, Vec3 pos, RandomSource random) {
    float chance = random.nextFloat();
    if (chance < 0.3F) {
      level.addParticle(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 0.0D, 0.0D, 0.0D);
      if (chance < 0.17F)
        level.playLocalSound(pos.x + 0.5D, pos.y + 0.5D, pos.z + 0.5D, SoundEvents.CANDLE_AMBIENT, SoundSource.BLOCKS, 1.0F + random.nextFloat(), random.nextFloat() * 0.7F + 0.3F, false); 
    } 
    level.addParticle(ParticleTypes.SMALL_FLAME, pos.x, pos.y, pos.z, 0.0D, 0.0D, 0.0D);
  }
  
  public static void extinguish(Player player, BlockState state, LevelAccessor level, BlockPos pos) {
    setLit(level, state, pos, false);
    if (state.getBlock() instanceof AbstractCandleBlock)
      ((AbstractCandleBlock)state.getBlock()).getParticleOffsets(state).forEach(particlePos -> level.addParticle(ParticleTypes.SMOKE, (double)pos.getX() + particlePos.x(), (double)pos.getY() + particlePos.y(), (double)pos.getZ() + particlePos.z(), 0.0D, 0.10000000149011612D, 0.0D)); 
    level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
  }
  
  private static void setLit(LevelAccessor level, BlockState state, BlockPos pos, boolean lit) {
    level.setBlock(pos, state.setValue(LIT, Boolean.valueOf(lit)), 11);
  }
  
  protected void onExplosionHit(BlockState state, ServerLevel level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> onHit) {
    if (explosion.canTriggerBlocks() && (Boolean)state.getValue(LIT))
      extinguish(null, state, level, pos); 
    super.onExplosionHit(state, level, pos, explosion, onHit);
  }
  
  protected abstract MapCodec<? extends AbstractCandleBlock> codec();
  
  protected abstract Iterable<Vec3> getParticleOffsets(BlockState paramBlockState);
}
