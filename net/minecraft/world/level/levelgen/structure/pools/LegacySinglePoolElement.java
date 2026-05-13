package net.minecraft.world.level.levelgen.structure.pools;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Function4;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class LegacySinglePoolElement extends SinglePoolElement {
  public static final MapCodec<LegacySinglePoolElement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        (App)templateCodec(), 
        (App)processorsCodec(), 
        (App)projectionCodec(), 
        (App)overrideLiquidSettingsCodec())
      .apply((Applicative)i, LegacySinglePoolElement::new));
  
  protected LegacySinglePoolElement(Either<Identifier, StructureTemplate> template, Holder<StructureProcessorList> processors, StructureTemplatePool.Projection projection, Optional<LiquidSettings> liquidSettings) {
    super(template, processors, projection, liquidSettings);
  }
  
  protected StructurePlaceSettings getSettings(Rotation rotation, BoundingBox chunkBB, LiquidSettings liquidSettings, boolean keepJigsaws) {
    StructurePlaceSettings settings = super.getSettings(rotation, chunkBB, liquidSettings, keepJigsaws);
    settings.popProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
    settings.addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR);
    return settings;
  }
  
  public StructurePoolElementType<?> getType() {
    return StructurePoolElementType.LEGACY;
  }
  
  public String toString() {
    return "LegacySingle[" + String.valueOf(this.template) + "]";
  }
}
