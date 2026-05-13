package net.minecraft.client.searchtree;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;

public interface IdentifierSearchTree<T> {
  static <T> IdentifierSearchTree<T> empty() {
    return new IdentifierSearchTree<>() {
        public List<T> searchNamespace(String namespace) {
          return List.of();
        }
        
        public List<T> searchPath(String path) {
          return List.of();
        }
      };
  }
  
  static <T> IdentifierSearchTree<T> create(List<T> elements, Function<T, Stream<Identifier>> idGetter) {
    if (elements.isEmpty())
      return empty(); 
    final SuffixArray<T> namespaceTree = new SuffixArray<>();
    final SuffixArray<T> pathTree = new SuffixArray<>();
    for (T element : (Iterable<T>)elements) {
      idGetter.apply(element).forEach(elementId -> {
            namespaceTree.add(element, elementId.getNamespace().toLowerCase(Locale.ROOT));
            pathTree.add(element, elementId.getPath().toLowerCase(Locale.ROOT));
          });
    } 
    namespaceTree.generate();
    pathTree.generate();
    return new IdentifierSearchTree<>() {
        public List<T> searchNamespace(String namespace) {
          return namespaceTree.search(namespace);
        }
        
        public List<T> searchPath(String path) {
          return pathTree.search(path);
        }
      };
  }
  
  List<T> searchNamespace(String paramString);
  
  List<T> searchPath(String paramString);
}
