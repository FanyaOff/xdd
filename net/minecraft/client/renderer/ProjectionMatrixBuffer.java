package net.minecraft.client.renderer;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryStack;

public class ProjectionMatrixBuffer implements AutoCloseable {
  private final GpuBuffer buffer;
  
  private final GpuBufferSlice bufferSlice;
  
  private Projection lastUploadedProjection;
  
  private long projectionMatrixVersion;
  
  private final Matrix4f tempMatrix = new Matrix4f();
  
  public ProjectionMatrixBuffer(String name) {
    this.lastUploadedProjection = null;
    this.projectionMatrixVersion = -1L;
    GpuDevice device = RenderSystem.getDevice();
    this.buffer = device.createBuffer(() -> "Camera projection matrix UBO " + name, 136, (long)RenderSystem.PROJECTION_MATRIX_UBO_SIZE);
    this.bufferSlice = this.buffer.slice(0L, (long)RenderSystem.PROJECTION_MATRIX_UBO_SIZE);
  }
  
  public GpuBufferSlice getBuffer(Projection projection) {
    assert projection.getMatrixVersion() != -1L;
    if (this.lastUploadedProjection != projection || projection.getMatrixVersion() != this.projectionMatrixVersion) {
      this.lastUploadedProjection = projection;
      this.projectionMatrixVersion = projection.getMatrixVersion();
      return writeBuffer(projection.getMatrix(this.tempMatrix));
    } 
    return this.bufferSlice;
  }
  
  public GpuBufferSlice getBuffer(Matrix4f projectionMatrix) {
    this.lastUploadedProjection = null;
    this.projectionMatrixVersion = -1L;
    return writeBuffer(projectionMatrix);
  }
  
  private GpuBufferSlice writeBuffer(Matrix4f projectionMatrix) {
    try (MemoryStack stack = MemoryStack.stackPush()) {
      ByteBuffer byteBuffer = Std140Builder.onStack(stack, RenderSystem.PROJECTION_MATRIX_UBO_SIZE).putMat4f((Matrix4fc)projectionMatrix).get();
      RenderSystem.getDevice().createCommandEncoder().writeToBuffer(this.buffer.slice(), byteBuffer);
    } 
    return this.bufferSlice;
  }
  
  public void close() {
    this.buffer.close();
  }
}
