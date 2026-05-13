package net.minecraft.client.resources.model.geometry;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Multimap;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.Direction;

public class QuadCollection {
  public static final QuadCollection EMPTY = new QuadCollection(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
  
  private static final int FLAGS_NOT_COMPUTED = -1;
  
  private final List<BakedQuad> all;
  
  private final List<BakedQuad> unculled;
  
  private final List<BakedQuad> north;
  
  private final List<BakedQuad> south;
  
  private final List<BakedQuad> east;
  
  private final List<BakedQuad> west;
  
  private final List<BakedQuad> up;
  
  private final List<BakedQuad> down;
  
  private int materialFlags = -1;
  
  private QuadCollection(List<BakedQuad> all, List<BakedQuad> unculled, List<BakedQuad> north, List<BakedQuad> south, List<BakedQuad> east, List<BakedQuad> west, List<BakedQuad> up, List<BakedQuad> down) {
    this.all = all;
    this.unculled = unculled;
    this.north = north;
    this.south = south;
    this.east = east;
    this.west = west;
    this.up = up;
    this.down = down;
  }
  
  private static int computeMaterialFlags(List<BakedQuad> quads) {
    int flags = 0;
    for (BakedQuad quad : quads)
      flags |= quad.materialInfo().flags(); 
    return flags;
  }
  
  public List<BakedQuad> getQuads(Direction direction) {
    assert false : "Decompilation failed at line #47 -> offsets [0, 108]";
    assert false : "Decompilation failed at line #48 -> offsets [62]";
    assert false : "Decompilation failed at line #49 -> offsets [69]";
    assert false : "Decompilation failed at line #50 -> offsets [76]";
    assert false : "Decompilation failed at line #51 -> offsets [83]";
    assert false : "Decompilation failed at line #52 -> offsets [90]";
    assert false : "Decompilation failed at line #53 -> offsets [97]";
    assert false : "Decompilation failed at line #54 -> offsets [104]";
  }
  
  public List<BakedQuad> getAll() {
    return this.all;
  }
  
  public int materialFlags() {
    if (this.materialFlags == -1)
      this.materialFlags = computeMaterialFlags(this.all); 
    return this.materialFlags;
  }
  
  public boolean hasMaterialFlag(int flag) {
    return ((materialFlags() & flag) != 0);
  }
  
  public static class Builder {
    private final ImmutableList.Builder<BakedQuad> unculledFaces = ImmutableList.builder();
    
    private final Multimap<Direction, BakedQuad> culledFaces = (Multimap<Direction, BakedQuad>)ArrayListMultimap.create();
    
    public Builder addCulledFace(Direction direction, BakedQuad quad) {
      this.culledFaces.put(direction, quad);
      return this;
    }
    
    public Builder addUnculledFace(BakedQuad quad) {
      this.unculledFaces.add(quad);
      return this;
    }
    
    public Builder addAll(QuadCollection quadCollection) {
      this.culledFaces.putAll(Direction.UP, quadCollection.up);
      this.culledFaces.putAll(Direction.DOWN, quadCollection.down);
      this.culledFaces.putAll(Direction.NORTH, quadCollection.north);
      this.culledFaces.putAll(Direction.SOUTH, quadCollection.south);
      this.culledFaces.putAll(Direction.EAST, quadCollection.east);
      this.culledFaces.putAll(Direction.WEST, quadCollection.west);
      this.unculledFaces.addAll(quadCollection.unculled);
      return this;
    }
    
    private static QuadCollection createFromSublists(List<BakedQuad> all, int unculledCount, int northCount, int southCount, int eastCount, int westCount, int upCount, int downCount) {
      int index = 0;
      List<BakedQuad> unculled = all.subList(index, index += unculledCount);
      List<BakedQuad> north = all.subList(index, index += northCount);
      List<BakedQuad> south = all.subList(index, index += southCount);
      List<BakedQuad> east = all.subList(index, index += eastCount);
      List<BakedQuad> west = all.subList(index, index += westCount);
      List<BakedQuad> up = all.subList(index, index += upCount);
      List<BakedQuad> down = all.subList(index, index + downCount);
      return new QuadCollection(all, unculled, north, south, east, west, up, down);
    }
    
    public QuadCollection build() {
      ImmutableList<BakedQuad> unculledFaces = this.unculledFaces.build();
      if (this.culledFaces.isEmpty()) {
        if (unculledFaces.isEmpty())
          return QuadCollection.EMPTY; 
        return new QuadCollection((List<BakedQuad>)unculledFaces, (List<BakedQuad>)unculledFaces, List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
      } 
      ImmutableList.Builder<BakedQuad> quads = ImmutableList.builder();
      quads.addAll((Iterable)unculledFaces);
      Collection<BakedQuad> north = this.culledFaces.get(Direction.NORTH);
      quads.addAll(north);
      Collection<BakedQuad> south = this.culledFaces.get(Direction.SOUTH);
      quads.addAll(south);
      Collection<BakedQuad> east = this.culledFaces.get(Direction.EAST);
      quads.addAll(east);
      Collection<BakedQuad> west = this.culledFaces.get(Direction.WEST);
      quads.addAll(west);
      Collection<BakedQuad> up = this.culledFaces.get(Direction.UP);
      quads.addAll(up);
      Collection<BakedQuad> down = this.culledFaces.get(Direction.DOWN);
      quads.addAll(down);
      return createFromSublists((List<BakedQuad>)
          quads.build(), 
          unculledFaces.size(), 
          north.size(), 
          south.size(), 
          east.size(), 
          west.size(), 
          up.size(), 
          down.size());
    }
  }
}
