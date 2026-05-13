package net.minecraft.world.level.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

public class TntBlock extends Block {
  public static final MapCodec<TntBlock> CODEC = simpleCodec(TntBlock::new);
  
  public MapCodec<TntBlock> codec() {
    return CODEC;
  }
  
  public static final BooleanProperty UNSTABLE = BlockStateProperties.UNSTABLE;
  
  public TntBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(defaultBlockState().setValue(UNSTABLE, Boolean.valueOf(false)));
  }
  
  protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
    if (oldState.is(state.getBlock()))
      return; 
    if (level.hasNeighborSignal(pos) && 
      prime(level, pos))
      level.removeBlock(pos, false); 
  }
  
  protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
    if (level.hasNeighborSignal(pos) && 
      prime(level, pos))
      level.removeBlock(pos, false); 
  }
  
  public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    if (!level.isClientSide() && !(player.getAbilities()).instabuild && (Boolean)state.getValue(UNSTABLE))
      prime(level, pos); 
    return super.playerWillDestroy(level, pos, state, player);
  }
  
  public void wasExploded(ServerLevel level, BlockPos pos, Explosion explosion) {
    if (!level.getGameRules().get(GameRules.TNT_EXPLODES))
      return; 
    PrimedTnt primed = new PrimedTnt(level, (double)pos.getX() + 0.5D, (double)pos.getY(), (double)pos.getZ() + 0.5D, explosion.getIndirectSourceEntity());
    primed.setFuse(PrimedTnt.getRandomShortFuse(primed.getFuse(), level.getRandom()));
    level.addFreshEntity(primed);
  }
  
  public static boolean prime(Level level, BlockPos pos) {
    return prime(level, pos, null);
  }
  
  private static boolean prime(Level level, BlockPos pos, LivingEntity source) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (serverLevel.getGameRules().get(GameRules.TNT_EXPLODES)) {
        PrimedTnt tnt = new PrimedTnt(level, (double)pos.getX() + 0.5D, (double)pos.getY(), (double)pos.getZ() + 0.5D, source);
        level.addFreshEntity(tnt);
        level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(source, GameEvent.PRIME_FUSE, pos);
        return true;
      } 
    } 
    return false;
  }
  
  protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
    if (!itemStack.is(Items.FLINT_AND_STEEL) && !itemStack.is(Items.FIRE_CHARGE))
      return super.useItemOn(itemStack, state, level, pos, player, hand, hitResult); 
    if (prime(level, pos, player)) {
      level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
      Item item = itemStack.getItem();
      if (itemStack.is(Items.FLINT_AND_STEEL)) {
        itemStack.hurtAndBreak(1, player, hand.asEquipmentSlot());
      } else {
        itemStack.consume(1, player);
      } 
      player.awardStat(Stats.ITEM_USED.get(item));
    } else if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      if (!serverLevel.getGameRules().get(GameRules.TNT_EXPLODES)) {
        player.sendOverlayMessage(Component.translatable("block.minecraft.tnt.disabled"));
        return InteractionResult.PASS;
      } 
    } 
    return InteractionResult.SUCCESS;
  }
  
  protected void onProjectileHit(Level level, BlockState state, BlockHitResult blockHit, Projectile projectile) {
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      BlockPos pos = blockHit.getBlockPos();
      Entity owner = projectile.getOwner();
      if (projectile.isOnFire() && projectile.mayInteract(serverLevel, pos)) {
        LivingEntity livingEntity = (LivingEntity)owner;
        if (prime(level, pos, (owner instanceof LivingEntity) ? livingEntity : null))
          level.removeBlock(pos, false); 
      } 
    } 
  }
  
  public boolean dropFromExplosion(Explosion explosion) {
    return false;
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(UNSTABLE);
  }
}
