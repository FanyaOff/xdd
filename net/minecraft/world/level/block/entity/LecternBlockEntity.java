package net.minecraft.world.level.block.entity;

import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ResolutionContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.LecternMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class LecternBlockEntity extends BlockEntity implements Clearable, MenuProvider {
  public static final int DATA_PAGE = 0;
  
  public static final int NUM_DATA = 1;
  
  public static final int SLOT_BOOK = 0;
  
  public static final int NUM_SLOTS = 1;
  
  private final Container bookAccess = new Container() {
      public int getContainerSize() {
        return 1;
      }
      
      public boolean isEmpty() {
        return LecternBlockEntity.this.book.isEmpty();
      }
      
      public ItemStack getItem(int slot) {
        return (slot == 0) ? LecternBlockEntity.this.book : ItemStack.EMPTY;
      }
      
      public ItemStack removeItem(int slot, int count) {
        if (slot == 0) {
          ItemStack result = LecternBlockEntity.this.book.split(count);
          if (LecternBlockEntity.this.book.isEmpty())
            LecternBlockEntity.this.onBookItemRemove(); 
          return result;
        } 
        return ItemStack.EMPTY;
      }
      
      public ItemStack removeItemNoUpdate(int slot) {
        if (slot == 0) {
          ItemStack prev = LecternBlockEntity.this.book;
          LecternBlockEntity.this.book = ItemStack.EMPTY;
          LecternBlockEntity.this.onBookItemRemove();
          return prev;
        } 
        return ItemStack.EMPTY;
      }
      
      public void setItem(int slot, ItemStack itemStack) {}
      
      public int getMaxStackSize() {
        return 1;
      }
      
      public void setChanged() {
        LecternBlockEntity.this.setChanged();
      }
      
      public boolean stillValid(Player player) {
        return (Container.stillValidBlockEntity(LecternBlockEntity.this, player) && LecternBlockEntity.this.hasBook());
      }
      
      public boolean canPlaceItem(int slot, ItemStack itemStack) {
        return false;
      }
      
      public void clearContent() {}
    };
  
  private final ContainerData dataAccess = new ContainerData() {
      public int get(int dataId) {
        return (dataId == 0) ? LecternBlockEntity.this.page : 0;
      }
      
      public void set(int dataId, int value) {
        if (dataId == 0)
          LecternBlockEntity.this.setPage(value); 
      }
      
      public int getCount() {
        return 1;
      }
    };
  
  private ItemStack book = ItemStack.EMPTY;
  
  private int page;
  
  private int pageCount;
  
  public LecternBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.LECTERN, worldPosition, blockState);
  }
  
  public ItemStack getBook() {
    return this.book;
  }
  
  public boolean hasBook() {
    return (this.book.has(DataComponents.WRITABLE_BOOK_CONTENT) || this.book.has(DataComponents.WRITTEN_BOOK_CONTENT));
  }
  
  public void setBook(ItemStack book) {
    setBook(book, null);
  }
  
  private void onBookItemRemove() {
    this.page = 0;
    this.pageCount = 0;
    LecternBlock.resetBookState(null, getLevel(), getBlockPos(), getBlockState(), false);
  }
  
  public void setBook(ItemStack book, Player resolutionContext) {
    this.book = resolveBook(book, resolutionContext);
    this.page = 0;
    this.pageCount = getPageCount(this.book);
    setChanged();
  }
  
  private void setPage(int page) {
    int newPage = Mth.clamp(page, 0, this.pageCount - 1);
    if (newPage != this.page) {
      this.page = newPage;
      setChanged();
      LecternBlock.signalPageChange(getLevel(), getBlockPos(), getBlockState());
    } 
  }
  
  public int getPage() {
    return this.page;
  }
  
  public int getRedstoneSignal() {
    float pageProgress = (this.pageCount > 1) ? ((float)getPage() / ((float)this.pageCount - 1.0F)) : 1.0F;
    return Mth.floor(pageProgress * 14.0F) + (hasBook() ? 1 : 0);
  }
  
  private ItemStack resolveBook(ItemStack book, Player player) {
    Level level = this.level;
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      ResolutionContext context = ResolutionContext.create(createCommandSourceStack(player, serverLevel));
      WrittenBookContent.resolveForItem(book, context, this.level.registryAccess());
    } 
    return book;
  }
  
  private CommandSourceStack createCommandSourceStack(Player player, ServerLevel level) {
    String textName;
    Component displayName;
    if (player == null) {
      textName = "Lectern";
      displayName = Component.literal("Lectern");
    } else {
      textName = player.getPlainTextName();
      displayName = player.getDisplayName();
    } 
    Vec3 pos = Vec3.atCenterOf(this.worldPosition);
    return new CommandSourceStack(CommandSource.NULL, pos, Vec2.ZERO, level, LevelBasedPermissionSet.GAMEMASTER, textName, displayName, level.getServer(), player);
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this
      
      .book = input.<ItemStack>read("Book", ItemStack.CODEC).map(book -> resolveBook(book, null)).orElse(ItemStack.EMPTY);
    this.pageCount = getPageCount(this.book);
    this.page = Mth.clamp(input.getIntOr("Page", 0), 0, this.pageCount - 1);
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    if (!getBook().isEmpty()) {
      output.store("Book", ItemStack.CODEC, getBook());
      output.putInt("Page", this.page);
    } 
  }
  
  public void clearContent() {
    setBook(ItemStack.EMPTY);
  }
  
  public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    if ((Boolean)state.getValue(LecternBlock.HAS_BOOK) && this.level != null) {
      Direction direction = (Direction)state.getValue(LecternBlock.FACING);
      ItemStack book = getBook().copy();
      float xo = 0.25F * (float)direction.getStepX();
      float zo = 0.25F * (float)direction.getStepZ();
      ItemEntity entity = new ItemEntity(this.level, (double)pos.getX() + 0.5D + (double)xo, (double)(pos.getY() + 1), (double)pos.getZ() + 0.5D + (double)zo, book);
      entity.setDefaultPickUpDelay();
      this.level.addFreshEntity(entity);
    } 
  }
  
  public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
    return new LecternMenu(containerId, this.bookAccess, this.dataAccess);
  }
  
  public Component getDisplayName() {
    return Component.translatable("container.lectern");
  }
  
  private static int getPageCount(ItemStack book) {
    WrittenBookContent writtenContent = book.<WrittenBookContent>get(DataComponents.WRITTEN_BOOK_CONTENT);
    if (writtenContent != null)
      return writtenContent.pages().size(); 
    WritableBookContent writableContent = book.<WritableBookContent>get(DataComponents.WRITABLE_BOOK_CONTENT);
    if (writableContent != null)
      return writableContent.pages().size(); 
    return 0;
  }
}
