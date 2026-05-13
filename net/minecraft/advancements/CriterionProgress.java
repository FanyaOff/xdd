package net.minecraft.advancements;

import java.time.Instant;
import net.minecraft.network.FriendlyByteBuf;

public class CriterionProgress {
  private Instant obtained;
  
  public CriterionProgress() {}
  
  public CriterionProgress(Instant obtained) {
    this.obtained = obtained;
  }
  
  public boolean isDone() {
    return (this.obtained != null);
  }
  
  public void grant() {
    this.obtained = Instant.now();
  }
  
  public void revoke() {
    this.obtained = null;
  }
  
  public Instant getObtained() {
    return this.obtained;
  }
  
  public String toString() {
    return "CriterionProgress{obtained=" + String.valueOf((this.obtained == null) ? "false" : this.obtained) + "}";
  }
  
  public void serializeToNetwork(FriendlyByteBuf output) {
    output.writeNullable(this.obtained, FriendlyByteBuf::writeInstant);
  }
  
  public static CriterionProgress fromNetwork(FriendlyByteBuf input) {
    CriterionProgress result = new CriterionProgress();
    result.obtained = input.<Instant>readNullable(FriendlyByteBuf::readInstant);
    return result;
  }
}
