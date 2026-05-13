package net.minecraft.world.level.block;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.BlockState;

public interface HangingSignBlock {
  Attachment attachmentPoint(BlockState paramBlockState);
  
  static Attachment getAttachmentPoint(BlockState blockState) {
    Block block = blockState.getBlock();
    HangingSignBlock hangingSignBlock = (HangingSignBlock)block;
    return (block instanceof HangingSignBlock) ? hangingSignBlock.attachmentPoint(blockState) : Attachment.CEILING;
  }
  
  public enum Attachment implements StringRepresentable {
    WALL("wall"),
    CEILING("ceiling"),
    CEILING_MIDDLE("ceiling_middle");
    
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
