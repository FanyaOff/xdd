package net.minecraft.world.level.block;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.BlockState;

public interface PlainSignBlock {
  Attachment attachmentPoint(BlockState paramBlockState);
  
  static Attachment getAttachmentPoint(BlockState blockState) {
    Block block = blockState.getBlock();
    PlainSignBlock plainSignBlock = (PlainSignBlock)block;
    return (block instanceof PlainSignBlock) ? plainSignBlock.attachmentPoint(blockState) : Attachment.GROUND;
  }
  
  public enum Attachment implements StringRepresentable {
    WALL("wall"),
    GROUND("ground");
    
    public static final Codec<Attachment> CODEC = StringRepresentable.fromEnum(Attachment::values);
    
    private final String name;
    
    Attachment(String name) {
      this.name = name;
    }
    
    public String getSerializedName() {
      return this.name;
    }
  }
}
