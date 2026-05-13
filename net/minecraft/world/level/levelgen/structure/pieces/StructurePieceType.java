package net.minecraft.world.level.levelgen.structure.pieces;

import java.util.Locale;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.OceanRuinPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public interface StructurePieceType {
  public static final StructurePieceType MINE_SHAFT_CORRIDOR = setPieceId(net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces.MineShaftCorridor::new, "MSCorridor");
  
  public static final StructurePieceType MINE_SHAFT_CROSSING = setPieceId(net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces.MineShaftCrossing::new, "MSCrossing");
  
  public static final StructurePieceType MINE_SHAFT_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces.MineShaftRoom::new, "MSRoom");
  
  public static final StructurePieceType MINE_SHAFT_STAIRS = setPieceId(net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces.MineShaftStairs::new, "MSStairs");
  
  public static final StructurePieceType NETHER_FORTRESS_BRIDGE_CROSSING = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.BridgeCrossing::new, "NeBCr");
  
  public static final StructurePieceType NETHER_FORTRESS_BRIDGE_END_FILLER = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.BridgeEndFiller::new, "NeBEF");
  
  public static final StructurePieceType NETHER_FORTRESS_BRIDGE_STRAIGHT = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.BridgeStraight::new, "NeBS");
  
  public static final StructurePieceType NETHER_FORTRESS_CASTLE_CORRIDOR_STAIRS = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.CastleCorridorStairsPiece::new, "NeCCS");
  
  public static final StructurePieceType NETHER_FORTRESS_CASTLE_CORRIDOR_T_BALCONY = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.CastleCorridorTBalconyPiece::new, "NeCTB");
  
  public static final StructurePieceType NETHER_FORTRESS_CASTLE_ENTRANCE = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.CastleEntrance::new, "NeCE");
  
  public static final StructurePieceType NETHER_FORTRESS_CASTLE_SMALL_CORRIDOR_CROSSING = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.CastleSmallCorridorCrossingPiece::new, "NeSCSC");
  
  public static final StructurePieceType NETHER_FORTRESS_CASTLE_SMALL_CORRIDOR_LEFT_TURN = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.CastleSmallCorridorLeftTurnPiece::new, "NeSCLT");
  
  public static final StructurePieceType NETHER_FORTRESS_CASTLE_SMALL_CORRIDOR = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.CastleSmallCorridorPiece::new, "NeSC");
  
  public static final StructurePieceType NETHER_FORTRESS_CASTLE_SMALL_CORRIDOR_RIGHT_TURN = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.CastleSmallCorridorRightTurnPiece::new, "NeSCRT");
  
  public static final StructurePieceType NETHER_FORTRESS_CASTLE_STALK_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.CastleStalkRoom::new, "NeCSR");
  
  public static final StructurePieceType NETHER_FORTRESS_MONSTER_THRONE = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.MonsterThrone::new, "NeMT");
  
  public static final StructurePieceType NETHER_FORTRESS_ROOM_CROSSING = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.RoomCrossing::new, "NeRC");
  
  public static final StructurePieceType NETHER_FORTRESS_STAIRS_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.StairsRoom::new, "NeSR");
  
  public static final StructurePieceType NETHER_FORTRESS_START = setPieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.StartPiece::new, "NeStart");
  
  public static final StructurePieceType STRONGHOLD_CHEST_CORRIDOR = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.ChestCorridor::new, "SHCC");
  
  public static final StructurePieceType STRONGHOLD_FILLER_CORRIDOR = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.FillerCorridor::new, "SHFC");
  
  public static final StructurePieceType STRONGHOLD_FIVE_CROSSING = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.FiveCrossing::new, "SH5C");
  
  public static final StructurePieceType STRONGHOLD_LEFT_TURN = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.LeftTurn::new, "SHLT");
  
  public static final StructurePieceType STRONGHOLD_LIBRARY = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.Library::new, "SHLi");
  
  public static final StructurePieceType STRONGHOLD_PORTAL_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.PortalRoom::new, "SHPR");
  
  public static final StructurePieceType STRONGHOLD_PRISON_HALL = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.PrisonHall::new, "SHPH");
  
  public static final StructurePieceType STRONGHOLD_RIGHT_TURN = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.RightTurn::new, "SHRT");
  
  public static final StructurePieceType STRONGHOLD_ROOM_CROSSING = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.RoomCrossing::new, "SHRC");
  
  public static final StructurePieceType STRONGHOLD_STAIRS_DOWN = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.StairsDown::new, "SHSD");
  
  public static final StructurePieceType STRONGHOLD_START = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.StartPiece::new, "SHStart");
  
  public static final StructurePieceType STRONGHOLD_STRAIGHT = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.Straight::new, "SHS");
  
  public static final StructurePieceType STRONGHOLD_STRAIGHT_STAIRS_DOWN = setPieceId(net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.StraightStairsDown::new, "SHSSD");
  
  public static final StructurePieceType JUNGLE_PYRAMID_PIECE = setPieceId(net.minecraft.world.level.levelgen.structure.structures.JungleTemplePiece::new, "TeJP");
  
  public static final StructurePieceType OCEAN_RUIN = setTemplatePieceId(OceanRuinPieces.OceanRuinPiece::create, "ORP");
  
  public static final StructurePieceType IGLOO = setTemplatePieceId(net.minecraft.world.level.levelgen.structure.structures.IglooPieces.IglooPiece::new, "Iglu");
  
  public static final StructurePieceType RUINED_PORTAL = setFullContextPieceId(net.minecraft.world.level.levelgen.structure.structures.RuinedPortalPiece::new, "RUPO");
  
  public static final StructurePieceType SWAMPLAND_HUT = setPieceId(net.minecraft.world.level.levelgen.structure.structures.SwampHutPiece::new, "TeSH");
  
  public static final StructurePieceType DESERT_PYRAMID_PIECE = setPieceId(net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece::new, "TeDP");
  
  public static final StructurePieceType OCEAN_MONUMENT_BUILDING = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.MonumentBuilding::new, "OMB");
  
  public static final StructurePieceType OCEAN_MONUMENT_CORE_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentCoreRoom::new, "OMCR");
  
  public static final StructurePieceType OCEAN_MONUMENT_DOUBLE_X_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentDoubleXRoom::new, "OMDXR");
  
  public static final StructurePieceType OCEAN_MONUMENT_DOUBLE_XY_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentDoubleXYRoom::new, "OMDXYR");
  
  public static final StructurePieceType OCEAN_MONUMENT_DOUBLE_Y_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentDoubleYRoom::new, "OMDYR");
  
  public static final StructurePieceType OCEAN_MONUMENT_DOUBLE_YZ_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentDoubleYZRoom::new, "OMDYZR");
  
  public static final StructurePieceType OCEAN_MONUMENT_DOUBLE_Z_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentDoubleZRoom::new, "OMDZR");
  
  public static final StructurePieceType OCEAN_MONUMENT_ENTRY_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentEntryRoom::new, "OMEntry");
  
  public static final StructurePieceType OCEAN_MONUMENT_PENTHOUSE = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentPenthouse::new, "OMPenthouse");
  
  public static final StructurePieceType OCEAN_MONUMENT_SIMPLE_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentSimpleRoom::new, "OMSimple");
  
  public static final StructurePieceType OCEAN_MONUMENT_SIMPLE_TOP_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentSimpleTopRoom::new, "OMSimpleT");
  
  public static final StructurePieceType OCEAN_MONUMENT_WING_ROOM = setPieceId(net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.OceanMonumentWingRoom::new, "OMWR");
  
  public static final StructurePieceType END_CITY_PIECE = setTemplatePieceId(net.minecraft.world.level.levelgen.structure.structures.EndCityPieces.EndCityPiece::new, "ECP");
  
  public static final StructurePieceType WOODLAND_MANSION_PIECE = setTemplatePieceId(net.minecraft.world.level.levelgen.structure.structures.WoodlandMansionPieces.WoodlandMansionPiece::new, "WMP");
  
  public static final StructurePieceType BURIED_TREASURE_PIECE = setPieceId(net.minecraft.world.level.levelgen.structure.structures.BuriedTreasurePieces.BuriedTreasurePiece::new, "BTP");
  
  public static final StructurePieceType SHIPWRECK_PIECE = setTemplatePieceId(net.minecraft.world.level.levelgen.structure.structures.ShipwreckPieces.ShipwreckPiece::new, "Shipwreck");
  
  public static final StructurePieceType NETHER_FOSSIL = setTemplatePieceId(net.minecraft.world.level.levelgen.structure.structures.NetherFossilPieces.NetherFossilPiece::new, "NeFos");
  
  public static final StructurePieceType JIGSAW = setFullContextPieceId(net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece::new, "jigsaw");
  
  StructurePiece load(StructurePieceSerializationContext paramStructurePieceSerializationContext, CompoundTag paramCompoundTag);
  
  public static interface ContextlessType extends StructurePieceType {
    StructurePiece load(CompoundTag param1CompoundTag);
    
    default StructurePiece load(StructurePieceSerializationContext context, CompoundTag tag) {
      return load(tag);
    }
  }
  
  public static interface StructureTemplateType extends StructurePieceType {
    StructurePiece load(StructureTemplateManager param1StructureTemplateManager, CompoundTag param1CompoundTag);
    
    default StructurePiece load(StructurePieceSerializationContext context, CompoundTag tag) {
      return load(context.structureTemplateManager(), tag);
    }
  }
  
  private static StructurePieceType setFullContextPieceId(StructurePieceType type, String id) {
    return Registry.<StructurePieceType>register(BuiltInRegistries.STRUCTURE_PIECE, id.toLowerCase(Locale.ROOT), type);
  }
  
  private static StructurePieceType setPieceId(ContextlessType type, String id) {
    return setFullContextPieceId(type, id);
  }
  
  private static StructurePieceType setTemplatePieceId(StructureTemplateType type, String id) {
    return setFullContextPieceId(type, id);
  }
}
