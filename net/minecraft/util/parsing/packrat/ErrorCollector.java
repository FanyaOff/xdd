package net.minecraft.util.parsing.packrat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Util;

public interface ErrorCollector<S> {
  void store(int paramInt, SuggestionSupplier<S> paramSuggestionSupplier, Object paramObject);
  
  default void store(int cursor, Object reason) {
    store(cursor, SuggestionSupplier.empty(), reason);
  }
  
  void finish(int paramInt);
  
  public static class Nop<S> implements ErrorCollector<S> {
    public void store(int cursor, SuggestionSupplier<S> suggestions, Object reason) {}
    
    public void finish(int finalCursor) {}
  }
  
  public static class LongestOnly<S> implements ErrorCollector<S> {
    private static class MutableErrorEntry<S> {
      private SuggestionSupplier<S> suggestions = SuggestionSupplier.empty();
      
      private Object reason = "empty";
    }
    
    private MutableErrorEntry<S>[] entries = new MutableErrorEntry[16];
    
    private int nextErrorEntry;
    
    private int lastCursor = -1;
    
    private void discardErrorsFromShorterParse(int cursor) {
      if (cursor > this.lastCursor) {
        this.lastCursor = cursor;
        this.nextErrorEntry = 0;
      } 
    }
    
    public void finish(int finalCursor) {
      discardErrorsFromShorterParse(finalCursor);
    }
    
    public void store(int cursor, SuggestionSupplier<S> suggestions, Object reason) {
      discardErrorsFromShorterParse(cursor);
      if (cursor == this.lastCursor)
        addErrorEntry(suggestions, reason); 
    }
    
    private void addErrorEntry(SuggestionSupplier<S> suggestions, Object reason) {
      int currentSize = this.entries.length;
      if (this.nextErrorEntry >= currentSize) {
        int newSize = Util.growByHalf(currentSize, this.nextErrorEntry + 1);
        MutableErrorEntry<S>[] newEntries = new MutableErrorEntry[newSize];
        System.arraycopy(this.entries, 0, newEntries, 0, currentSize);
        this.entries = newEntries;
      } 
      int entryIndex = this.nextErrorEntry++;
      MutableErrorEntry<S> entry = this.entries[entryIndex];
      if (entry == null) {
        entry = new MutableErrorEntry<>();
        this.entries[entryIndex] = entry;
      } 
      entry.suggestions = suggestions;
      entry.reason = reason;
    }
    
    public List<ErrorEntry<S>> entries() {
      int errorCount = this.nextErrorEntry;
      if (errorCount == 0)
        return List.of(); 
      List<ErrorEntry<S>> result = new ArrayList<>(errorCount);
      for (int i = 0; i < errorCount; i++) {
        MutableErrorEntry<S> entry = this.entries[i];
        result.add(new ErrorEntry<>(this.lastCursor, entry.suggestions, entry.reason));
      } 
      return result;
    }
    
    public int cursor() {
      return this.lastCursor;
    }
  }
}
