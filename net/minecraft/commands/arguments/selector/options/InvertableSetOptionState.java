package net.minecraft.commands.arguments.selector.options;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.Identifier;

public class InvertableSetOptionState {
  private Limitation state = Limitation.NONE;
  
  private final Set<Identifier> tags = new HashSet<>();
  
  private boolean canLimitToSingle() {
    return (this.state == Limitation.NONE);
  }
  
  private boolean canLimitToMultiple() {
    return (this.state != Limitation.SINGLE);
  }
  
  public boolean canParsePositiveElement() {
    return canLimitToSingle();
  }
  
  public boolean canParseNegativeElement() {
    return canLimitToMultiple();
  }
  
  public boolean canParseAnyTag() {
    return canLimitToMultiple();
  }
  
  public boolean canParseTag(Identifier tag) {
    return (canParseAnyTag() && !this.tags.contains(tag));
  }
  
  public boolean canParseAny() {
    return (this.state != Limitation.SINGLE);
  }
  
  public boolean canParseElement(boolean inverted) {
    return inverted ? canParseNegativeElement() : canParsePositiveElement();
  }
  
  private void markParsedSingle() {
    this.state = Limitation.SINGLE;
  }
  
  private void markParsedMultiple() {
    this.state = Limitation.MULTIPLE;
  }
  
  public void markParsedPositiveElement() {
    markParsedSingle();
  }
  
  public void markParsedNegativeElement() {
    markParsedMultiple();
  }
  
  public void markParsedTag(Identifier tag) {
    markParsedMultiple();
    this.tags.add(tag);
  }
  
  public void markParsedElement(boolean inverted) {
    if (inverted) {
      markParsedNegativeElement();
    } else {
      markParsedPositiveElement();
    } 
  }
  
  private enum Limitation {
    NONE, SINGLE, MULTIPLE;
  }
}
