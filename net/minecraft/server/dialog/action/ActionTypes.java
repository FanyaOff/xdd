package net.minecraft.server.dialog.action;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.resources.Identifier;

public class ActionTypes {
  public static MapCodec<? extends Action> bootstrap(Registry<MapCodec<? extends Action>> registry) {
    StaticAction.WRAPPED_CODECS.forEach((action, codec) -> 
        Registry.register(registry, Identifier.withDefaultNamespace(action.getSerializedName()), codec));
    Registry.register(registry, Identifier.withDefaultNamespace("dynamic/run_command"), CommandTemplate.MAP_CODEC);
    return Registry.<MapCodec<? extends Action>, MapCodec<? extends Action>>register(registry, Identifier.withDefaultNamespace("dynamic/custom"), CustomAll.MAP_CODEC);
  }
}
