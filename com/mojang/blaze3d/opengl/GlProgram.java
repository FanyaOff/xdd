package com.mojang.blaze3d.opengl;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Sets;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.ShaderManager;
import org.slf4j.Logger;

public class GlProgram implements AutoCloseable {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public static final Set<String> BUILT_IN_UNIFORMS = Sets.newHashSet(new String[] { "Projection", "Lighting", "Fog", "Globals" });
  
  public static final GlProgram INVALID_PROGRAM = new GlProgram(-1, "invalid");
  
  private final Map<String, Uniform> uniformsByName = new HashMap<>();
  
  private final int programId;
  
  private final String debugLabel;
  
  private GlProgram(int programId, String debugLabel) {
    this.programId = programId;
    this.debugLabel = debugLabel;
  }
  
  public static GlProgram link(GlShaderModule vertexShader, GlShaderModule fragmentShader, VertexFormat[] vertexBindings, String debugLabel) throws ShaderManager.CompilationException {
    int programId = GlStateManager.glCreateProgram();
    if (programId <= 0)
      throw new ShaderManager.CompilationException("Could not create shader program (returned program ID " + programId + ")"); 
    int attributeLocation = 0;
    String previousName = null;
    for (VertexFormat vertexFormat : vertexBindings) {
      if (vertexFormat != null)
        for (VertexFormatElement attribute : vertexFormat.getElements()) {
          String attributeName = attribute.name();
          if (!attributeName.equals(previousName))
            GlStateManager._glBindAttribLocation(programId, attributeLocation, attributeName); 
          previousName = attributeName;
          attributeLocation++;
        }  
    } 
    GlStateManager.glAttachShader(programId, vertexShader.getShaderId());
    GlStateManager.glAttachShader(programId, fragmentShader.getShaderId());
    GlStateManager.glLinkProgram(programId);
    int linkStatus = GlStateManager.glGetProgrami(programId, 35714);
    String linkMessage = GlStateManager.glGetProgramInfoLog(programId, 32768);
    if (linkStatus == 0 || linkMessage.contains("Failed for unknown reason"))
      throw new ShaderManager.CompilationException("Error encountered when linking program containing VS " + String.valueOf(vertexShader.getId()) + " and FS " + String.valueOf(fragmentShader.getId()) + ". Log output: " + linkMessage); 
    if (!linkMessage.isEmpty())
      LOGGER.info("Info log when linking program containing VS {} and FS {}. Log output: {}", vertexShader.getId(), fragmentShader.getId(), linkMessage); 
    return new GlProgram(programId, debugLabel);
  }
  
  public void setupBindGroupLayouts(List<BindGroupLayout> bindGroupLayouts) {
    assert false : "Decompilation failed at line #86 -> offsets [0]";
    assert false : "Decompilation failed at line #87 -> offsets [4]";
    assert false : "Decompilation failed at line #88 -> offsets [9]";
    assert false : "Decompilation failed at line #89 -> offsets [14]";
    assert false : "Decompilation failed at line #90 -> offsets [17]";
    assert false : "Decompilation failed at line #92 -> offsets [20]";
    assert false : "Decompilation failed at line #93 -> offsets [50]";
    assert false : "Decompilation failed at line #94 -> offsets [57, 226]";
    assert false : "Decompilation failed at line #96 -> offsets [106]";
    assert false : "Decompilation failed at line #97 -> offsets [117]";
    assert false : "Decompilation failed at line #98 -> offsets [123]";
    assert false : "Decompilation failed at line #100 -> offsets [127]";
    assert false : "Decompilation failed at line #101 -> offsets [134]";
    assert false : "Decompilation failed at line #102 -> offsets [145]";
    assert false : "Decompilation failed at line #105 -> offsets [157]";
    assert false : "Decompilation failed at line #106 -> offsets [168]";
    assert false : "Decompilation failed at line #107 -> offsets [174]";
    assert false : "Decompilation failed at line #108 -> offsets [190]";
    assert false : "Decompilation failed at line #110 -> offsets [194]";
    assert false : "Decompilation failed at line #111 -> offsets [201]";
    assert false : "Decompilation failed at line #114 -> offsets [228]";
    assert false : "Decompilation failed at line #115 -> offsets [233]";
    assert false : "Decompilation failed at line #117 -> offsets [236]";
    assert false : "Decompilation failed at line #118 -> offsets [250]";
    assert false : "Decompilation failed at line #120 -> offsets [253]";
    assert false : "Decompilation failed at line #121 -> offsets [283]";
    assert false : "Decompilation failed at line #122 -> offsets [294]";
    assert false : "Decompilation failed at line #123 -> offsets [300]";
    assert false : "Decompilation failed at line #124 -> offsets [316]";
    assert false : "Decompilation failed at line #126 -> offsets [319]";
    assert false : "Decompilation failed at line #127 -> offsets [326]";
    assert false : "Decompilation failed at line #128 -> offsets [349]";
    assert false : "Decompilation failed at line #130 -> offsets [352]";
    assert false : "Decompilation failed at line #131 -> offsets [363, 480]";
    assert false : "Decompilation failed at line #132 -> offsets [373]";
    assert false : "Decompilation failed at line #133 -> offsets [384]";
    assert false : "Decompilation failed at line #134 -> offsets [398]";
    assert false : "Decompilation failed at line #135 -> offsets [422]";
    assert false : "Decompilation failed at line #136 -> offsets [429]";
    assert false : "Decompilation failed at line #137 -> offsets [440]";
    assert false : "Decompilation failed at line #138 -> offsets [461]";
    assert false : "Decompilation failed at line #139 -> offsets [464]";
    assert false : "Decompilation failed at line #143 -> offsets [486]";
  }
  
  public void close() {
    this.uniformsByName.values().forEach(Uniform::close);
    GlStateManager.glDeleteProgram(this.programId);
  }
  
  public Uniform getUniform(String name) {
    RenderSystem.assertOnRenderThread();
    return this.uniformsByName.get(name);
  }
  
  @VisibleForTesting
  public int getProgramId() {
    return this.programId;
  }
  
  public String toString() {
    return this.debugLabel;
  }
  
  public String getDebugLabel() {
    return this.debugLabel;
  }
  
  public Map<String, Uniform> getUniforms() {
    return this.uniformsByName;
  }
}
