package com.mojang.blaze3d.vulkan;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.BlendOp;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.PolygonMode;
import com.mojang.blaze3d.systems.GpuSurface;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;

public final class VulkanConst {
  public static int textureUsageToVk(int usage, GpuFormat format) {
    int vkUsage = 0;
    if ((usage & 0x8) != 0) {
      if (format.hasColorAspect())
        vkUsage |= 0x10; 
      if (format.hasDepthAspect())
        vkUsage |= 0x20; 
    } 
    if ((usage & 0x4) != 0)
      vkUsage |= 0x4; 
    if ((usage & 0x1) != 0)
      vkUsage |= 0x2; 
    if ((usage & 0x2) != 0)
      vkUsage |= 0x1; 
    return vkUsage;
  }
  
  public static int bufferUsageToVk(int usage) {
    int result = 0;
    if ((usage & 0x8) != 0)
      result |= 0x2; 
    if ((usage & 0x10) != 0)
      result |= 0x1; 
    if ((usage & 0x20) != 0)
      result |= 0x80; 
    if ((usage & 0x40) != 0)
      result |= 0x40; 
    if ((usage & 0x80) != 0)
      result |= 0x10; 
    if ((usage & 0x100) != 0)
      result |= 0x4; 
    if ((usage & 0x200) != 0)
      result |= 0x100; 
    return result;
  }
  
  public static int formatAspectMask(GpuFormat format) {
    int aspectMask = 0;
    if (format.hasColorAspect())
      aspectMask |= 0x1; 
    if (format.hasDepthAspect())
      aspectMask |= 0x2; 
    if (format.hasStencilAspect())
      aspectMask |= 0x4; 
    return aspectMask;
  }
  
  public static int toVk(AddressMode addressMode) {
    switch (addressMode) {
      default:
        throw new MatchException(null, null);
      case REPEAT:
      
      case CLAMP_TO_EDGE:
        break;
    } 
    return 
      
      2;
  }
  
  public static int toVk(FilterMode filter) {
    switch (filter) {
      default:
        throw new MatchException(null, null);
      case NEAREST:
      
      case LINEAR:
        break;
    } 
    return 
      
      1;
  }
  
  public static int toVk(GpuFormat format) {
    switch (format) {
      default:
        throw new MatchException(null, null);
      case R8_UNORM:
      
      case R8_SNORM:
      
      case RG8_UNORM:
      
      case RG8_SNORM:
      
      case RGB8_UNORM:
      
      case RGB8_SNORM:
      
      case RGBA8_UNORM:
      
      case RGBA8_SNORM:
      
      case R16_UNORM:
      
      case R16_SNORM:
      
      case RG16_UNORM:
      
      case RG16_SNORM:
      
      case RGB16_UNORM:
      
      case RGB16_SNORM:
      
      case RGBA16_UNORM:
      
      case RGBA16_SNORM:
      
      case R8_UINT:
      
      case R8_SINT:
      
      case RG8_UINT:
      
      case RG8_SINT:
      
      case RGB8_UINT:
      
      case RGB8_SINT:
      
      case RGBA8_UINT:
      
      case RGBA8_SINT:
      
      case R16_UINT:
      
      case R16_SINT:
      
      case RG16_UINT:
      
      case RG16_SINT:
      
      case RGB16_UINT:
      
      case RGB16_SINT:
      
      case RGBA16_UINT:
      
      case RGBA16_SINT:
      
      case R32_UINT:
      
      case R32_SINT:
      
      case RG32_UINT:
      
      case RG32_SINT:
      
      case RGB32_UINT:
      
      case RGB32_SINT:
      
      case RGBA32_UINT:
      
      case RGBA32_SINT:
      
      case R16_FLOAT:
      
      case RG16_FLOAT:
      
      case RGB16_FLOAT:
      
      case RGBA16_FLOAT:
      
      case R32_FLOAT:
      
      case RG32_FLOAT:
      
      case RGB32_FLOAT:
      
      case RGBA32_FLOAT:
      
      case RGB10A2_UNORM:
      
      case RGB10A2_UINT:
      
      case RG11B10_FLOAT:
      
      case D32_FLOAT:
      
      case D32_FLOAT_S8_UINT:
      
      case D24_UNORM_S8_UINT:
      
      case D16_UNORM:
      
      case S8_UINT:
        break;
    } 
    return 






















































      
      127;
  }
  
  public static int toVk(BlendFactor factor) {
    switch (factor) {
      default:
        throw new MatchException(null, null);
      case CONSTANT_ALPHA:
      
      case CONSTANT_COLOR:
      
      case ONE_MINUS_CONSTANT_ALPHA:
      
      case ONE_MINUS_CONSTANT_COLOR:
      
      case DST_ALPHA:
      
      case DST_COLOR:
      
      case ONE:
      
      case ONE_MINUS_DST_ALPHA:
      
      case ONE_MINUS_DST_COLOR:
      
      case ONE_MINUS_SRC_ALPHA:
      
      case ONE_MINUS_SRC_COLOR:
      
      case SRC_ALPHA:
      
      case SRC_ALPHA_SATURATE:
      
      case SRC_COLOR:
      
      case ZERO:
        break;
    } 
    return 













      
      0;
  }
  
  public static int toVk(BlendOp blendOp) {
    switch (blendOp) {
      default:
        throw new MatchException(null, null);
      case ADD:
      
      case SUBTRACT:
      
      case REVERSE_SUBTRACT:
      
      case MIN:
      
      case MAX:
        break;
    } 
    return 



      
      4;
  }
  
  public static int toVk(CompareOp op) {
    switch (op) {
      default:
        throw new MatchException(null, null);
      case ALWAYS_PASS:
      
      case LESS_THAN:
      
      case LESS_THAN_OR_EQUAL:
      
      case EQUAL:
      
      case NOT_EQUAL:
      
      case GREATER_THAN_OR_EQUAL:
      
      case GREATER_THAN:
      
      case NEVER_PASS:
        break;
    } 
    return 






      
      0;
  }
  
  public static int toVk(PolygonMode polygonMode) {
    switch (polygonMode) {
      default:
        throw new MatchException(null, null);
      case FILL:
      
      case WIREFRAME:
        break;
    } 
    return 
      
      1;
  }
  
  public static int toVk(PrimitiveTopology primitiveTopology) {
    switch (primitiveTopology) {
      default:
        throw new MatchException(null, null);
      case LINES:
      
      case DEBUG_LINES:
      
      case DEBUG_LINE_STRIP:
      
      case POINTS:
      
      case TRIANGLES:
      
      case TRIANGLE_STRIP:
      
      case TRIANGLE_FAN:
      
      case QUADS:
        break;
    } 
    return 






      
      3;
  }
  
  public static int toVk(ColorTargetState colorTargetState) {
    int result = 0;
    if (colorTargetState.writeAlpha())
      result |= 0x8; 
    if (colorTargetState.writeRed())
      result |= 0x1; 
    if (colorTargetState.writeGreen())
      result |= 0x2; 
    if (colorTargetState.writeBlue())
      result |= 0x4; 
    return result;
  }
  
  public static int toVk(GpuSurface.PresentMode mode) {
    switch (mode) {
      default:
        throw new MatchException(null, null);
      case IMMEDIATE:
      
      case MAILBOX:
      
      case FIFO:
      
      case FIFO_RELAXED:
        break;
    } 
    return 


      
      3;
  }
}
