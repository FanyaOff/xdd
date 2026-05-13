package net.minecraft.client.renderer.blockentity;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;

public class BlockEntityRenderers {
  private static final Map<BlockEntityType<?>, BlockEntityRendererProvider<?, ?>> PROVIDERS = Maps.newHashMap();
  
  static {
    register(BlockEntityTypes.SIGN, StandingSignRenderer::new);
    register(BlockEntityTypes.HANGING_SIGN, HangingSignRenderer::new);
    register(BlockEntityTypes.MOB_SPAWNER, SpawnerRenderer::new);
    register(BlockEntityTypes.PISTON, paramContext -> new PistonHeadRenderer());
    register(BlockEntityTypes.CHEST, ChestRenderer::new);
    register(BlockEntityTypes.ENDER_CHEST, ChestRenderer::new);
    register(BlockEntityTypes.TRAPPED_CHEST, ChestRenderer::new);
    register(BlockEntityTypes.ENCHANTING_TABLE, EnchantTableRenderer::new);
    register(BlockEntityTypes.LECTERN, LecternRenderer::new);
    register(BlockEntityTypes.END_PORTAL, paramContext -> new TheEndPortalRenderer());
    register(BlockEntityTypes.END_GATEWAY, paramContext -> new TheEndGatewayRenderer());
    register(BlockEntityTypes.BEACON, paramContext -> new BeaconRenderer());
    register(BlockEntityTypes.SKULL, SkullBlockRenderer::new);
    register(BlockEntityTypes.BANNER, BannerRenderer::new);
    register(BlockEntityTypes.STRUCTURE_BLOCK, paramContext -> new BlockEntityWithBoundingBoxRenderer());
    register(BlockEntityTypes.TEST_INSTANCE_BLOCK, paramContext -> new TestInstanceRenderer());
    register(BlockEntityTypes.SHULKER_BOX, ShulkerBoxRenderer::new);
    register(BlockEntityTypes.CONDUIT, ConduitRenderer::new);
    register(BlockEntityTypes.BELL, BellRenderer::new);
    register(BlockEntityTypes.CAMPFIRE, CampfireRenderer::new);
    register(BlockEntityTypes.BRUSHABLE_BLOCK, BrushableBlockRenderer::new);
    register(BlockEntityTypes.DECORATED_POT, DecoratedPotRenderer::new);
    register(BlockEntityTypes.TRIAL_SPAWNER, TrialSpawnerRenderer::new);
    register(BlockEntityTypes.VAULT, VaultRenderer::new);
    register(BlockEntityTypes.COPPER_GOLEM_STATUE, CopperGolemStatueBlockRenderer::new);
    register(BlockEntityTypes.SHELF, ShelfRenderer::new);
  }
  
  private static <T extends net.minecraft.world.level.block.entity.BlockEntity, S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState> void register(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> renderer) {
    PROVIDERS.put(type, renderer);
  }
  
  public static Map<BlockEntityType<?>, BlockEntityRenderer<?, ?>> createEntityRenderers(BlockEntityRendererProvider.Context context) {
    ImmutableMap.Builder<BlockEntityType<?>, BlockEntityRenderer<?, ?>> result = ImmutableMap.builder();
    PROVIDERS.forEach((type, provider) -> {
          try {
            result.put(type, provider.create(context));
          } catch (Exception e) {
            throw new IllegalStateException("Failed to create model for " + String.valueOf(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type)), e);
          } 
        });
    return (Map<BlockEntityType<?>, BlockEntityRenderer<?, ?>>)result.build();
  }
}
