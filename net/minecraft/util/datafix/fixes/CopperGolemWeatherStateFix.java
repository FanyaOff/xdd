package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class CopperGolemWeatherStateFix extends NamedEntityFix {
  public CopperGolemWeatherStateFix(Schema outputSchema) {
    super(outputSchema, false, "CopperGolemWeatherStateFix", References.ENTITY, "minecraft:copper_golem");
  }
  
  protected Typed<?> fix(Typed<?> entity) {
    return entity.update(DSL.remainderFinder(), tag -> tag.update("weather_state", CopperGolemWeatherStateFix::fixWeatherState));
  }
  
  private static Dynamic<?> fixWeatherState(Dynamic<?> value) {
    switch (value.asInt(0)) {
      case 1:
      
      case 2:
      
      case 3:
      
      default:
        break;
    } 
    return 


      
      value.createString("unaffected");
  }
}
