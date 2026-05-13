package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.Typed;
import com.mojang.datafixers.schemas.Schema;
import com.mojang.serialization.Dynamic;

public class LevelDatDifficultyFix extends DataFix {
  public LevelDatDifficultyFix(Schema outputSchema) {
    super(outputSchema, false);
  }
  
  protected TypeRewriteRule makeRule() {
    return fixTypeEverywhereTyped("LevelDatDifficultyFix", getInputSchema().getType(References.LIGHTWEIGHT_LEVEL), input -> 
        input.update(DSL.remainderFinder(), levelData -> {
            int difficulty = levelData.get("Difficulty").asInt(2);
            switch (difficulty) {
              case 0:
              
              case 1:
              
              case 3:
              
              default:
                break;
            } 
            String newDifficulty = "normal";
            Dynamic<?> difficultySettings = levelData.emptyMap()
              .set("difficulty", levelData.createString(newDifficulty))
              .set("hardcore", levelData.createBoolean(levelData.get("hardcore").asBoolean(false)))
              .set("locked", levelData.createBoolean(levelData.get("DifficultyLocked").asBoolean(false)));
            return levelData.set("difficulty_settings", difficultySettings)
              .remove("Difficulty")
              .remove("hardcore")
              .remove("DifficultyLocked");
          }));
  }
}
