package net.minecraft.util.datafix.fixes;

import com.mojang.datafixers.DSL;
import com.mojang.datafixers.DataFix;
import com.mojang.datafixers.TypeRewriteRule;
import com.mojang.datafixers.schemas.Schema;

public class WriteAndReadFix extends DataFix {
  private final String name;
  
  private final DSL.TypeReference type;
  
  public WriteAndReadFix(Schema outputSchema, String name, DSL.TypeReference type) {
    super(outputSchema, true);
    this.name = name;
    this.type = type;
  }
  
  protected TypeRewriteRule makeRule() {
    return writeAndRead(this.name, getInputSchema().getType(this.type), getOutputSchema().getType(this.type));
  }
}
