package net.minecraft.gametest.framework;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class GameTestAssertPosException extends GameTestAssertException {
  private final BlockPos absolutePos;
  
  private final BlockPos relativePos;
  
  public GameTestAssertPosException(Component baseMessage, BlockPos absolutePos, BlockPos relativePos, int tick) {
    super(baseMessage, tick);
    this.absolutePos = absolutePos;
    this.relativePos = relativePos;
  }
  
  public Component getDescription() {
    return Component.translatable("test.error.position", new Object[] { this.message, this.absolutePos.getX(), this.absolutePos.getY(), this.absolutePos.getZ(), this.relativePos.getX(), this.relativePos.getY(), this.relativePos.getZ(), this.tick });
  }
  
  public Component getMessageToShowAtBlock() {
    return this.message;
  }
  
  public BlockPos getRelativePos() {
    return this.relativePos;
  }
  
  public BlockPos getAbsolutePos() {
    return this.absolutePos;
  }
}
