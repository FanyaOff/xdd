package net.minecraft.world.level.lighting;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LightChunkGetter;

public class SkyLightSectionStorage extends LayerLightSectionStorage<SkyLightSectionStorage.SkyDataLayerStorageMap> {
  protected SkyLightSectionStorage(LightChunkGetter chunkSource) {
    super(LightLayer.SKY, chunkSource, new SkyDataLayerStorageMap(new Long2ObjectOpenHashMap(), new Long2IntOpenHashMap(), Integer.MAX_VALUE));
  }
  
  protected int getLightValue(long blockNode) {
    return getLightValue(blockNode, false);
  }
  
  protected int getLightValue(long blockNode, boolean updating) {
    long sectionNode = SectionPos.blockToSection(blockNode);
    int sectionY = SectionPos.y(sectionNode);
    SkyDataLayerStorageMap sections = updating ? this.updatingSectionData : this.visibleSectionData;
    int topSection = sections.topSections.get(SectionPos.getZeroNode(sectionNode));
    if (topSection == sections.currentLowestY || sectionY >= topSection) {
      if (updating && !lightOnInSection(sectionNode))
        return 0; 
      return 15;
    } 
    DataLayer layer = getDataLayer(sections, sectionNode);
    if (layer == null) {
      blockNode = BlockPos.getFlatIndex(blockNode);
      while (layer == null) {
        sectionY++;
        if (sectionY >= topSection)
          return 15; 
        sectionNode = SectionPos.offset(sectionNode, Direction.UP);
        layer = getDataLayer(sections, sectionNode);
      } 
    } 
    return layer.get(
        SectionPos.sectionRelative(BlockPos.getX(blockNode)), 
        SectionPos.sectionRelative(BlockPos.getY(blockNode)), 
        SectionPos.sectionRelative(BlockPos.getZ(blockNode)));
  }
  
  protected void onNodeAdded(long sectionNode) {
    int y = SectionPos.y(sectionNode);
    if (this.updatingSectionData.currentLowestY > y) {
      this.updatingSectionData.currentLowestY = y;
      this.updatingSectionData.topSections.defaultReturnValue(this.updatingSectionData.currentLowestY);
    } 
    long zeroNode = SectionPos.getZeroNode(sectionNode);
    int oldTop = this.updatingSectionData.topSections.get(zeroNode);
    if (oldTop < y + 1)
      this.updatingSectionData.topSections.put(zeroNode, y + 1); 
  }
  
  protected void onNodeRemoved(long sectionNode) {
    long zeroNode = SectionPos.getZeroNode(sectionNode);
    int y = SectionPos.y(sectionNode);
    if (this.updatingSectionData.topSections.get(zeroNode) == y + 1) {
      long newTopSection = sectionNode;
      while (!storingLightForSection(newTopSection) && hasLightDataAtOrBelow(y)) {
        y--;
        newTopSection = SectionPos.offset(newTopSection, Direction.DOWN);
      } 
      if (storingLightForSection(newTopSection)) {
        this.updatingSectionData.topSections.put(zeroNode, y + 1);
      } else {
        this.updatingSectionData.topSections.remove(zeroNode);
      } 
    } 
  }
  
  protected DataLayer createDataLayer(long sectionNode) {
    DataLayer queuedLayer = (DataLayer)this.queuedSections.get(sectionNode);
    if (queuedLayer != null)
      return queuedLayer; 
    int topSection = this.updatingSectionData.topSections.get(SectionPos.getZeroNode(sectionNode));
    if (topSection == this.updatingSectionData.currentLowestY || SectionPos.y(sectionNode) >= topSection) {
      if (lightOnInSection(sectionNode))
        return new DataLayer(15); 
      return new DataLayer();
    } 
    long aboveSection = SectionPos.offset(sectionNode, Direction.UP);
    DataLayer aboveData;
    while ((aboveData = getDataLayer(aboveSection, true)) == null)
      aboveSection = SectionPos.offset(aboveSection, Direction.UP); 
    return repeatFirstLayer(aboveData);
  }
  
  private static DataLayer repeatFirstLayer(DataLayer data) {
    if (data.isDefinitelyHomogenous())
      return data.copy(); 
    byte[] input = data.getData();
    byte[] output = new byte[2048];
    for (int i = 0; i < 16; i++)
      System.arraycopy(input, 0, output, i * 128, 128); 
    return new DataLayer(output);
  }
  
  protected boolean hasLightDataAtOrBelow(int sectionY) {
    return (sectionY >= this.updatingSectionData.currentLowestY);
  }
  
  protected boolean isAboveData(long sectionNode) {
    long zeroNode = SectionPos.getZeroNode(sectionNode);
    int topSection = this.updatingSectionData.topSections.get(zeroNode);
    return (topSection == this.updatingSectionData.currentLowestY || SectionPos.y(sectionNode) >= topSection);
  }
  
  protected int getTopSectionY(long zeroNode) {
    return this.updatingSectionData.topSections.get(zeroNode);
  }
  
  protected int getBottomSectionY() {
    return this.updatingSectionData.currentLowestY;
  }
  
  protected static final class SkyDataLayerStorageMap extends DataLayerStorageMap<SkyDataLayerStorageMap> {
    private int currentLowestY;
    
    private final Long2IntOpenHashMap topSections;
    
    public SkyDataLayerStorageMap(Long2ObjectOpenHashMap<DataLayer> map, Long2IntOpenHashMap topSections, int currentLowestY) {
      super(map);
      this.topSections = topSections;
      topSections.defaultReturnValue(currentLowestY);
      this.currentLowestY = currentLowestY;
    }
    
    public SkyDataLayerStorageMap copy() {
      return new SkyDataLayerStorageMap(this.map.clone(), this.topSections.clone(), this.currentLowestY);
    }
  }
}
