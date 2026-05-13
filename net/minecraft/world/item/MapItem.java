package net.minecraft.world.item;

import com.google.common.collect.Iterables;
import com.google.common.collect.LinkedHashMultiset;
import com.google.common.collect.Multiset;
import com.google.common.collect.Multisets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.MapPostProcessing;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public class MapItem extends Item {
  public static final int IMAGE_WIDTH = 128;
  
  public static final int IMAGE_HEIGHT = 128;
  
  public MapItem(Item.Properties properties) {
    super(properties);
  }
  
  public static ItemStack create(ServerLevel level, int originX, int originZ, byte scale, boolean trackPosition, boolean unlimitedTracking) {
    ItemStack map = new ItemStack(Items.FILLED_MAP);
    MapId newId = createNewSavedData(level, originX, originZ, scale, trackPosition, unlimitedTracking, level.dimension());
    map.set(DataComponents.MAP_ID, newId);
    return map;
  }
  
  public static MapItemSavedData getSavedData(MapId id, Level level) {
    return (id == null) ? null : level.getMapData(id);
  }
  
  public static MapItemSavedData getSavedData(ItemStack itemStack, Level level) {
    MapId id = itemStack.<MapId>get(DataComponents.MAP_ID);
    return getSavedData(id, level);
  }
  
  private static MapId createNewSavedData(ServerLevel level, int xSpawn, int zSpawn, int scale, boolean trackingPosition, boolean unlimitedTracking, ResourceKey<Level> dimension) {
    MapItemSavedData newData = MapItemSavedData.createFresh((double)xSpawn, (double)zSpawn, (byte)scale, trackingPosition, unlimitedTracking, dimension);
    MapId id = level.getFreeMapId();
    level.setMapData(id, newData);
    return id;
  }
  
  public void update(Level level, Entity player, MapItemSavedData data) {
    Player player2;
    if (level.dimension() == data.dimension && player instanceof Player) {
      player2 = (Player)player;
    } else {
      return;
    } 
    int scale = 1 << data.scale;
    int centerX = data.centerX;
    int centerZ = data.centerZ;
    int playerImgX = Mth.floor(player.getX() - (double)centerX) / scale + 64;
    int playerImgY = Mth.floor(player.getZ() - (double)centerZ) / scale + 64;
    int radius = 128 / scale;
    if (level.dimensionType().hasCeiling())
      radius /= 2; 
    MapItemSavedData.HoldingPlayer holdingPlayer = data.getHoldingPlayer(player2);
    holdingPlayer.step++;
    BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    BlockPos.MutableBlockPos belowPos = new BlockPos.MutableBlockPos();
    boolean foundConsecutiveChanges = false;
    for (int imgX = playerImgX - radius + 1; imgX < playerImgX + radius; imgX++) {
      if ((imgX & 0xF) == (holdingPlayer.step & 0xF) || foundConsecutiveChanges) {
        foundConsecutiveChanges = false;
        double previousAverageAreaHeight = 0.0D;
        for (int imgY = playerImgY - radius - 1; imgY < playerImgY + radius; imgY++) {
          if (imgX >= 0 && imgY >= -1 && imgX < 128 && imgY < 128) {
            int distanceToPlayerSqr = Mth.square(imgX - playerImgX) + Mth.square(imgY - playerImgY);
            boolean ditherBlack = (distanceToPlayerSqr > (radius - 2) * (radius - 2));
            int averagingAreaMinX = (centerX / scale + imgX - 64) * scale;
            int averagingAreaMinZ = (centerZ / scale + imgY - 64) * scale;
            LinkedHashMultiset linkedHashMultiset = LinkedHashMultiset.create();
            LevelChunk chunk = level.getChunk(SectionPos.blockToSectionCoord(averagingAreaMinX), SectionPos.blockToSectionCoord(averagingAreaMinZ));
            if (!chunk.isEmpty()) {
              MapColor.Brightness brightness;
              int waterDepth = 0;
              double averageAreaHeight = 0.0D;
              if (level.dimensionType().hasCeiling()) {
                int ceilingNoise = averagingAreaMinX + averagingAreaMinZ * 231871;
                ceilingNoise = ceilingNoise * ceilingNoise * 31287121 + ceilingNoise * 11;
                if ((ceilingNoise >> 20 & 0x1) == 0) {
                  linkedHashMultiset.add(Blocks.DIRT.defaultBlockState().getMapColor(level, BlockPos.ZERO), 10);
                } else {
                  linkedHashMultiset.add(Blocks.STONE.defaultBlockState().getMapColor(level, BlockPos.ZERO), 100);
                } 
                averageAreaHeight = 100.0D;
              } else {
                for (int averagingAreaDeltaX = 0; averagingAreaDeltaX < scale; averagingAreaDeltaX++) {
                  for (int averagingAreaDeltaZ = 0; averagingAreaDeltaZ < scale; averagingAreaDeltaZ++) {
                    BlockState state;
                    blockPos.set(averagingAreaMinX + averagingAreaDeltaX, 0, averagingAreaMinZ + averagingAreaDeltaZ);
                    int columnY = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, blockPos.getX(), blockPos.getZ()) + 1;
                    if (columnY > level.getMinY()) {
                      do {
                        columnY--;
                        blockPos.setY(columnY);
                        state = chunk.getBlockState(blockPos);
                      } while (state.getMapColor(level, blockPos) == MapColor.NONE && columnY > level.getMinY());
                      if (columnY > level.getMinY() && !state.getFluidState().isEmpty()) {
                        BlockState belowBlock;
                        int solidY = columnY - 1;
                        belowPos.set(blockPos);
                        do {
                          belowPos.setY(solidY--);
                          belowBlock = chunk.getBlockState(belowPos);
                          waterDepth++;
                        } while (solidY > level.getMinY() && !belowBlock.getFluidState().isEmpty());
                        state = getCorrectStateForFluidBlock(level, state, blockPos);
                      } 
                    } else {
                      state = Blocks.BEDROCK.defaultBlockState();
                    } 
                    data.checkBanners(level, blockPos.getX(), blockPos.getZ());
                    averageAreaHeight += (double)columnY / (double)(scale * scale);
                    linkedHashMultiset.add(state.getMapColor(level, blockPos));
                  } 
                } 
              } 
              waterDepth /= scale * scale;
              MapColor color = (MapColor)Iterables.getFirst((Iterable)Multisets.copyHighestCountFirst((Multiset)linkedHashMultiset), MapColor.NONE);
              if (color == MapColor.WATER) {
                double diff = (double)waterDepth * 0.1D + (double)(imgX + imgY & 0x1) * 0.2D;
                if (diff < 0.5D) {
                  brightness = MapColor.Brightness.HIGH;
                } else if (diff > 0.9D) {
                  brightness = MapColor.Brightness.LOW;
                } else {
                  brightness = MapColor.Brightness.NORMAL;
                } 
              } else {
                double diff = (averageAreaHeight - previousAverageAreaHeight) * 4.0D / (double)(scale + 4) + ((double)(imgX + imgY & 0x1) - 0.5D) * 0.4D;
                if (diff > 0.6D) {
                  brightness = MapColor.Brightness.HIGH;
                } else if (diff < -0.6D) {
                  brightness = MapColor.Brightness.LOW;
                } else {
                  brightness = MapColor.Brightness.NORMAL;
                } 
              } 
              previousAverageAreaHeight = averageAreaHeight;
              if (imgY >= 0)
                if (distanceToPlayerSqr < radius * radius)
                  if (!ditherBlack || (imgX + imgY & 0x1) != 0)
                    foundConsecutiveChanges |= data.updateColor(imgX, imgY, color.getPackedId(brightness));   
            } 
          } 
        } 
      } 
    } 
  }
  
  private BlockState getCorrectStateForFluidBlock(Level level, BlockState state, BlockPos pos) {
    FluidState fluidState = state.getFluidState();
    if (!fluidState.isEmpty() && !state.isFaceSturdy(level, pos, Direction.UP))
      return fluidState.createLegacyBlock(); 
    return state;
  }
  
  private static boolean isBiomeWatery(boolean[] isBiomeWatery, int x, int z) {
    return isBiomeWatery[z * 128 + x];
  }
  
  public static void renderBiomePreviewMap(ServerLevel level, ItemStack mapItemStack) {
    MapItemSavedData data = getSavedData(mapItemStack, level);
    if (data == null)
      return; 
    if (level.dimension() != data.dimension)
      return; 
    int scale = 1 << data.scale;
    int centerX = data.centerX;
    int centerZ = data.centerZ;
    boolean[] isBiomeWatery = new boolean[16384];
    int unscaledStartX = centerX / scale - 64;
    int unscaledStartZ = centerZ / scale - 64;
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int row = 0; row < 128; row++) {
      for (int column = 0; column < 128; column++) {
        Holder<Biome> biome = level.getBiome(pos.set((unscaledStartX + column) * scale, 0, (unscaledStartZ + row) * scale));
        isBiomeWatery[row * 128 + column] = biome.is(BiomeTags.WATER_ON_MAP_OUTLINES);
      } 
    } 
    for (int mx = 1; mx < 127; mx++) {
      for (int mz = 1; mz < 127; mz++) {
        int waterCount = 0;
        for (int dx = -1; dx < 2; dx++) {
          for (int dz = -1; dz < 2; dz++) {
            if ((dx != 0 || dz != 0) && isBiomeWatery(isBiomeWatery, mx + dx, mz + dz))
              waterCount++; 
          } 
        } 
        MapColor.Brightness brightness = MapColor.Brightness.LOWEST;
        MapColor newColor = MapColor.NONE;
        if (isBiomeWatery(isBiomeWatery, mx, mz)) {
          newColor = MapColor.COLOR_ORANGE;
          if (waterCount > 7 && mz % 2 == 0) {
            switch ((mx + (int)(Mth.sin((double)((float)mz + 0.0F)) * 7.0F)) / 8 % 5) {
              case 0:
              case 4:
                brightness = MapColor.Brightness.LOW;
                break;
              case 1:
              case 3:
                brightness = MapColor.Brightness.NORMAL;
                break;
              case 2:
                brightness = MapColor.Brightness.HIGH;
                break;
            } 
          } else if (waterCount > 7) {
            newColor = MapColor.NONE;
          } else if (waterCount > 5) {
            brightness = MapColor.Brightness.NORMAL;
          } else if (waterCount > 3) {
            brightness = MapColor.Brightness.LOW;
          } else if (waterCount > 1) {
            brightness = MapColor.Brightness.LOW;
          } 
        } else if (waterCount > 0) {
          newColor = MapColor.COLOR_BROWN;
          if (waterCount > 3) {
            brightness = MapColor.Brightness.NORMAL;
          } else {
            brightness = MapColor.Brightness.LOWEST;
          } 
        } 
        if (newColor != MapColor.NONE)
          data.setColor(mx, mz, newColor.getPackedId(brightness)); 
      } 
    } 
  }
  
  public void inventoryTick(ItemStack itemStack, ServerLevel level, Entity owner, EquipmentSlot slot) {
    MapItemSavedData data = getSavedData(itemStack, level);
    if (data == null)
      return; 
    if (owner instanceof Player) {
      Player player = (Player)owner;
      data.tickCarriedBy(player, itemStack, null);
    } 
    if (!data.locked && slot != null && slot.getType() == EquipmentSlot.Type.HAND)
      update(level, owner, data); 
  }
  
  public void onCraftedPostProcess(ItemStack itemStack, Level level) {
    MapPostProcessing postProcessing = itemStack.<MapPostProcessing>remove(DataComponents.MAP_POST_PROCESSING);
    if (postProcessing == null)
      return; 
    if (level instanceof ServerLevel) {
      ServerLevel serverLevel = (ServerLevel)level;
      switch (postProcessing) {
        case LOCK:
          lockMap(itemStack, serverLevel);
          break;
        case SCALE:
          scaleMap(itemStack, serverLevel);
          break;
      } 
    } 
  }
  
  private static void scaleMap(ItemStack itemStack, ServerLevel level) {
    MapItemSavedData original = getSavedData(itemStack, level);
    if (original != null) {
      MapId id = level.getFreeMapId();
      level.setMapData(id, original.scaled());
      itemStack.set(DataComponents.MAP_ID, id);
    } 
  }
  
  private static void lockMap(ItemStack map, ServerLevel level) {
    MapItemSavedData mapData = getSavedData(map, level);
    if (mapData != null) {
      MapId id = level.getFreeMapId();
      MapItemSavedData newData = mapData.locked();
      level.setMapData(id, newData);
      map.set(DataComponents.MAP_ID, id);
    } 
  }
  
  public InteractionResult useOn(UseOnContext context) {
    BlockState clicked = context.getLevel().getBlockState(context.getClickedPos());
    if (clicked.is(BlockTags.BANNERS)) {
      if (!context.getLevel().isClientSide()) {
        MapItemSavedData data = getSavedData(context.getItemInHand(), context.getLevel());
        if (data != null && 
          !data.toggleBanner(context.getLevel(), context.getClickedPos()))
          return InteractionResult.FAIL; 
      } 
      return InteractionResult.SUCCESS;
    } 
    return super.useOn(context);
  }
}
