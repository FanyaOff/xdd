package com.mojang.blaze3d.vertex;

import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.PrimitiveTopology;
import java.nio.ByteOrder;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryUtil;

public class BufferBuilder implements VertexConsumer {
  private static final int MAX_VERTEX_COUNT = 16777215;
  
  private static final long NOT_BUILDING = -1L;
  
  private static final long UNKNOWN_ELEMENT = -1L;
  
  private static final boolean IS_LITTLE_ENDIAN = (ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN);
  
  private final ByteBufferBuilder buffer;
  
  private long vertexPointer = -1L;
  
  private int vertices;
  
  private final VertexFormat format;
  
  private final PrimitiveTopology primitiveTopology;
  
  private final boolean blockFormat;
  
  private final boolean entityFormat;
  
  private final int vertexSize;
  
  private final int initialElementsToFill;
  
  private int elementsToFill;
  
  private boolean building = true;
  
  private static final int POSITION_SEMANTIC_ID = 0;
  
  private static final int COLOR_SEMANTIC_ID = 1;
  
  private static final int UV0_SEMANTIC_ID = 2;
  
  private static final int UV1_SEMANTIC_ID = 3;
  
  private static final int UV2_SEMANTIC_ID = 4;
  
  private static final int NORMAL_SEMANTIC_ID = 5;
  
  private static final int LINE_WIDTH_SEMANTIC_ID = 6;
  
  private static final String[] elementNames = new String[] { "Position", "Color", "UV0", "UV1", "UV2", "Normal", "LineWidth" };
  
  private final VertexFormatElement[] elements = new VertexFormatElement[elementNames.length];
  
  public BufferBuilder(ByteBufferBuilder buffer, PrimitiveTopology primitiveTopology, VertexFormat format) {
    if (!format.contains("Position"))
      throw new IllegalArgumentException("Cannot build mesh with no position element"); 
    this.buffer = buffer;
    this.primitiveTopology = primitiveTopology;
    this.format = format;
    this.vertexSize = format.getVertexSize();
    int elementsMask = 0;
    for (int i = 0; i < elementNames.length; i++) {
      String elementName = elementNames[i];
      VertexFormatElement element = format.getElement(elementName);
      if (element != null)
        elementsMask |= 1 << i; 
      this.elements[i] = element;
    } 
    this.initialElementsToFill = elementsMask & 0xFFFFFFFE;
    this.blockFormat = (format == DefaultVertexFormat.BLOCK);
    this.entityFormat = (format == DefaultVertexFormat.ENTITY);
  }
  
  public MeshData build() {
    ensureBuilding();
    endLastVertex();
    MeshData mesh = storeMesh();
    this.building = false;
    this.vertexPointer = -1L;
    return mesh;
  }
  
  public MeshData buildOrThrow() {
    MeshData buffer = build();
    if (buffer == null)
      throw new IllegalStateException("BufferBuilder was empty"); 
    return buffer;
  }
  
  private void ensureBuilding() {
    if (!this.building)
      throw new IllegalStateException("Not building!"); 
  }
  
  private MeshData storeMesh() {
    if (this.vertices == 0)
      return null; 
    ByteBufferBuilder.Result vertexBuffer = this.buffer.build();
    if (vertexBuffer == null)
      return null; 
    int indices = this.primitiveTopology.indexCount(this.vertices);
    IndexType indexType = IndexType.least(this.vertices);
    return new MeshData(vertexBuffer, new MeshData.DrawState(this.format, this.vertices, indices, this.primitiveTopology, indexType));
  }
  
  private long beginVertex() {
    ensureBuilding();
    endLastVertex();
    if (this.vertices >= 16777215)
      throw new IllegalStateException("Trying to write too many vertices (>16777215) into BufferBuilder"); 
    this.vertices++;
    long pointer = this.buffer.reserve(this.vertexSize);
    this.vertexPointer = pointer;
    return pointer;
  }
  
  private long beginElement(int semanticID) {
    int oldElements = this.elementsToFill;
    int newElements = oldElements & (1 << semanticID ^ 0xFFFFFFFF);
    VertexFormatElement element = this.elements[semanticID];
    if (newElements == oldElements || element == null)
      return -1L; 
    this.elementsToFill = newElements;
    long vertexPointer = this.vertexPointer;
    if (vertexPointer == -1L)
      throw new IllegalArgumentException("Not currently building vertex"); 
    return vertexPointer + (long)element.offset();
  }
  
  private void endLastVertex() {
    if (this.vertices == 0)
      return; 
    if (this.elementsToFill != 0) {
      String missingElements = (String)IntStream.range(0, elementNames.length).filter(i -> ((this.elementsToFill & i) != 0))
        .mapToObj(i -> elementNames[i]).collect(Collectors.joining(", "));
      throw new IllegalStateException("Missing elements in vertex: " + missingElements);
    } 
    if (this.primitiveTopology == PrimitiveTopology.LINES) {
      long pointer = this.buffer.reserve(this.vertexSize);
      MemoryUtil.memCopy(pointer - (long)this.vertexSize, pointer, (long)this.vertexSize);
      this.vertices++;
    } 
  }
  
  private static void putRgba(long pointer, int argb) {
    int abgr = ARGB.toABGR(argb);
    MemoryUtil.memPutInt(pointer, IS_LITTLE_ENDIAN ? abgr : Integer.reverseBytes(abgr));
  }
  
  private static void putPackedUv(long pointer, int packedUv) {
    if (IS_LITTLE_ENDIAN) {
      MemoryUtil.memPutInt(pointer, packedUv);
    } else {
      MemoryUtil.memPutShort(pointer, (short)(packedUv & 0xFFFF));
      MemoryUtil.memPutShort(pointer + 2L, (short)(packedUv >> 16 & 0xFFFF));
    } 
  }
  
  public VertexConsumer addVertex(float x, float y, float z) {
    VertexFormatElement positionElement = this.elements[0];
    long pointer = beginVertex() + (long)positionElement.offset();
    this.elementsToFill = this.initialElementsToFill;
    putVec3f(pointer, x, y, z);
    return this;
  }
  
  public VertexConsumer setColor(int r, int g, int b, int a) {
    long pointer = beginElement(1);
    if (pointer != -1L) {
      MemoryUtil.memPutByte(pointer, (byte)r);
      MemoryUtil.memPutByte(pointer + 1L, (byte)g);
      MemoryUtil.memPutByte(pointer + 2L, (byte)b);
      MemoryUtil.memPutByte(pointer + 3L, (byte)a);
    } 
    return this;
  }
  
  public VertexConsumer setColor(int color) {
    long pointer = beginElement(1);
    if (pointer != -1L)
      putRgba(pointer, color); 
    return this;
  }
  
  public VertexConsumer setUv(float u, float v) {
    long pointer = beginElement(2);
    if (pointer != -1L) {
      MemoryUtil.memPutFloat(pointer, u);
      MemoryUtil.memPutFloat(pointer + 4L, v);
    } 
    return this;
  }
  
  public VertexConsumer setUv1(int u, int v) {
    return uvShort((short)u, (short)v, 3);
  }
  
  public VertexConsumer setOverlay(int packedOverlayCoords) {
    long pointer = beginElement(3);
    if (pointer != -1L)
      putPackedUv(pointer, packedOverlayCoords); 
    return this;
  }
  
  public VertexConsumer setUv2(int u, int v) {
    return uvShort((short)u, (short)v, 4);
  }
  
  public VertexConsumer setLight(int packedLightCoords) {
    long pointer = beginElement(4);
    if (pointer != -1L)
      putPackedUv(pointer, packedLightCoords); 
    return this;
  }
  
  private VertexConsumer uvShort(short u, short v, int semanticID) {
    long pointer = beginElement(semanticID);
    if (pointer != -1L) {
      MemoryUtil.memPutShort(pointer, u);
      MemoryUtil.memPutShort(pointer + 2L, v);
    } 
    return this;
  }
  
  public VertexConsumer setNormal(float x, float y, float z) {
    long pointer = beginElement(5);
    if (pointer != -1L)
      putNormals(pointer, x, y, z); 
    return this;
  }
  
  public VertexConsumer setLineWidth(float width) {
    long pointer = beginElement(6);
    if (pointer != -1L)
      MemoryUtil.memPutFloat(pointer, width); 
    return this;
  }
  
  private static byte normalIntValue(float c) {
    return (byte)((int)(Mth.clamp(c, -1.0F, 1.0F) * 127.0F) & 0xFF);
  }
  
  private static void putVec3f(long pointer, float x, float y, float z) {
    MemoryUtil.memPutFloat(pointer, x);
    MemoryUtil.memPutFloat(pointer + 4L, y);
    MemoryUtil.memPutFloat(pointer + 8L, z);
  }
  
  private static void putNormals(long pointer, float nx, float ny, float nz) {
    MemoryUtil.memPutByte(pointer, normalIntValue(nx));
    MemoryUtil.memPutByte(pointer + 1L, normalIntValue(ny));
    MemoryUtil.memPutByte(pointer + 2L, normalIntValue(nz));
  }
  
  public void addVertex(float x, float y, float z, int color, float u, float v, int overlayCoords, int lightCoords, float nx, float ny, float nz) {
    if (this.blockFormat) {
      long pointer = beginVertex();
      putVec3f(pointer, x, y, z);
      putRgba(pointer + 12L, color);
      MemoryUtil.memPutFloat(pointer + 16L, u);
      MemoryUtil.memPutFloat(pointer + 20L, v);
      putPackedUv(pointer + 24L, lightCoords);
    } else if (this.entityFormat) {
      long pointer = beginVertex();
      putVec3f(pointer, x, y, z);
      putRgba(pointer + 12L, color);
      MemoryUtil.memPutFloat(pointer + 16L, u);
      MemoryUtil.memPutFloat(pointer + 20L, v);
      putPackedUv(pointer + 24L, overlayCoords);
      putPackedUv(pointer + 28L, lightCoords);
      putNormals(pointer + 32L, nx, ny, nz);
    } else {
      VertexConsumer.super.addVertex(x, y, z, color, u, v, overlayCoords, lightCoords, nx, ny, nz);
    } 
  }
}
