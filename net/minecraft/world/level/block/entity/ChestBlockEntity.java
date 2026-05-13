package net.minecraft.world.level.block.entity;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class ChestBlockEntity extends RandomizableContainerBlockEntity implements LidBlockEntity {
  private static final int EVENT_SET_OPEN_COUNT = 1;
  
  private static final Component DEFAULT_NAME = Component.translatable("container.chest");
  
  private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
  
  private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
      protected void onOpen(Level level, BlockPos pos, BlockState blockState) {
        Block block = blockState.getBlock();
        if (block instanceof ChestBlock) {
          ChestBlock chestBlock = (ChestBlock)block;
          ChestBlockEntity.playSound(level, pos, blockState, chestBlock.getOpenChestSound());
        } 
      }
      
      protected void onClose(Level level, BlockPos pos, BlockState blockState) {
        Block block = blockState.getBlock();
        if (block instanceof ChestBlock) {
          ChestBlock chestBlock = (ChestBlock)block;
          ChestBlockEntity.playSound(level, pos, blockState, chestBlock.getCloseChestSound());
        } 
      }
      
      protected void openerCountChanged(Level level, BlockPos pos, BlockState blockState, int previous, int current) {
        ChestBlockEntity.this.signalOpenCount(level, pos, blockState, previous, current);
      }
      
      public boolean isOwnContainer(Player player) {
        if (player.containerMenu instanceof ChestMenu) {
          Container container = ((ChestMenu)player.containerMenu).getContainer();
          if (container != ChestBlockEntity.this) {
            if (container instanceof CompoundContainer) {
              CompoundContainer compoundContainer = (CompoundContainer)container;
              if (compoundContainer.contains(ChestBlockEntity.this))
                return true; 
            } 
            return false;
          } 
        } else {
          return false;
        } 
      }
    };
  
  private final ChestLidController chestLidController = new ChestLidController();
  
  protected ChestBlockEntity(BlockEntityType<?> type, BlockPos worldPosition, BlockState blockState) {
    super(type, worldPosition, blockState);
  }
  
  public ChestBlockEntity(BlockPos worldPosition, BlockState blockState) {
    this(BlockEntityTypes.CHEST, worldPosition, blockState);
  }
  
  public int getContainerSize() {
    return 27;
  }
  
  protected Component getDefaultName() {
    return DEFAULT_NAME;
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    if (!tryLoadLootTable(input))
      ContainerHelper.loadAllItems(input, this.items); 
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (!trySaveLootTable(output))
      ContainerHelper.saveAllItems(output, this.items); 
  }
  
  public static void lidAnimateTick(Level level, BlockPos pos, BlockState state, ChestBlockEntity entity) {
    entity.chestLidController.tickLid();
  }
  
  private static void playSound(Level level, BlockPos worldPosition, BlockState blockState, SoundEvent event) {
    ChestType type = (ChestType)blockState.getValue(ChestBlock.TYPE);
    if (type == ChestType.LEFT)
      return; 
    double x = (double)worldPosition.getX() + 0.5D;
    double y = (double)worldPosition.getY() + 0.5D;
    double z = (double)worldPosition.getZ() + 0.5D;
    if (type == ChestType.RIGHT) {
      Direction direction = ChestBlock.getConnectedDirection(blockState);
      x += (double)direction.getStepX() * 0.5D;
      z += (double)direction.getStepZ() * 0.5D;
    } 
    level.playSound(null, x, y, z, event, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
  }
  
  public boolean triggerEvent(int b0, int b1) {
    if (b0 == 1) {
      this.chestLidController.shouldBeOpen((b1 > 0));
      return true;
    } 
    return super.triggerEvent(b0, b1);
  }
  
  public void startOpen(ContainerUser containerUser) {
    if (!this.remove && !containerUser.getLivingEntity().isSpectator())
      this.openersCounter.incrementOpeners(containerUser.getLivingEntity(), getLevel(), getBlockPos(), getBlockState(), containerUser.getContainerInteractionRange()); 
  }
  
  public void stopOpen(ContainerUser containerUser) {
    if (!this.remove && !containerUser.getLivingEntity().isSpectator())
      this.openersCounter.decrementOpeners(containerUser.getLivingEntity(), getLevel(), getBlockPos(), getBlockState()); 
  }
  
  public List<ContainerUser> getEntitiesWithContainerOpen() {
    return this.openersCounter.getEntitiesWithContainerOpen(getLevel(), getBlockPos());
  }
  
  protected NonNullList<ItemStack> getItems() {
    return this.items;
  }
  
  protected void setItems(NonNullList<ItemStack> items) {
    this.items = items;
  }
  
  public float getOpenNess(float a) {
    return this.chestLidController.getOpenness(a);
  }
  
  public static int getOpenCount(BlockGetter level, BlockPos pos) {
    BlockState state = level.getBlockState(pos);
    if (state.hasBlockEntity()) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      if (blockEntity instanceof ChestBlockEntity) {
        ChestBlockEntity chestBlockEntity = (ChestBlockEntity)blockEntity;
        return chestBlockEntity.openersCounter.getOpenerCount();
      } 
    } 
    return 0;
  }
  
  public static void swapContents(ChestBlockEntity one, ChestBlockEntity two) {
    NonNullList<ItemStack> items = one.getItems();
    one.setItems(two.getItems());
    two.setItems(items);
  }
  
  protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
    return ChestMenu.threeRows(containerId, inventory, this);
  }
  
  public void recheckOpen() {
    if (!this.remove)
      this.openersCounter.recheckOpeners(getLevel(), getBlockPos(), getBlockState()); 
  }
  
  protected void signalOpenCount(Level level, BlockPos pos, BlockState blockState, int previous, int current) {
    Block block = blockState.getBlock();
    level.blockEvent(pos, block, 1, current);
  }
}
