package com.mojang.blaze3d.shaders;

import net.minecraft.resources.Identifier;

@FunctionalInterface
public interface ShaderSource {
  String get(Identifier paramIdentifier, ShaderType paramShaderType);
}
