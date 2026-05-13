package net.minecraft.client.renderer;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Sets;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.resource.RenderTargetDescriptor;
import com.mojang.blaze3d.resource.ResourceHandle;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Vector4fc;

public class PostChain implements AutoCloseable {
  public static final Identifier MAIN_TARGET_ID = Identifier.withDefaultNamespace("main");
  
  private final List<PostPass> passes;
  
  private final Map<Identifier, PostChainConfig.InternalTarget> internalTargets;
  
  private final Set<Identifier> externalTargets;
  
  private final Map<Identifier, RenderTarget> persistentTargets = new HashMap<>();
  
  private final Projection projection;
  
  private final ProjectionMatrixBuffer projectionMatrixBuffer;
  
  private PostChain(List<PostPass> passes, Map<Identifier, PostChainConfig.InternalTarget> internalTargets, Set<Identifier> externalTargets, Projection projection, ProjectionMatrixBuffer projectionMatrixBuffer) {
    this.passes = passes;
    this.internalTargets = internalTargets;
    this.externalTargets = externalTargets;
    this.projection = projection;
    this.projectionMatrixBuffer = projectionMatrixBuffer;
  }
  
  public static PostChain load(PostChainConfig config, TextureManager textureManager, Set<Identifier> allowedExternalTargets, Identifier id, Projection projection, ProjectionMatrixBuffer projectionMatrixBuffer) throws ShaderManager.CompilationException {
    Stream<Identifier> referencedTargets = config.passes().stream().flatMap(PostChainConfig.Pass::referencedTargets);
    Set<Identifier> referencedExternalTargets = (Set<Identifier>)
      referencedTargets.filter(targetId -> !config.internalTargets().containsKey(targetId))
      .collect(Collectors.toSet());
    Sets.SetView setView = Sets.difference(referencedExternalTargets, allowedExternalTargets);
    if (!setView.isEmpty())
      throw new ShaderManager.CompilationException("Referenced external targets are not available in this context: " + String.valueOf(setView)); 
    ImmutableList.Builder<PostPass> passes = ImmutableList.builder();
    for (int i = 0; i < config.passes().size(); i++) {
      PostChainConfig.Pass pass = config.passes().get(i);
      passes.add(createPass(textureManager, pass, id.withSuffix("/" + i)));
    } 
    return new PostChain((List<PostPass>)passes.build(), config.internalTargets(), referencedExternalTargets, projection, projectionMatrixBuffer);
  }
  
  private static PostPass createPass(TextureManager textureManager, PostChainConfig.Pass config, Identifier id) throws ShaderManager.CompilationException {
    assert false : "Decompilation failed at line #69 -> offsets [0]";
    assert false : "Decompilation failed at line #70 -> offsets [14]";
    assert false : "Decompilation failed at line #71 -> offsets [21]";
    assert false : "Decompilation failed at line #72 -> offsets [28]";
    assert false : "Decompilation failed at line #74 -> offsets [32]";
    assert false : "Decompilation failed at line #75 -> offsets [37]";
    assert false : "Decompilation failed at line #76 -> offsets [70]";
    assert false : "Decompilation failed at line #77 -> offsets [88]";
    assert false : "Decompilation failed at line #78 -> offsets [91]";
    assert false : "Decompilation failed at line #80 -> offsets [102]";
    assert false : "Decompilation failed at line #81 -> offsets [140]";
    assert false : "Decompilation failed at line #82 -> offsets [151]";
    assert false : "Decompilation failed at line #84 -> offsets [154]";
    assert false : "Decompilation failed at line #85 -> offsets [164]";
    assert false : "Decompilation failed at line #86 -> offsets [170]";
    assert false : "Decompilation failed at line #88 -> offsets [179]";
    assert false : "Decompilation failed at line #89 -> offsets [212]";
    assert false : "Decompilation failed at line #90 -> offsets [270, 288, 299, 318, 337, 359]";
    assert false : "Decompilation failed at line #91 -> offsets [284, 295, 306, 325, 344]";
    assert false : "Decompilation failed at line #93 -> offsets [365]";
    assert false : "Decompilation failed at line #94 -> offsets [381]";
    assert false : "Decompilation failed at line #95 -> offsets [406]";
    assert false : "Decompilation failed at line #96 -> offsets [409, 427, 438, 457, 479, 534]";
    assert false : "Decompilation failed at line #97 -> offsets [423, 434, 445, 464]";
    assert false : "Decompilation failed at line #98 -> offsets [485]";
    assert false : "Decompilation failed at line #100 -> offsets [511]";
    assert false : "Decompilation failed at line #102 -> offsets [514]";
  }
  
  public void addToFrame(FrameGraphBuilder frame, int screenWidth, int screenHeight, TargetBundle providedTargets) {
    this.projection.setSize((float)screenWidth, (float)screenHeight);
    GpuBufferSlice projectionBuffer = this.projectionMatrixBuffer.getBuffer(this.projection);
    Map<Identifier, ResourceHandle<RenderTarget>> targets = new HashMap<>(this.internalTargets.size() + this.externalTargets.size());
    for (Identifier id : this.externalTargets)
      targets.put(id, providedTargets.getOrThrow(id)); 
    for (Map.Entry<Identifier, PostChainConfig.InternalTarget> entry : this.internalTargets.entrySet()) {
      Identifier id = entry.getKey();
      PostChainConfig.InternalTarget target = entry.getValue();
      RenderTargetDescriptor descriptor = new RenderTargetDescriptor(
          target.width().orElse(Integer.valueOf(screenWidth)), 
          target.height().orElse(Integer.valueOf(screenHeight)), true, 
          
          (Vector4fc)ARGB.vector4fFromARGB32(target.clearColor()), GpuFormat.RGBA8_UNORM);
      if (target.persistent()) {
        RenderTarget persistentTarget = getOrCreatePersistentTarget(id, descriptor);
        targets.put(id, frame.importExternal(id.toString(), persistentTarget));
        continue;
      } 
      targets.put(id, frame.createInternal(id.toString(), descriptor));
    } 
    for (PostPass pass : this.passes)
      pass.addToFrame(frame, targets, projectionBuffer); 
    for (Identifier id : this.externalTargets)
      providedTargets.replace(id, targets.get(id)); 
  }
  
  @Deprecated
  public void process(RenderTarget mainTarget, GraphicsResourceAllocator resourceAllocator) {
    FrameGraphBuilder frame = new FrameGraphBuilder();
    TargetBundle targets = TargetBundle.of(MAIN_TARGET_ID, frame.importExternal("main", mainTarget));
    addToFrame(frame, mainTarget.width, mainTarget.height, targets);
    frame.execute(resourceAllocator);
  }
  
  private RenderTarget getOrCreatePersistentTarget(Identifier id, RenderTargetDescriptor descriptor) {
    RenderTarget target = this.persistentTargets.get(id);
    if (target == null || target.width != descriptor.width() || target.height != descriptor.height()) {
      if (target != null)
        target.destroyBuffers(); 
      target = descriptor.allocate();
      descriptor.prepare(target);
      this.persistentTargets.put(id, target);
    } 
    return target;
  }
  
  public void close() {
    this.persistentTargets.values().forEach(RenderTarget::destroyBuffers);
    this.persistentTargets.clear();
    for (PostPass pass : this.passes)
      pass.close(); 
  }
  
  public static interface TargetBundle {
    static TargetBundle of(final Identifier targetId, final ResourceHandle<RenderTarget> target) {
      return new TargetBundle() {
          private ResourceHandle<RenderTarget> handle = (ResourceHandle)target;
          
          public void replace(Identifier id, ResourceHandle<RenderTarget> handle) {
            if (id.equals(targetId)) {
              this.handle = handle;
            } else {
              throw new IllegalArgumentException("No target with id " + String.valueOf(id));
            } 
          }
          
          public ResourceHandle<RenderTarget> get(Identifier id) {
            return id.equals(targetId) ? this.handle : null;
          }
        };
    }
    
    void replace(Identifier param1Identifier, ResourceHandle<RenderTarget> param1ResourceHandle);
    
    ResourceHandle<RenderTarget> get(Identifier param1Identifier);
    
    default ResourceHandle<RenderTarget> getOrThrow(Identifier id) {
      ResourceHandle<RenderTarget> handle = get(id);
      if (handle == null)
        throw new IllegalArgumentException("Missing target with id " + String.valueOf(id)); 
      return handle;
    }
  }
}
