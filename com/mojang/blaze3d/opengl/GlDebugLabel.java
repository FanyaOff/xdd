package com.mojang.blaze3d.opengl;

import com.mojang.logging.LogUtils;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.util.StringUtil;
import org.lwjgl.opengl.EXTDebugLabel;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.opengl.KHRDebug;
import org.slf4j.Logger;

public abstract class GlDebugLabel {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  public void applyLabel(GlBuffer buffer) {}
  
  public void applyLabel(GlTexture texture) {}
  
  public void applyLabel(GlShaderModule shaderModule) {}
  
  public void applyLabel(GlProgram program) {}
  
  public void applyLabel(VertexArrayCache.VertexArray vertexArray) {}
  
  public void pushDebugGroup(Supplier<String> label) {}
  
  public void popDebugGroup() {}
  
  public static GlDebugLabel create(GLCapabilities caps, boolean wantsLabels, Set<String> enabledExtensions) {
    if (wantsLabels) {
      if (caps.GL_KHR_debug && GlDevice.USE_GL_KHR_debug) {
        enabledExtensions.add("GL_KHR_debug");
        return new Core();
      } 
      if (caps.GL_EXT_debug_label && GlDevice.USE_GL_EXT_debug_label) {
        enabledExtensions.add("GL_EXT_debug_label");
        return new Ext();
      } 
      LOGGER.warn("Debug labels unavailable: neither KHR_debug nor EXT_debug_label are supported");
    } 
    return new Empty();
  }
  
  public boolean exists() {
    return false;
  }
  
  private static class Empty extends GlDebugLabel {}
  
  private static class Core extends GlDebugLabel {
    private final int maxLabelLength = GL33C.glGetInteger(33512);
    
    public void applyLabel(GlBuffer buffer) {
      Supplier<String> label = buffer.label;
      if (label != null)
        KHRDebug.glObjectLabel(33504, buffer.handle, StringUtil.truncateStringIfNecessary(label.get(), this.maxLabelLength, true)); 
    }
    
    public void applyLabel(GlTexture texture) {
      KHRDebug.glObjectLabel(5890, texture.id, StringUtil.truncateStringIfNecessary(texture.getLabel(), this.maxLabelLength, true));
    }
    
    public void applyLabel(GlShaderModule shaderModule) {
      KHRDebug.glObjectLabel(33505, shaderModule.getShaderId(), StringUtil.truncateStringIfNecessary(shaderModule.getDebugLabel(), this.maxLabelLength, true));
    }
    
    public void applyLabel(GlProgram program) {
      KHRDebug.glObjectLabel(33506, program.getProgramId(), StringUtil.truncateStringIfNecessary(program.getDebugLabel(), this.maxLabelLength, true));
    }
    
    public void applyLabel(VertexArrayCache.VertexArray vertexArray) {
      KHRDebug.glObjectLabel(32884, vertexArray.id, StringUtil.truncateStringIfNecessary(vertexArray.formatName, this.maxLabelLength, true));
    }
    
    public void pushDebugGroup(Supplier<String> label) {
      KHRDebug.glPushDebugGroup(33354, 0, label.get());
    }
    
    public void popDebugGroup() {
      KHRDebug.glPopDebugGroup();
    }
    
    public boolean exists() {
      return true;
    }
  }
  
  private static class Ext extends GlDebugLabel {
    public void applyLabel(GlBuffer buffer) {
      Supplier<String> label = buffer.label;
      if (label != null)
        EXTDebugLabel.glLabelObjectEXT(37201, buffer.handle, StringUtil.truncateStringIfNecessary(label.get(), 256, true)); 
    }
    
    public void applyLabel(GlTexture texture) {
      EXTDebugLabel.glLabelObjectEXT(5890, texture.id, StringUtil.truncateStringIfNecessary(texture.getLabel(), 256, true));
    }
    
    public void applyLabel(GlShaderModule shaderModule) {
      EXTDebugLabel.glLabelObjectEXT(35656, shaderModule.getShaderId(), StringUtil.truncateStringIfNecessary(shaderModule.getDebugLabel(), 256, true));
    }
    
    public void applyLabel(GlProgram program) {
      EXTDebugLabel.glLabelObjectEXT(35648, program.getProgramId(), StringUtil.truncateStringIfNecessary(program.getDebugLabel(), 256, true));
    }
    
    public void applyLabel(VertexArrayCache.VertexArray vertexArray) {
      EXTDebugLabel.glLabelObjectEXT(32884, vertexArray.id, StringUtil.truncateStringIfNecessary(vertexArray.formatName, 256, true));
    }
    
    public boolean exists() {
      return true;
    }
  }
}
