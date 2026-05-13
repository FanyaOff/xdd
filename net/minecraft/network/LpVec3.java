package net.minecraft.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class LpVec3 {
  private static final int DATA_BITS = 15;
  
  private static final int DATA_BITS_MASK = 32767;
  
  private static final double MAX_QUANTIZED_VALUE = 32766.0D;
  
  private static final int SCALE_BITS = 2;
  
  private static final int SCALE_BITS_MASK = 3;
  
  private static final int CONTINUATION_FLAG = 4;
  
  private static final int X_OFFSET = 3;
  
  private static final int Y_OFFSET = 18;
  
  private static final int Z_OFFSET = 33;
  
  public static final double ABS_MAX_VALUE = 1.7179869183E10D;
  
  public static final double ABS_MIN_VALUE = 3.051944088384301E-5D;
  
  public static boolean hasContinuationBit(int in) {
    return ((in & 0x4) == 4);
  }
  
  public static Vec3 read(ByteBuf input) {
    int lowest = input.readUnsignedByte();
    if (lowest == 0)
      return Vec3.ZERO; 
    int middle = input.readUnsignedByte();
    long highest = input.readUnsignedInt();
    long buffer = highest << 16L | (long)(middle << 8) | (long)lowest;
    long scale = (long)(lowest & 0x3);
    if (hasContinuationBit(lowest))
      scale |= ((long)VarInt.read(input) & 0xFFFFFFFFL) << 2L; 
    return new Vec3(
        unpack(buffer >> 3L) * (double)scale, 
        unpack(buffer >> 18L) * (double)scale, 
        unpack(buffer >> 33L) * (double)scale);
  }
  
  public static void write(ByteBuf output, Vec3 value) {
    double x = sanitize(value.x);
    double y = sanitize(value.y);
    double z = sanitize(value.z);
    double chessboardLength = Mth.absMax(x, Mth.absMax(y, z));
    if (chessboardLength < 3.051944088384301E-5D) {
      output.writeByte(0);
      return;
    } 
    long scale = Mth.ceilLong(chessboardLength);
    boolean isPartial = ((scale & 0x3L) != scale);
    long markers = isPartial ? (scale & 0x3L | 0x4L) : scale;
    long xn = pack(x / (double)scale) << 3L;
    long yn = pack(y / (double)scale) << 18L;
    long zn = pack(z / (double)scale) << 33L;
    long buffer = markers | xn | yn | zn;
    output.writeByte((byte)(int)buffer);
    output.writeByte((byte)(int)(buffer >> 8L));
    output.writeInt((int)(buffer >> 16L));
    if (isPartial)
      VarInt.write(output, (int)(scale >> 2L)); 
  }
  
  private static double sanitize(double value) {
    return Double.isNaN(value) ? 0.0D : Math.clamp(value, -1.7179869183E10D, 1.7179869183E10D);
  }
  
  private static long pack(double value) {
    return Math.round((value * 0.5D + 0.5D) * 32766.0D);
  }
  
  private static double unpack(long value) {
    return Math.min((double)(value & 0x7FFFL), 32766.0D) * 2.0D / 32766.0D - 1.0D;
  }
}
