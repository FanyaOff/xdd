package net.minecraft.client.gui.components.debug;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.TypedInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public abstract class DebugEntryLookingAt implements DebugScreenEntry {
  private static final int RANGE = 20;
  
  private static final Identifier BLOCK_GROUP = Identifier.withDefaultNamespace("looking_at_block");
  
  private static final Identifier FLUID_GROUP = Identifier.withDefaultNamespace("looking_at_fluid");
  
  public void display(DebugScreenDisplayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk) {
    Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
    Level clientOrServerLevel = SharedConstants.DEBUG_SHOW_SERVER_DEBUG_VALUES ? serverOrClientLevel : (Minecraft.getInstance()).level;
    if (cameraEntity == null || clientOrServerLevel == null)
      return; 
    HitResult block = getHitResult(cameraEntity);
    List<String> result = new ArrayList<>();
    if (block.getType() == HitResult.Type.BLOCK) {
      BlockPos pos = ((BlockHitResult)block).getBlockPos();
      extractInfo(result, clientOrServerLevel, pos);
    } 
    displayer.addToGroup(group(), result);
  }
  
  public abstract HitResult getHitResult(Entity paramEntity);
  
  public abstract void extractInfo(List<String> paramList, Level paramLevel, BlockPos paramBlockPos);
  
  public abstract Identifier group();
  
  public static abstract class DebugEntryLookingAtState<OwnerType, StateType extends StateHolder<OwnerType, StateType> & TypedInstance<OwnerType>> extends DebugEntryLookingAt {
    private final String prefix;
    
    protected DebugEntryLookingAtState(String prefix) {
      this.prefix = prefix;
    }
    
    public void extractInfo(List<String> result, Level level, BlockPos pos) {
      StateType stateInstance = getInstance(level, pos);
      result.add(String.valueOf(ChatFormatting.UNDERLINE) + String.valueOf(ChatFormatting.UNDERLINE) + ": " + this.prefix + ", " + pos.getX() + ", " + pos.getY());
      result.add(((TypedInstance)stateInstance).typeHolder().getRegisteredName());
      addStateProperties(result, (StateHolder<?, ?>)stateInstance);
    }
    
    private static void addStateProperties(List<String> result, StateHolder<?, ?> stateHolder) {
      stateHolder.getValues().forEach(entry -> result.add(getPropertyValueString(entry)));
    }
    
    private static String getPropertyValueString(Property.Value<?> entry) {
      String valueString = entry.valueName();
      if (Boolean.TRUE.equals(entry.value())) {
        valueString = String.valueOf(ChatFormatting.GREEN) + String.valueOf(ChatFormatting.GREEN);
      } else if (Boolean.FALSE.equals(entry.value())) {
        valueString = String.valueOf(ChatFormatting.RED) + String.valueOf(ChatFormatting.RED);
      } 
      return entry.property().getName() + ": " + entry.property().getName();
    }
    
    protected abstract StateType getInstance(Level param1Level, BlockPos param1BlockPos);
  }
  
  public static abstract class DebugEntryLookingAtTags<T extends TypedInstance<?>> extends DebugEntryLookingAt {
    protected abstract T getInstance(Level param1Level, BlockPos param1BlockPos);
    
    public void extractInfo(List<String> result, Level level, BlockPos pos) {
      T instance = getInstance(level, pos);
      addTagEntries(result, instance);
    }
  }
  
  public static class BlockStateInfo extends DebugEntryLookingAtState<Block, BlockState> {
    protected BlockStateInfo() {
      super("Targeted Block");
    }
    
    public HitResult getHitResult(Entity cameraEntity) {
      return cameraEntity.pick(20.0D, 0.0F, false);
    }
    
    public BlockState getInstance(Level level, BlockPos pos) {
      return level.getBlockState(pos);
    }
    
    public Identifier group() {
      return DebugEntryLookingAt.BLOCK_GROUP;
    }
  }
  
  public static class BlockTagInfo extends DebugEntryLookingAtTags<BlockState> {
    public HitResult getHitResult(Entity cameraEntity) {
      return cameraEntity.pick(20.0D, 0.0F, false);
    }
    
    public BlockState getInstance(Level level, BlockPos pos) {
      return level.getBlockState(pos);
    }
    
    public Identifier group() {
      return DebugEntryLookingAt.BLOCK_GROUP;
    }
  }
  
  public static class FluidStateInfo extends DebugEntryLookingAtState<Fluid, FluidState> {
    protected FluidStateInfo() {
      super("Targeted Fluid");
    }
    
    public HitResult getHitResult(Entity cameraEntity) {
      return cameraEntity.pick(20.0D, 0.0F, true);
    }
    
    public FluidState getInstance(Level level, BlockPos pos) {
      return level.getFluidState(pos);
    }
    
    public Identifier group() {
      return DebugEntryLookingAt.FLUID_GROUP;
    }
  }
  
  public static class FluidTagInfo extends DebugEntryLookingAtTags<FluidState> {
    public HitResult getHitResult(Entity cameraEntity) {
      return cameraEntity.pick(20.0D, 0.0F, true);
    }
    
    public FluidState getInstance(Level level, BlockPos pos) {
      return level.getFluidState(pos);
    }
    
    public Identifier group() {
      return DebugEntryLookingAt.FLUID_GROUP;
    }
  }
  
  public static void addTagEntries(List<String> result, TypedInstance<?> instance) {
    Objects.requireNonNull(result);
    instance.tags().map(e -> "#" + String.valueOf(e.location())).forEach(result::add);
  }
}
