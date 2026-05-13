package net.minecraft.world.item;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.gameevent.GameEvent;

public class AxeItem extends Item {
  protected static final Map<Block, Block> STRIPPABLES = (Map<Block, Block>)new ImmutableMap.Builder()
    .put(Blocks.OAK_WOOD, Blocks.STRIPPED_OAK_WOOD)
    .put(Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG)
    .put(Blocks.DARK_OAK_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD)
    .put(Blocks.DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_LOG)
    .put(Blocks.PALE_OAK_WOOD, Blocks.STRIPPED_PALE_OAK_WOOD)
    .put(Blocks.PALE_OAK_LOG, Blocks.STRIPPED_PALE_OAK_LOG)
    .put(Blocks.ACACIA_WOOD, Blocks.STRIPPED_ACACIA_WOOD)
    .put(Blocks.ACACIA_LOG, Blocks.STRIPPED_ACACIA_LOG)
    .put(Blocks.CHERRY_WOOD, Blocks.STRIPPED_CHERRY_WOOD)
    .put(Blocks.CHERRY_LOG, Blocks.STRIPPED_CHERRY_LOG)
    .put(Blocks.BIRCH_WOOD, Blocks.STRIPPED_BIRCH_WOOD)
    .put(Blocks.BIRCH_LOG, Blocks.STRIPPED_BIRCH_LOG)
    .put(Blocks.JUNGLE_WOOD, Blocks.STRIPPED_JUNGLE_WOOD)
    .put(Blocks.JUNGLE_LOG, Blocks.STRIPPED_JUNGLE_LOG)
    .put(Blocks.SPRUCE_WOOD, Blocks.STRIPPED_SPRUCE_WOOD)
    .put(Blocks.SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_LOG)
    .put(Blocks.WARPED_STEM, Blocks.STRIPPED_WARPED_STEM)
    .put(Blocks.WARPED_HYPHAE, Blocks.STRIPPED_WARPED_HYPHAE)
    .put(Blocks.CRIMSON_STEM, Blocks.STRIPPED_CRIMSON_STEM)
    .put(Blocks.CRIMSON_HYPHAE, Blocks.STRIPPED_CRIMSON_HYPHAE)
    .put(Blocks.MANGROVE_WOOD, Blocks.STRIPPED_MANGROVE_WOOD)
    .put(Blocks.MANGROVE_LOG, Blocks.STRIPPED_MANGROVE_LOG)
    .put(Blocks.BAMBOO_BLOCK, Blocks.STRIPPED_BAMBOO_BLOCK)
    .build();
  
  public AxeItem(ToolMaterial material, float attackDamageBaseline, float attackSpeedBaseline, Item.Properties properties) {
    super(properties.axe(material, attackDamageBaseline, attackSpeedBaseline));
  }
  
  public InteractionResult useOn(UseOnContext context) {
    Level level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    Player player = context.getPlayer();
    if (playerHasBlockingItemUseIntent(context))
      return InteractionResult.PASS; 
    Optional<BlockState> newBlock = evaluateNewBlockState(level, pos, player, level.getBlockState(pos));
    if (newBlock.isEmpty())
      return InteractionResult.PASS; 
    ItemStack itemInHand = context.getItemInHand();
    if (player instanceof ServerPlayer) {
      ServerPlayer serverPlayer = (ServerPlayer)player;
      CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, itemInHand);
    } 
    level.setBlock(pos, newBlock.get(), 11);
    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newBlock.get()));
    if (player != null)
      itemInHand.hurtAndBreak(1, player, context.getHand().asEquipmentSlot()); 
    return InteractionResult.SUCCESS;
  }
  
  private static boolean playerHasBlockingItemUseIntent(UseOnContext context) {
    Player player = context.getPlayer();
    return (context.getHand().equals(InteractionHand.MAIN_HAND) && 
      player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS) && 
      !player.isSecondaryUseActive());
  }
  
  private Optional<BlockState> evaluateNewBlockState(Level level, BlockPos pos, Player player, BlockState oldState) {
    Optional<BlockState> strippedBlock = getStripped(oldState);
    if (strippedBlock.isPresent()) {
      level.playSound(player, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
      return strippedBlock;
    } 
    Optional<BlockState> scrapedBlock = WeatheringCopper.getPrevious(oldState);
    if (scrapedBlock.isPresent()) {
      spawnSoundAndParticle(level, pos, player, oldState, SoundEvents.AXE_SCRAPE, 3005);
      return scrapedBlock;
    } 
    Optional<BlockState> waxoffBlock = Optional.<Block>ofNullable((Block)HoneycombItem.WAX_OFF_BY_BLOCK.get().get(oldState.getBlock())).map(b -> b.withPropertiesOf(oldState));
    if (waxoffBlock.isPresent()) {
      spawnSoundAndParticle(level, pos, player, oldState, SoundEvents.AXE_WAX_OFF, 3004);
      return waxoffBlock;
    } 
    return Optional.empty();
  }
  
  private static void spawnSoundAndParticle(Level level, BlockPos pos, Player player, BlockState oldState, SoundEvent soundEvent, int particle) {
    level.playSound(player, pos, soundEvent, SoundSource.BLOCKS, 1.0F, 1.0F);
    level.levelEvent(player, particle, pos, 0);
    if (oldState.getBlock() instanceof ChestBlock && oldState.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
      BlockPos neighborPos = ChestBlock.getConnectedBlockPos(pos, oldState);
      level.gameEvent(GameEvent.BLOCK_CHANGE, neighborPos, GameEvent.Context.of(player, level.getBlockState(neighborPos)));
      level.levelEvent(player, particle, neighborPos, 0);
    } 
  }
  
  private Optional<BlockState> getStripped(BlockState state) {
    return Optional.<Block>ofNullable(STRIPPABLES.get(state.getBlock())).map(block -> 
        block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)));
  }
}
