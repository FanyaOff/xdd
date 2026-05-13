package net.minecraft.server.permissions;

public interface LevelBasedPermissionSet extends PermissionSet {
  @Deprecated
  public static final LevelBasedPermissionSet ALL = create(PermissionLevel.ALL);
  
  public static final LevelBasedPermissionSet MODERATOR = create(PermissionLevel.MODERATORS);
  
  public static final LevelBasedPermissionSet GAMEMASTER = create(PermissionLevel.GAMEMASTERS);
  
  public static final LevelBasedPermissionSet ADMIN = create(PermissionLevel.ADMINS);
  
  public static final LevelBasedPermissionSet OWNER = create(PermissionLevel.OWNERS);
  
  PermissionLevel level();
  
  default boolean hasPermission(Permission permission) {
    if (permission instanceof Permission.HasCommandLevel) {
      Permission.HasCommandLevel levelCheck = (Permission.HasCommandLevel)permission;
      return level().isEqualOrHigherThan(levelCheck.level());
    } 
    if (permission.equals(Permissions.COMMANDS_ENTITY_SELECTORS))
      return level().isEqualOrHigherThan(PermissionLevel.GAMEMASTERS); 
    return false;
  }
  
  default PermissionSet union(PermissionSet other) {
    if (other instanceof LevelBasedPermissionSet) {
      LevelBasedPermissionSet otherSet = (LevelBasedPermissionSet)other;
      if (level().isEqualOrHigherThan(otherSet.level()))
        return otherSet; 
      return this;
    } 
    return PermissionSet.super.union(other);
  }
  
  static LevelBasedPermissionSet forLevel(PermissionLevel level) {
    switch (level) {
      default:
        throw new MatchException(null, null);
      case ALL:
      
      case MODERATORS:
      
      case GAMEMASTERS:
      
      case ADMINS:
      
      case OWNERS:
        break;
    } 
    return 



      
      OWNER;
  }
  
  private static LevelBasedPermissionSet create(final PermissionLevel level) {
    return new LevelBasedPermissionSet() {
        public PermissionLevel level() {
          return level;
        }
        
        public String toString() {
          return "permission level: " + level.name();
        }
      };
  }
}
