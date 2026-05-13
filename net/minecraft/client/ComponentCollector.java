package net.minecraft.client;

import com.google.common.collect.Lists;
import java.util.List;
import net.minecraft.network.chat.FormattedText;

public class ComponentCollector {
  private final List<FormattedText> parts = Lists.newArrayList();
  
  public void append(FormattedText component) {
    this.parts.add(component);
  }
  
  public FormattedText getResult() {
    if (this.parts.isEmpty())
      return null; 
    if (this.parts.size() == 1)
      return this.parts.get(0); 
    return FormattedText.composite(this.parts);
  }
  
  public FormattedText getResultOrEmpty() {
    FormattedText result = getResult();
    return (result != null) ? result : FormattedText.EMPTY;
  }
  
  public void reset() {
    this.parts.clear();
  }
}
