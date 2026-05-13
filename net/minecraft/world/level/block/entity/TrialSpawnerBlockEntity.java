package net.minecraft.world.level.block.entity;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Spawner;
import net.minecraft.world.level.block.TrialSpawnerBlock;
import net.minecraft.world.level.block.entity.trialspawner.PlayerDetector;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class TrialSpawnerBlockEntity extends BlockEntity implements TrialSpawner.StateAccessor, Spawner {
  private final TrialSpawner trialSpawner = createDefaultSpawner();
  
  public TrialSpawnerBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.TRIAL_SPAWNER, worldPosition, blockState);
  }
  
  private TrialSpawner createDefaultSpawner() {
    PlayerDetector playerDetector = SharedConstants.DEBUG_TRIAL_SPAWNER_DETECTS_SHEEP_AS_PLAYERS ? PlayerDetector.SHEEP : PlayerDetector.NO_CREATIVE_PLAYERS;
    PlayerDetector.EntitySelector entitySelector = PlayerDetector.EntitySelector.SELECT_FROM_LEVEL;
    return new TrialSpawner(TrialSpawner.FullConfig.DEFAULT, this, playerDetector, entitySelector);
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.trialSpawner.load(input);
    if (this.level != null)
      markUpdated(); 
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    this.trialSpawner.store(output);
  }
  
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
  
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return this.trialSpawner.getStateData().getUpdateTag((TrialSpawnerState)getBlockState().getValue(TrialSpawnerBlock.STATE));
  }
  
  public void setEntityId(EntityType<?> type, RandomSource random) {
    if (this.level == null) {
      Util.logAndPauseIfInIde("Expected non-null level");
      return;
    } 
    this.trialSpawner.overrideEntityToSpawn(type, this.level);
    setChanged();
  }
  
  public TrialSpawner getTrialSpawner() {
    return this.trialSpawner;
  }
  
  public TrialSpawnerState getState() {
    if (!getBlockState().hasProperty(BlockStateProperties.TRIAL_SPAWNER_STATE))
      return TrialSpawnerState.INACTIVE; 
    return (TrialSpawnerState)getBlockState().getValue(BlockStateProperties.TRIAL_SPAWNER_STATE);
  }
  
  public void setState(Level level, TrialSpawnerState state) {
    setChanged();
    level.setBlockAndUpdate(this.worldPosition, getBlockState().setValue(BlockStateProperties.TRIAL_SPAWNER_STATE, state));
  }
  
  public void markUpdated() {
    setChanged();
    if (this.level != null)
      this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3); 
  }
}
