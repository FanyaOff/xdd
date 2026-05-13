package net.minecraft.world.level.block;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SkullBlock extends AbstractSkullBlock {
  public static final MapCodec<SkullBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group((App)
        Type.CODEC.fieldOf("kind").forGetter(AbstractSkullBlock::getType), 
        (App)propertiesCodec())
      .apply((Applicative)i, SkullBlock::new));
  
  public MapCodec<? extends SkullBlock> codec() {
    return CODEC;
  }
  
  public static interface Type extends StringRepresentable {
    public static final Map<String, Type> TYPES = new Object2ObjectArrayMap();
    
    public static final Codec<Type> CODEC = Codec.stringResolver(StringRepresentable::getSerializedName, TYPES::get);
  }
  
  public enum Types implements Type {
    SKELETON("skeleton"),
    WITHER_SKELETON("wither_skeleton"),
    PLAYER("player"),
    ZOMBIE("zombie"),
    CREEPER("creeper"),
    PIGLIN("piglin"),
    DRAGON("dragon");
    
    private final String name;
    
    Types(String name) {
      this.name = name;
      TYPES.put(name, this);
    }
    
    public String getSerializedName() {
      return this.name;
    }
  }
  
  public static final int MAX = RotationSegment.getMaxSegmentIndex();
  
  private static final int ROTATIONS = MAX + 1;
  
  public static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
  
  private static final VoxelShape SHAPE = Block.column(8.0D, 0.0D, 8.0D);
  
  private static final VoxelShape SHAPE_PIGLIN = Block.column(10.0D, 0.0D, 8.0D);
  
  protected SkullBlock(Type type, BlockBehaviour.Properties properties) {
    super(type, properties);
    registerDefaultState(defaultBlockState().setValue(ROTATION, Integer.valueOf(0)));
  }
  
  protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    return (getType() == Types.PIGLIN) ? SHAPE_PIGLIN : SHAPE;
  }
  
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return super.getStateForPlacement(context).setValue(ROTATION, Integer.valueOf(RotationSegment.convertToSegment(context.getRotation())));
  }
  
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(ROTATION, Integer.valueOf(rotation.rotate(((Integer)state.getValue(ROTATION)).intValue(), ROTATIONS)));
  }
  
  protected BlockState mirror(BlockState state, Mirror mirror) {
    return state.setValue(ROTATION, Integer.valueOf(mirror.mirror(((Integer)state.getValue(ROTATION)).intValue(), ROTATIONS)));
  }
  
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    super.createBlockStateDefinition(builder);
    builder.add(ROTATION);
  }
}
