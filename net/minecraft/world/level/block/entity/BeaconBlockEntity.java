package net.minecraft.world.level.block.entity;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ARGB;
import net.minecraft.world.LockCode;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Nameable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BeaconBlockEntity extends BlockEntity implements MenuProvider, Nameable, BeaconBeamOwner {
  private static final int MAX_LEVELS = 4;
  
  public static final List<List<Holder<MobEffect>>> BEACON_EFFECTS = List.of(
      List.of(MobEffects.SPEED, MobEffects.HASTE), 
      List.of(MobEffects.RESISTANCE, MobEffects.JUMP_BOOST), 
      List.of(MobEffects.STRENGTH), List.of(MobEffects.REGENERATION));
  
  private static final Set<Holder<MobEffect>> VALID_EFFECTS = (Set<Holder<MobEffect>>)BEACON_EFFECTS.stream().flatMap(Collection::stream).collect(Collectors.toSet());
  
  public static final int DATA_LEVELS = 0;
  
  public static final int DATA_PRIMARY = 1;
  
  public static final int DATA_SECONDARY = 2;
  
  public static final int NUM_DATA_VALUES = 3;
  
  private static final int BLOCKS_CHECK_PER_TICK = 10;
  
  private static final Component DEFAULT_NAME = Component.translatable("container.beacon");
  
  private static final String TAG_PRIMARY = "primary_effect";
  
  private static final String TAG_SECONDARY = "secondary_effect";
  
  private List<BeaconBeamOwner.Section> beamSections = new ArrayList<>();
  
  private List<BeaconBeamOwner.Section> checkingBeamSections = new ArrayList<>();
  
  private int levels;
  
  private int lastCheckY;
  
  private Holder<MobEffect> primaryPower;
  
  private Holder<MobEffect> secondaryPower;
  
  private Component name;
  
  private LockCode lockKey = LockCode.NO_LOCK;
  
  private final ContainerData dataAccess = new ContainerData() {
      public int get(int dataId) {
        switch (dataId) {
          case 0:
          
          case 1:
          
          case 2:
          
          default:
            break;
        } 
        return 


          
          0;
      }
      
      public void set(int dataId, int value) {
        switch (dataId) {
          case 0:
            BeaconBlockEntity.this.levels = value;
            break;
          case 1:
            if (!BeaconBlockEntity.this.level.isClientSide() && !BeaconBlockEntity.this.beamSections.isEmpty())
              BeaconBlockEntity.playSound(BeaconBlockEntity.this.level, BeaconBlockEntity.this.worldPosition, SoundEvents.BEACON_POWER_SELECT); 
            BeaconBlockEntity.this.primaryPower = BeaconBlockEntity.filterEffect(BeaconMenu.decodeEffect(value));
            break;
          case 2:
            BeaconBlockEntity.this.secondaryPower = BeaconBlockEntity.filterEffect(BeaconMenu.decodeEffect(value));
            break;
        } 
      }
      
      public int getCount() {
        return 3;
      }
    };
  
  private static Holder<MobEffect> filterEffect(Holder<MobEffect> effect) {
    return VALID_EFFECTS.contains(effect) ? effect : null;
  }
  
  public BeaconBlockEntity(BlockPos worldPosition, BlockState blockState) {
    super(BlockEntityTypes.BEACON, worldPosition, blockState);
  }
  
  public static void tick(Level level, BlockPos pos, BlockState selfState, BeaconBlockEntity entity) {
    BlockPos checkPos;
    int x = pos.getX();
    int y = pos.getY();
    int z = pos.getZ();
    if (entity.lastCheckY < y) {
      checkPos = pos;
      entity.checkingBeamSections = Lists.newArrayList();
      entity.lastCheckY = checkPos.getY() - 1;
    } else {
      checkPos = new BlockPos(x, entity.lastCheckY + 1, z);
    } 
    BeaconBeamOwner.Section lastBeamSection = entity.checkingBeamSections.isEmpty() ? null : entity.checkingBeamSections.get(entity.checkingBeamSections.size() - 1);
    int lastSetBlock = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
    for (int i = 0; i < 10 && 
      checkPos.getY() <= lastSetBlock; i++) {
      BlockState state = level.getBlockState(checkPos);
      Block block = state.getBlock();
      if (block instanceof BeaconBeamBlock) {
        BeaconBeamBlock beaconBeamBlock = (BeaconBeamBlock)block;
        int color = beaconBeamBlock.getColor().getTextureDiffuseColor();
        if (entity.checkingBeamSections.size() <= 1) {
          lastBeamSection = new BeaconBeamOwner.Section(color);
          entity.checkingBeamSections.add(lastBeamSection);
        } else if (lastBeamSection != null) {
          if (color == lastBeamSection.getColor()) {
            lastBeamSection.increaseHeight();
          } else {
            lastBeamSection = new BeaconBeamOwner.Section(ARGB.average(lastBeamSection.getColor(), color));
            entity.checkingBeamSections.add(lastBeamSection);
          } 
        } 
      } else if (lastBeamSection != null && (state.getLightDampening() < 15 || state.is(Blocks.BEDROCK))) {
        lastBeamSection.increaseHeight();
      } else {
        entity.checkingBeamSections.clear();
        entity.lastCheckY = lastSetBlock;
        break;
      } 
      checkPos = checkPos.above();
      entity.lastCheckY++;
    } 
    int previousLevels = entity.levels;
    if (level.getGameTime() % 80L == 0L) {
      if (!entity.beamSections.isEmpty())
        entity.levels = updateBase(level, x, y, z); 
      if (entity.levels > 0 && !entity.beamSections.isEmpty()) {
        applyEffects(level, pos, entity.levels, entity.primaryPower, entity.secondaryPower);
        playSound(level, pos, SoundEvents.BEACON_AMBIENT);
      } 
    } 
    if (entity.lastCheckY >= lastSetBlock) {
      entity.lastCheckY = level.getMinY() - 1;
      boolean wasActive = (previousLevels > 0);
      entity.beamSections = entity.checkingBeamSections;
      if (!level.isClientSide()) {
        boolean isActive = (entity.levels > 0);
        if (!wasActive && isActive) {
          playSound(level, pos, SoundEvents.BEACON_ACTIVATE);
          for (ServerPlayer player : level.<ServerPlayer>getEntitiesOfClass(ServerPlayer.class, new AABB((double)x, (double)y, (double)z, (double)x, (double)(y - 4), (double)z).inflate(10.0D, 5.0D, 10.0D)))
            CriteriaTriggers.CONSTRUCT_BEACON.trigger(player, entity.levels); 
        } else if (wasActive && !isActive) {
          playSound(level, pos, SoundEvents.BEACON_DEACTIVATE);
        } 
      } 
    } 
  }
  
  private static int updateBase(Level level, int x, int y, int z) {
    int levels = 0;
    for (int step = 1; step <= 4; step++) {
      int ly = y - step;
      if (ly < level.getMinY())
        break; 
      boolean isOk = true;
      for (int lx = x - step; lx <= x + step && isOk; lx++) {
        for (int lz = z - step; lz <= z + step; lz++) {
          if (!level.getBlockState(new BlockPos(lx, ly, lz)).is(BlockTags.BEACON_BASE_BLOCKS)) {
            isOk = false;
            break;
          } 
        } 
      } 
      if (isOk) {
        levels = step;
      } else {
        break;
      } 
    } 
    return levels;
  }
  
  public void setRemoved() {
    playSound(this.level, this.worldPosition, SoundEvents.BEACON_DEACTIVATE);
    super.setRemoved();
  }
  
  private static void applyEffects(Level level, BlockPos worldPosition, int levels, Holder<MobEffect> primaryPower, Holder<MobEffect> secondaryPower) {
    if (level.isClientSide() || primaryPower == null)
      return; 
    double range = (double)(levels * 10 + 10);
    int baseAmp = 0;
    if (levels >= 4 && Objects.equals(primaryPower, secondaryPower))
      baseAmp = 1; 
    int durationTicks = (9 + levels * 2) * 20;
    AABB bb = new AABB(worldPosition).inflate(range).expandTowards(0.0D, (double)level.getHeight(), 0.0D);
    List<Player> players = level.getEntitiesOfClass(Player.class, bb);
    for (Player player : players)
      player.addEffect(new MobEffectInstance(primaryPower, durationTicks, baseAmp, true, true)); 
    if (levels >= 4 && !Objects.equals(primaryPower, secondaryPower) && secondaryPower != null)
      for (Player player : players)
        player.addEffect(new MobEffectInstance(secondaryPower, durationTicks, 0, true, true));  
  }
  
  public static void playSound(Level level, BlockPos worldPosition, SoundEvent event) {
    level.playSound(null, worldPosition, event, SoundSource.BLOCKS, 1.0F, 1.0F);
  }
  
  public List<BeaconBeamOwner.Section> getBeamSections() {
    return (this.levels == 0) ? (List<BeaconBeamOwner.Section>)ImmutableList.of() : this.beamSections;
  }
  
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }
  
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return saveCustomOnly(registries);
  }
  
  private static void storeEffect(ValueOutput output, String field, Holder<MobEffect> effect) {
    if (effect != null)
      effect.unwrapKey().ifPresent(key -> output.putString(field, key.identifier().toString())); 
  }
  
  private static Holder<MobEffect> loadEffect(ValueInput input, String field) {
    Objects.requireNonNull(VALID_EFFECTS);
    return input.<Holder<MobEffect>>read(field, BuiltInRegistries.MOB_EFFECT.holderByNameCodec()).filter(VALID_EFFECTS::contains)
      .orElse(null);
  }
  
  protected void loadAdditional(ValueInput input) {
    super.loadAdditional(input);
    this.primaryPower = loadEffect(input, "primary_effect");
    this.secondaryPower = loadEffect(input, "secondary_effect");
    this.name = parseCustomNameSafe(input, "CustomName");
    this.lockKey = LockCode.fromTag(input);
  }
  
  protected void saveAdditional(ValueOutput output) {
    super.saveAdditional(output);
    storeEffect(output, "primary_effect", this.primaryPower);
    storeEffect(output, "secondary_effect", this.secondaryPower);
    output.putInt("Levels", this.levels);
    output.storeNullable("CustomName", ComponentSerialization.CODEC, this.name);
    this.lockKey.addToTag(output);
  }
  
  public void setCustomName(Component name) {
    this.name = name;
  }
  
  public Component getCustomName() {
    return this.name;
  }
  
  public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
    if (this.lockKey.canUnlock(player))
      return new BeaconMenu(containerId, inventory, this.dataAccess, ContainerLevelAccess.create(this.level, getBlockPos())); 
    BaseContainerBlockEntity.sendChestLockedNotifications(Vec3.atCenterOf(getBlockPos()), player, getDisplayName());
    return null;
  }
  
  public Component getDisplayName() {
    return getName();
  }
  
  public Component getName() {
    if (this.name != null)
      return this.name; 
    return DEFAULT_NAME;
  }
  
  protected void applyImplicitComponents(DataComponentGetter components) {
    super.applyImplicitComponents(components);
    this.name = components.<Component>get(DataComponents.CUSTOM_NAME);
    this.lockKey = components.<LockCode>getOrDefault(DataComponents.LOCK, LockCode.NO_LOCK);
  }
  
  protected void collectImplicitComponents(DataComponentMap.Builder components) {
    super.collectImplicitComponents(components);
    components.set(DataComponents.CUSTOM_NAME, this.name);
    if (!this.lockKey.equals(LockCode.NO_LOCK))
      components.set(DataComponents.LOCK, this.lockKey); 
  }
  
  public void removeComponentsFromTag(ValueOutput output) {
    output.discard("CustomName");
    output.discard("lock");
  }
  
  public void setLevel(Level level) {
    super.setLevel(level);
    this.lastCheckY = level.getMinY() - 1;
  }
}
