package net.minecraft.world.item;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class BucketItem extends Item implements DispensibleContainerItem {
  protected final Fluid content;
  
  public BucketItem(Fluid content, Item.Properties properties) {
    super(properties);
    this.content = content;
  }
  
  public InteractionResult use(Level level, Player player, InteractionHand hand) {
    ItemStack itemStack = player.getItemInHand(hand);
    BlockHitResult hitResult = getPlayerPOVHitResult(level, player, getFluidContext());
    if (hitResult.getType() == HitResult.Type.MISS)
      return InteractionResult.PASS; 
    if (hitResult.getType() == HitResult.Type.BLOCK) {
      BlockPos pos = hitResult.getBlockPos();
      Direction direction = hitResult.getDirection();
      BlockPos directionOffsetPos = pos.relative(direction);
      if (!level.mayInteract(player, pos) || !player.mayUseItemAt(directionOffsetPos, direction, itemStack))
        return InteractionResult.FAIL; 
      BlockState clicked = level.getBlockState(pos);
      BlockPos placePos = (clicked.getBlock() instanceof net.minecraft.world.level.block.LiquidBlockContainer && this.content == Fluids.WATER) ? pos : directionOffsetPos;
      if (emptyContents(player, level, placePos, hitResult)) {
        checkExtraContent(player, level, itemStack, placePos);
        if (player instanceof ServerPlayer) {
          ServerPlayer serverPlayer = (ServerPlayer)player;
          if (this.content != Fluids.EMPTY)
            CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, placePos, itemStack); 
        } 
        player.awardStat(Stats.ITEM_USED.get(this));
        ItemStack emptyResult = ItemUtils.createFilledResult(itemStack, player, getEmptySuccessItem(itemStack, player));
        return InteractionResult.SUCCESS.heldItemTransformedTo(emptyResult);
      } 
      if (this.content == Fluids.EMPTY) {
        BlockState blockState = level.getBlockState(pos);
        Block block = blockState.getBlock();
        if (block instanceof BucketPickup) {
          BucketPickup bucketPickupBlock = (BucketPickup)block;
          ItemStack taken = bucketPickupBlock.pickupBlock(player, level, pos, blockState);
          if (!taken.isEmpty()) {
            player.awardStat(Stats.ITEM_USED.get(this));
            bucketPickupBlock.getPickupSound().ifPresent(soundEvent -> player.playSound(soundEvent, 1.0F, 1.0F));
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
            ItemStack result = ItemUtils.createFilledResult(itemStack, player, taken);
            if (!level.isClientSide())
              CriteriaTriggers.FILLED_BUCKET.trigger((ServerPlayer)player, taken); 
            return InteractionResult.SUCCESS.heldItemTransformedTo(result);
          } 
        } 
      } 
      return InteractionResult.FAIL;
    } 
    return InteractionResult.PASS;
  }
  
  public ClipContext.Fluid getFluidContext() {
    return (this.content == Fluids.EMPTY) ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE;
  }
  
  public static ItemStack getEmptySuccessItem(ItemStack itemStack, Player player) {
    if (!player.hasInfiniteMaterials())
      return new ItemStack(Items.BUCKET); 
    return itemStack;
  }
  
  public void checkExtraContent(LivingEntity user, Level level, ItemStack itemStack, BlockPos pos) {}
  
  public boolean emptyContents(LivingEntity user, Level level, BlockPos pos, BlockHitResult hitResult) {
    assert false : "Decompilation failed at line #112 -> offsets [0]";
    assert false : "Decompilation failed at line #113 -> offsets [24]";
    assert false : "Decompilation failed at line #116 -> offsets [26]";
    assert false : "Decompilation failed at line #117 -> offsets [33]";
    assert false : "Decompilation failed at line #118 -> offsets [40]";
    assert false : "Decompilation failed at line #120 -> offsets [51]";
    assert false : "Decompilation failed at line #121 -> offsets [69]";
    assert false : "Decompilation failed at line #122 -> offsets [115]";
    assert false : "Decompilation failed at line #124 -> offsets [145]";
    assert false : "Decompilation failed at line #127 -> offsets [150]";
    assert false : "Decompilation failed at line #130 -> offsets [184]";
    assert false : "Decompilation failed at line #131 -> offsets [217]";
    assert false : "Decompilation failed at line #132 -> offsets [223]";
    assert false : "Decompilation failed at line #133 -> offsets [229]";
    assert false : "Decompilation failed at line #135 -> offsets [235]";
    assert false : "Decompilation failed at line #136 -> offsets [241]";
    assert false : "Decompilation failed at line #138 -> offsets [279, 335]";
    assert false : "Decompilation failed at line #139 -> offsets [289]";
    assert false : "Decompilation failed at line #141 -> offsets [341]";
    assert false : "Decompilation failed at line #144 -> offsets [343]";
    assert false : "Decompilation failed at line #145 -> offsets [368]";
    assert false : "Decompilation failed at line #146 -> offsets [386]";
    assert false : "Decompilation failed at line #147 -> offsets [393]";
    assert false : "Decompilation failed at line #151 -> offsets [395]";
    assert false : "Decompilation failed at line #152 -> offsets [415]";
    assert false : "Decompilation failed at line #156 -> offsets [422]";
    assert false : "Decompilation failed at line #157 -> offsets [453]";
    assert false : "Decompilation failed at line #158 -> offsets [460]";
    assert false : "Decompilation failed at line #161 -> offsets [462]";
  }
  
  protected void playEmptySound(LivingEntity user, LevelAccessor level, BlockPos pos) {
    SoundEvent soundEvent = this.content.is(FluidTags.LAVA) ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
    level.playSound(user, pos, soundEvent, SoundSource.BLOCKS, 1.0F, 1.0F);
    level.gameEvent(user, GameEvent.FLUID_PLACE, pos);
  }
  
  public Fluid getContent() {
    return this.content;
  }
}
