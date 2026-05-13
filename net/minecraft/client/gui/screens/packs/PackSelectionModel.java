package net.minecraft.client.gui.screens.packs;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;

public class PackSelectionModel {
  private final PackRepository repository;
  
  private final List<Pack> selected;
  
  private final List<Pack> unselected;
  
  private final Function<Pack, Identifier> iconGetter;
  
  private final Consumer<EntryBase> onListChanged;
  
  private final Consumer<PackRepository> output;
  
  public PackSelectionModel(Consumer<EntryBase> onListChanged, Function<Pack, Identifier> iconGetter, PackRepository repository, Consumer<PackRepository> output) {
    this.onListChanged = onListChanged;
    this.iconGetter = iconGetter;
    this.repository = repository;
    this.selected = Lists.newArrayList(repository.getSelectedPacks());
    Collections.reverse(this.selected);
    this.unselected = Lists.newArrayList(repository.getAvailablePacks());
    this.unselected.removeAll(this.selected);
    this.output = output;
  }
  
  public Stream<Entry> getUnselected() {
    return this.unselected.stream().map(x$0 -> new UnselectedPackEntry(x$0));
  }
  
  public Stream<Entry> getSelected() {
    return this.selected.stream().map(x$0 -> new SelectedPackEntry(x$0));
  }
  
  private void updateRepoSelectedList() {
    this.repository.setSelected((Collection<String>)Lists.reverse(this.selected).stream().map(Pack::getId).collect(ImmutableList.toImmutableList()));
  }
  
  public void commit() {
    updateRepoSelectedList();
    this.output.accept(this.repository);
  }
  
  public void findNewPacks() {
    this.repository.reload();
    this.selected.retainAll(this.repository.getAvailablePacks());
    this.unselected.clear();
    this.unselected.addAll(this.repository.getAvailablePacks());
    this.unselected.removeAll(this.selected);
  }
  
  public static interface Entry {
    Identifier getIconTexture();
    
    PackCompatibility getCompatibility();
    
    String getId();
    
    Component getTitle();
    
    Component getDescription();
    
    PackSource getPackSource();
    
    default Component getExtendedDescription() {
      return getPackSource().decorate(getDescription());
    }
    
    boolean isFixedPosition();
    
    boolean isRequired();
    
    void select();
    
    void unselect();
    
    void moveUp();
    
    void moveDown();
    
    boolean isSelected();
    
    default boolean canSelect() {
      return !isSelected();
    }
    
    default boolean canUnselect() {
      return (isSelected() && !isRequired());
    }
    
    boolean canMoveUp();
    
    boolean canMoveDown();
  }
  
  public abstract class EntryBase implements Entry {
    private final Pack pack;
    
    public EntryBase(Pack pack) {
      this.pack = pack;
    }
    
    protected abstract List<Pack> getSelfList();
    
    protected abstract List<Pack> getOtherList();
    
    public Identifier getIconTexture() {
      return PackSelectionModel.this.iconGetter.apply(this.pack);
    }
    
    public PackCompatibility getCompatibility() {
      return this.pack.getCompatibility();
    }
    
    public String getId() {
      return this.pack.getId();
    }
    
    public Component getTitle() {
      return this.pack.getTitle();
    }
    
    public Component getDescription() {
      return this.pack.getDescription();
    }
    
    public PackSource getPackSource() {
      return this.pack.getPackSource();
    }
    
    public boolean isFixedPosition() {
      return this.pack.isFixedPosition();
    }
    
    public boolean isRequired() {
      return this.pack.isRequired();
    }
    
    protected void toggleSelection() {
      getSelfList().remove(this.pack);
      this.pack.getDefaultPosition().insert(getOtherList(), this.pack, Pack::selectionConfig, true);
      PackSelectionModel.this.onListChanged.accept(this);
      PackSelectionModel.this.updateRepoSelectedList();
      updateHighContrastOptionInstance();
    }
    
    private void updateHighContrastOptionInstance() {
      if (this.pack.getId().equals("high_contrast")) {
        OptionInstance<Boolean> highContrastMode = (Minecraft.getInstance()).options.highContrast();
        highContrastMode.set(Boolean.valueOf(!highContrastMode.get()));
      } 
    }
    
    protected void move(int direction) {
      List<Pack> list = getSelfList();
      int currentPos = list.indexOf(this.pack);
      list.remove(currentPos);
      list.add(currentPos + direction, this.pack);
      PackSelectionModel.this.onListChanged.accept(this);
    }
    
    public boolean canMoveUp() {
      List<Pack> list = getSelfList();
      int index = list.indexOf(this.pack);
      return (index > 0 && !list.get(index - 1).isFixedPosition());
    }
    
    public void moveUp() {
      move(-1);
    }
    
    public boolean canMoveDown() {
      List<Pack> list = getSelfList();
      int index = list.indexOf(this.pack);
      return (index >= 0 && index < list.size() - 1 && !list.get(index + 1).isFixedPosition());
    }
    
    public void moveDown() {
      move(1);
    }
  }
  
  private class SelectedPackEntry extends EntryBase {
    public SelectedPackEntry(Pack pack) {
      super(pack);
    }
    
    protected List<Pack> getSelfList() {
      return PackSelectionModel.this.selected;
    }
    
    protected List<Pack> getOtherList() {
      return PackSelectionModel.this.unselected;
    }
    
    public boolean isSelected() {
      return true;
    }
    
    public void select() {}
    
    public void unselect() {
      toggleSelection();
    }
  }
  
  private class UnselectedPackEntry extends EntryBase {
    public UnselectedPackEntry(Pack pack) {
      super(pack);
    }
    
    protected List<Pack> getSelfList() {
      return PackSelectionModel.this.unselected;
    }
    
    protected List<Pack> getOtherList() {
      return PackSelectionModel.this.selected;
    }
    
    public boolean isSelected() {
      return false;
    }
    
    public void select() {
      toggleSelection();
    }
    
    public void unselect() {}
  }
}
