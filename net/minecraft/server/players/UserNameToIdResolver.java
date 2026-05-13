package net.minecraft.server.players;

import java.util.Optional;
import java.util.UUID;

public interface UserNameToIdResolver {
  void add(NameAndId paramNameAndId);
  
  Optional<NameAndId> get(String paramString);
  
  Optional<NameAndId> get(UUID paramUUID);
  
  void resolveOfflineUsers(boolean paramBoolean);
  
  void save();
}
