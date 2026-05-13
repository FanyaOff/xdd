package net.minecraft.client.searchtree;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;

@FunctionalInterface
public interface SearchTree<T> {
  static <T> SearchTree<T> empty() {
    return text -> List.of();
  }
  
  static <T> SearchTree<T> plainText(List<T> elements, Function<T, Stream<String>> idGetter) {
    if (elements.isEmpty())
      return empty(); 
    SuffixArray<T> tree = new SuffixArray<>();
    for (T element : (Iterable<T>)elements)
      idGetter.apply(element).forEach(elementId -> tree.add(element, elementId.toLowerCase(Locale.ROOT))); 
    tree.generate();
    Objects.requireNonNull(tree);
    return tree::search;
  }
  
  List<T> search(String paramString);
}
