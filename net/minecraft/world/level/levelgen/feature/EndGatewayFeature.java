package net.minecraft.world.level.levelgen.feature;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.levelgen.feature.configurations.EndGatewayConfiguration;

public class EndGatewayFeature extends Feature<EndGatewayConfiguration> {
  public EndGatewayFeature(Codec<EndGatewayConfiguration> codec) {
    super(codec);
  }
  
  public boolean place(FeaturePlaceContext<EndGatewayConfiguration> context) {
    BlockPos origin = context.origin();
    WorldGenLevel level = context.level();
    EndGatewayConfiguration config = context.config();
    for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, -2, -1), origin.offset(1, 2, 1))) {
      boolean sameX = (pos.getX() == origin.getX());
      boolean sameY = (pos.getY() == origin.getY());
      boolean sameZ = (pos.getZ() == origin.getZ());
      boolean end = (Math.abs(pos.getY() - origin.getY()) == 2);
      if (sameX && sameY && sameZ) {
        BlockPos immutable = pos.immutable();
        setBlock(level, immutable, Blocks.END_GATEWAY.defaultBlockState());
        config.getExit().ifPresent(targetPos -> {
              BlockEntity exitEntity = level.getBlockEntity(immutable);
              if (exitEntity instanceof TheEndGatewayBlockEntity) {
                TheEndGatewayBlockEntity exitGateway = (TheEndGatewayBlockEntity)exitEntity;
                exitGateway.setExitPosition(targetPos, config.isExitExact());
              } 
            });
        continue;
      } 
      if (sameY) {
        setBlock(level, pos, Blocks.AIR.defaultBlockState());
        continue;
      } 
      if (end && sameX && sameZ) {
        setBlock(level, pos, Blocks.BEDROCK.defaultBlockState());
        continue;
      } 
      if ((!sameX && !sameZ) || end) {
        setBlock(level, pos, Blocks.AIR.defaultBlockState());
        continue;
      } 
      setBlock(level, pos, Blocks.BEDROCK.defaultBlockState());
    } 
    return true;
  }
}
