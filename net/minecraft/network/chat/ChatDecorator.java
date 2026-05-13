package net.minecraft.network.chat;

import net.minecraft.server.level.ServerPlayer;

@FunctionalInterface
public interface ChatDecorator {
  public static final ChatDecorator PLAIN = (player, plain) -> plain;
  
  Component decorate(ServerPlayer paramServerPlayer, Component paramComponent);
}
