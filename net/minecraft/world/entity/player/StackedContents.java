package net.minecraft.world.entity.player;

import com.google.common.annotations.VisibleForTesting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.ObjectIterable;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntMaps;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

public class StackedContents<T> {
  public final Reference2IntOpenHashMap<T> amounts = new Reference2IntOpenHashMap();
  
  private boolean hasAtLeast(T item, int count) {
    return (this.amounts.getInt(item) >= count);
  }
  
  private void take(T item, int amount) {
    int previous = this.amounts.addTo(item, -amount);
    if (previous < amount)
      throw new IllegalStateException("Took " + amount + " items, but only had " + previous); 
  }
  
  private void put(T item, int count) {
    this.amounts.addTo(item, count);
  }
  
  public boolean tryPick(List<? extends IngredientInfo<T>> ingredients, int amount, Output<T> output) {
    return new RecipePicker(ingredients).tryPick(amount, output);
  }
  
  public int tryPickAll(List<? extends IngredientInfo<T>> ingredients, int maxSize, Output<T> output) {
    return new RecipePicker(ingredients).tryPickAll(maxSize, output);
  }
  
  public void clear() {
    this.amounts.clear();
  }
  
  public void account(T item, int count) {
    put(item, count);
  }
  
  private List<T> getUniqueAvailableIngredientItems(Iterable<? extends IngredientInfo<T>> ingredients) {
    List<T> result = new ArrayList<>();
    for (ObjectIterator<Reference2IntMap.Entry<T>> objectIterator = Reference2IntMaps.fastIterable((Reference2IntMap)this.amounts).iterator(); objectIterator.hasNext(); ) {
      Reference2IntMap.Entry<T> availableItem = objectIterator.next();
      if (availableItem.getIntValue() > 0 && anyIngredientMatches(ingredients, (T)availableItem.getKey()))
        result.add((T)availableItem.getKey()); 
    } 
    return result;
  }
  
  private static <T> boolean anyIngredientMatches(Iterable<? extends IngredientInfo<T>> ingredients, T item) {
    for (IngredientInfo<T> ingredient : ingredients) {
      if (ingredient.acceptsItem(item))
        return true; 
    } 
    return false;
  }
  
  @VisibleForTesting
  public int getResultUpperBound(List<? extends IngredientInfo<T>> ingredients) {
    int min = Integer.MAX_VALUE;
    ObjectIterable<Reference2IntMap.Entry<T>> availableItems = Reference2IntMaps.fastIterable((Reference2IntMap)this.amounts);
    label20: for (IngredientInfo<T> ingredient : ingredients) {
      int max = 0;
      for (ObjectIterator<Reference2IntMap.Entry<T>> objectIterator = availableItems.iterator(); objectIterator.hasNext(); ) {
        Reference2IntMap.Entry<T> entry = objectIterator.next();
        int itemCount = entry.getIntValue();
        if (itemCount <= max)
          continue; 
        if (ingredient.acceptsItem((T)entry.getKey()))
          max = itemCount; 
        if (max >= min)
          continue label20; 
      } 
      min = max;
      if (min == 0)
        break; 
    } 
    return min;
  }
  
  private class RecipePicker {
    private final List<? extends StackedContents.IngredientInfo<T>> ingredients;
    
    private final int ingredientCount;
    
    private final List<T> items;
    
    private final int itemCount;
    
    private final BitSet data;
    
    private final IntList path = new IntArrayList();
    
    public RecipePicker(List<? extends StackedContents.IngredientInfo<T>> ingredients) {
      this.ingredients = ingredients;
      this.ingredientCount = ingredients.size();
      this.items = StackedContents.this.getUniqueAvailableIngredientItems(ingredients);
      this.itemCount = this.items.size();
      this.data = new BitSet(visitedIngredientCount() + visitedItemCount() + satisfiedCount() + connectionCount() + residualCount());
      setInitialConnections();
    }
    
    private void setInitialConnections() {
      for (int ingredient = 0; ingredient < this.ingredientCount; ingredient++) {
        StackedContents.IngredientInfo<T> ingredientInfo = this.ingredients.get(ingredient);
        for (int item = 0; item < this.itemCount; item++) {
          if (ingredientInfo.acceptsItem(this.items.get(item)))
            setConnection(item, ingredient); 
        } 
      } 
    }
    
    public boolean tryPick(int capacity, StackedContents.Output<T> output) {
      if (capacity <= 0)
        return true; 
      int satisfiedIngredientCount = 0;
      while (true) {
        IntList path = tryAssigningNewItem(capacity);
        if (path == null)
          break; 
        int assignedItem = path.getInt(0);
        StackedContents.this.take(this.items.get(assignedItem), capacity);
        int satisfiedIngredient = path.size() - 1;
        setSatisfied(path.getInt(satisfiedIngredient));
        satisfiedIngredientCount++;
        for (int i = 0; i < path.size() - 1; i++) {
          if (isPathIndexItem(i)) {
            int item = path.getInt(i);
            int j = path.getInt(i + 1);
            assign(item, j);
          } else {
            int item = path.getInt(i + 1);
            int j = path.getInt(i);
            unassign(item, j);
          } 
        } 
      } 
      boolean isValidAssignment = (satisfiedIngredientCount == this.ingredientCount);
      boolean hasOutput = (isValidAssignment && output != null);
      clearAllVisited();
      clearSatisfied();
      for (int ingredient = 0; ingredient < this.ingredientCount; ingredient++) {
        for (int item = 0; item < this.itemCount; item++) {
          if (isAssigned(item, ingredient)) {
            unassign(item, ingredient);
            StackedContents.this.put(this.items.get(item), capacity);
            if (hasOutput) {
              output.accept(this.items.get(item));
              break;
            } 
            break;
          } 
        } 
      } 
      assert this.data.get(residualOffset(), residualOffset() + residualCount()).isEmpty();
      return isValidAssignment;
    }
    
    private static boolean isPathIndexItem(int index) {
      return ((index & 0x1) == 0);
    }
    
    private IntList tryAssigningNewItem(int capacity) {
      clearAllVisited();
      for (int item = 0; item < this.itemCount; item++) {
        if (StackedContents.this.hasAtLeast(this.items.get(item), capacity)) {
          IntList path = findNewItemAssignmentPath(item);
          if (path != null)
            return path; 
        } 
      } 
      return null;
    }
    
    private IntList findNewItemAssignmentPath(int startingItem) {
      this.path.clear();
      visitItem(startingItem);
      this.path.add(startingItem);
      while (!this.path.isEmpty()) {
        int pathLength = this.path.size();
        if (isPathIndexItem(pathLength - 1)) {
          int itemToAssign = this.path.getInt(pathLength - 1);
          for (int ingredient = 0; ingredient < this.ingredientCount; ingredient++) {
            if (!hasVisitedIngredient(ingredient) && hasConnection(itemToAssign, ingredient) && !isAssigned(itemToAssign, ingredient)) {
              visitIngredient(ingredient);
              this.path.add(ingredient);
              break;
            } 
          } 
        } else {
          int lastAssignedIngredient = this.path.getInt(pathLength - 1);
          if (!isSatisfied(lastAssignedIngredient))
            return this.path; 
          for (int item = 0; item < this.itemCount; item++) {
            if (!hasVisitedItem(item) && isAssigned(item, lastAssignedIngredient)) {
              assert hasConnection(item, lastAssignedIngredient);
              visitItem(item);
              this.path.add(item);
              break;
            } 
          } 
        } 
        int newLength = this.path.size();
        if (newLength == pathLength)
          this.path.removeInt(newLength - 1); 
      } 
      return null;
    }
    
    private int visitedIngredientOffset() {
      return 0;
    }
    
    private int visitedIngredientCount() {
      return this.ingredientCount;
    }
    
    private int visitedItemOffset() {
      return visitedIngredientOffset() + visitedIngredientCount();
    }
    
    private int visitedItemCount() {
      return this.itemCount;
    }
    
    private int satisfiedOffset() {
      return visitedItemOffset() + visitedItemCount();
    }
    
    private int satisfiedCount() {
      return this.ingredientCount;
    }
    
    private int connectionOffset() {
      return satisfiedOffset() + satisfiedCount();
    }
    
    private int connectionCount() {
      return this.ingredientCount * this.itemCount;
    }
    
    private int residualOffset() {
      return connectionOffset() + connectionCount();
    }
    
    private int residualCount() {
      return this.ingredientCount * this.itemCount;
    }
    
    private boolean isSatisfied(int ingredient) {
      return this.data.get(getSatisfiedIndex(ingredient));
    }
    
    private void setSatisfied(int ingredient) {
      this.data.set(getSatisfiedIndex(ingredient));
    }
    
    private int getSatisfiedIndex(int ingredient) {
      assert ingredient >= 0 && ingredient < this.ingredientCount;
      return satisfiedOffset() + ingredient;
    }
    
    private void clearSatisfied() {
      clearRange(satisfiedOffset(), satisfiedCount());
    }
    
    private void setConnection(int item, int ingredient) {
      this.data.set(getConnectionIndex(item, ingredient));
    }
    
    private boolean hasConnection(int item, int ingredient) {
      return this.data.get(getConnectionIndex(item, ingredient));
    }
    
    private int getConnectionIndex(int item, int ingredient) {
      assert item >= 0 && item < this.itemCount;
      assert ingredient >= 0 && ingredient < this.ingredientCount;
      return connectionOffset() + item * this.ingredientCount + ingredient;
    }
    
    private boolean isAssigned(int item, int ingredient) {
      return this.data.get(getResidualIndex(item, ingredient));
    }
    
    private void assign(int item, int ingredient) {
      int residualIndex = getResidualIndex(item, ingredient);
      assert !this.data.get(residualIndex);
      this.data.set(residualIndex);
    }
    
    private void unassign(int item, int ingredient) {
      int residualIndex = getResidualIndex(item, ingredient);
      assert this.data.get(residualIndex);
      this.data.clear(residualIndex);
    }
    
    private int getResidualIndex(int item, int ingredient) {
      assert item >= 0 && item < this.itemCount;
      assert ingredient >= 0 && ingredient < this.ingredientCount;
      return residualOffset() + item * this.ingredientCount + ingredient;
    }
    
    private void visitIngredient(int item) {
      this.data.set(getVisitedIngredientIndex(item));
    }
    
    private boolean hasVisitedIngredient(int ingredient) {
      return this.data.get(getVisitedIngredientIndex(ingredient));
    }
    
    private int getVisitedIngredientIndex(int ingredient) {
      assert ingredient >= 0 && ingredient < this.ingredientCount;
      return visitedIngredientOffset() + ingredient;
    }
    
    private void visitItem(int item) {
      this.data.set(getVisitiedItemIndex(item));
    }
    
    private boolean hasVisitedItem(int item) {
      return this.data.get(getVisitiedItemIndex(item));
    }
    
    private int getVisitiedItemIndex(int item) {
      assert item >= 0 && item < this.itemCount;
      return visitedItemOffset() + item;
    }
    
    private void clearAllVisited() {
      clearRange(visitedIngredientOffset(), visitedIngredientCount());
      clearRange(visitedItemOffset(), visitedItemCount());
    }
    
    private void clearRange(int offset, int count) {
      this.data.clear(offset, offset + count);
    }
    
    public int tryPickAll(int maxSize, StackedContents.Output<T> output) {
      int mid;
      int min = 0;
      int max = Math.min(maxSize, StackedContents.this.getResultUpperBound(this.ingredients)) + 1;
      while (true) {
        mid = (min + max) / 2;
        if (tryPick(mid, null)) {
          if (max - min <= 1)
            break; 
          min = mid;
          continue;
        } 
        max = mid;
      } 
      if (mid > 0)
        tryPick(mid, output); 
      return mid;
    }
  }
  
  @FunctionalInterface
  public static interface Output<T> {
    void accept(T param1T);
  }
  
  @FunctionalInterface
  public static interface IngredientInfo<T> {
    boolean acceptsItem(T param1T);
  }
}
