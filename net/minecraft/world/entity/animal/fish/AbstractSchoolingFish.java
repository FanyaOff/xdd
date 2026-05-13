package net.minecraft.world.entity.animal.fish;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FollowFlockLeaderGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

public abstract class AbstractSchoolingFish extends AbstractFish {
  private AbstractSchoolingFish leader;
  
  private int schoolSize = 1;
  
  public AbstractSchoolingFish(EntityType<? extends AbstractSchoolingFish> type, Level level) {
    super((EntityType)type, level);
  }
  
  protected void registerGoals() {
    super.registerGoals();
    this.goalSelector.addGoal(5, new FollowFlockLeaderGoal(this));
  }
  
  public int getMaxSpawnClusterSize() {
    return getMaxSchoolSize();
  }
  
  public int getMaxSchoolSize() {
    return super.getMaxSpawnClusterSize();
  }
  
  protected boolean canRandomSwim() {
    return !isFollower();
  }
  
  public boolean isFollower() {
    return (this.leader != null && this.leader.isAlive());
  }
  
  public AbstractSchoolingFish startFollowing(AbstractSchoolingFish leader) {
    this.leader = leader;
    leader.addFollower();
    return leader;
  }
  
  public void stopFollowing() {
    this.leader.removeFollower();
    this.leader = null;
  }
  
  private void addFollower() {
    this.schoolSize++;
  }
  
  private void removeFollower() {
    this.schoolSize--;
  }
  
  public boolean canBeFollowed() {
    return (hasFollowers() && this.schoolSize < getMaxSchoolSize());
  }
  
  public void tick() {
    super.tick();
    if (hasFollowers() && level().getRandom().nextInt(200) == 1) {
      List<? extends AbstractFish> neighbors = level().getEntitiesOfClass((Class)getClass(), getBoundingBox().inflate(8.0D, 8.0D, 8.0D));
      if (neighbors.size() <= 1)
        this.schoolSize = 1; 
    } 
  }
  
  public boolean hasFollowers() {
    return (this.schoolSize > 1);
  }
  
  public boolean inRangeOfLeader() {
    return (distanceToSqr(this.leader) <= 121.0D);
  }
  
  public void pathToLeader() {
    if (isFollower())
      getNavigation().moveTo(this.leader, 1.0D); 
  }
  
  public void addFollowers(Stream<? extends AbstractSchoolingFish> abstractSchoolingFishStream) {
    abstractSchoolingFishStream.limit((long)(getMaxSchoolSize() - this.schoolSize)).filter(f -> (f != this)).forEach(otherFish -> otherFish.startFollowing(this));
  }
  
  public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, SpawnGroupData groupData) {
    super.finalizeSpawn(level, difficulty, spawnReason, groupData);
    if (groupData == null) {
      groupData = new SchoolSpawnGroupData(this);
    } else {
      startFollowing(((SchoolSpawnGroupData)groupData).leader);
    } 
    return groupData;
  }
  
  public static class SchoolSpawnGroupData implements SpawnGroupData {
    public final AbstractSchoolingFish leader;
    
    public SchoolSpawnGroupData(AbstractSchoolingFish leader) {
      this.leader = leader;
    }
  }
}
