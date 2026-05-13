package net.minecraft.client.renderer.item.properties.numeric;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;

public class CompassAngle implements RangeSelectItemModelProperty {
  public static final MapCodec<CompassAngle> MAP_CODEC = CompassAngleState.MAP_CODEC.xmap(CompassAngle::new, c -> c.state);
  
  private final CompassAngleState state;
  
  public CompassAngle(boolean wobble, CompassAngleState.CompassTarget compassTarget) {
    this(new CompassAngleState(wobble, compassTarget));
  }
  
  private CompassAngle(CompassAngleState state) {
    this.state = state;
  }
  
  public float get(ItemStack itemStack, ClientLevel level, ItemOwner owner, int seed) {
    return this.state.get(itemStack, level, owner, seed);
  }
  
  public MapCodec<CompassAngle> type() {
    return MAP_CODEC;
  }
}
