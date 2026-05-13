package net.minecraft.server.packs.linkfs;

import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableList;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.FileSystem;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.ProviderMismatchException;
import java.nio.file.ReadOnlyFileSystemException;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.nio.file.attribute.BasicFileAttributeView;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.minecraft.util.DummyFileAttributes;

class LinkFSPath implements Path {
  private static final Comparator<LinkFSPath> PATH_COMPARATOR = Comparator.comparing(LinkFSPath::pathToString);
  
  private final String name;
  
  private final LinkFileSystem fileSystem;
  
  private final LinkFSPath parent;
  
  private List<String> pathToRoot;
  
  private String pathString;
  
  private final PathContents pathContents;
  
  public LinkFSPath(LinkFileSystem fileSystem, String name, LinkFSPath parent, PathContents pathContents) {
    this.fileSystem = fileSystem;
    this.name = name;
    this.parent = parent;
    this.pathContents = pathContents;
  }
  
  private LinkFSPath createRelativePath(LinkFSPath parent, String name) {
    return new LinkFSPath(this.fileSystem, name, parent, PathContents.RELATIVE);
  }
  
  public LinkFileSystem getFileSystem() {
    return this.fileSystem;
  }
  
  public boolean isAbsolute() {
    return (this.pathContents != PathContents.RELATIVE);
  }
  
  public File toFile() {
    PathContents pathContents = this.pathContents;
    if (pathContents instanceof PathContents.FileContents) {
      PathContents.FileContents file = (PathContents.FileContents)pathContents;
      return file.contents().toFile();
    } 
    throw new UnsupportedOperationException("Path " + pathToString() + " does not represent file");
  }
  
  public LinkFSPath getRoot() {
    if (isAbsolute())
      return this.fileSystem.rootPath(); 
    return null;
  }
  
  public LinkFSPath getFileName() {
    return createRelativePath(null, this.name);
  }
  
  public LinkFSPath getParent() {
    return this.parent;
  }
  
  public int getNameCount() {
    return pathToRoot().size();
  }
  
  private List<String> pathToRoot() {
    if (this.name.isEmpty())
      return List.of(); 
    if (this.pathToRoot == null) {
      ImmutableList.Builder<String> result = ImmutableList.builder();
      if (this.parent != null)
        result.addAll(this.parent.pathToRoot()); 
      result.add(this.name);
      this.pathToRoot = (List<String>)result.build();
    } 
    return this.pathToRoot;
  }
  
  public LinkFSPath getName(int index) {
    List<String> names = pathToRoot();
    if (index < 0 || index >= names.size())
      throw new IllegalArgumentException("Invalid index: " + index); 
    return createRelativePath(null, names.get(index));
  }
  
  public LinkFSPath subpath(int beginIndex, int endIndex) {
    List<String> names = pathToRoot();
    if (beginIndex < 0 || endIndex > names.size() || beginIndex >= endIndex)
      throw new IllegalArgumentException(); 
    LinkFSPath current = null;
    for (int i = beginIndex; i < endIndex; i++)
      current = createRelativePath(current, names.get(i)); 
    return current;
  }
  
  public boolean startsWith(Path other) {
    if (other.isAbsolute() != isAbsolute())
      return false; 
    if (other instanceof LinkFSPath) {
      LinkFSPath otherLink = (LinkFSPath)other;
      if (otherLink.fileSystem != this.fileSystem)
        return false; 
      List<String> thisNames = pathToRoot();
      List<String> otherNames = otherLink.pathToRoot();
      int otherSize = otherNames.size();
      if (otherSize > thisNames.size())
        return false; 
      for (int i = 0; i < otherSize; i++) {
        if (!otherNames.get(i).equals(thisNames.get(i)))
          return false; 
      } 
      return true;
    } 
    return false;
  }
  
  public boolean endsWith(Path other) {
    if (other.isAbsolute() && !isAbsolute())
      return false; 
    if (other instanceof LinkFSPath) {
      LinkFSPath otherLink = (LinkFSPath)other;
      if (otherLink.fileSystem != this.fileSystem)
        return false; 
      List<String> thisNames = pathToRoot();
      List<String> otherNames = otherLink.pathToRoot();
      int otherSize = otherNames.size();
      int delta = thisNames.size() - otherSize;
      if (delta < 0)
        return false; 
      for (int i = otherSize - 1; i >= 0; i--) {
        if (!otherNames.get(i).equals(thisNames.get(delta + i)))
          return false; 
      } 
      return true;
    } 
    return false;
  }
  
  public LinkFSPath normalize() {
    return this;
  }
  
  public LinkFSPath resolve(Path other) {
    LinkFSPath otherLink = toLinkPath(other);
    if (other.isAbsolute())
      return otherLink; 
    return resolve(otherLink.pathToRoot());
  }
  
  private LinkFSPath resolve(List<String> names) {
    LinkFSPath current = this;
    for (String name : names)
      current = current.resolveName(name); 
    return current;
  }
  
  LinkFSPath resolveName(String name) {
    if (isRelativeOrMissing(this.pathContents))
      return new LinkFSPath(this.fileSystem, name, this, this.pathContents); 
    PathContents pathContents = this.pathContents;
    if (pathContents instanceof PathContents.DirectoryContents) {
      PathContents.DirectoryContents directory = (PathContents.DirectoryContents)pathContents;
      LinkFSPath child = directory.children().get(name);
      return (child != null) ? child : new LinkFSPath(this.fileSystem, name, this, PathContents.MISSING);
    } 
    if (this.pathContents instanceof PathContents.FileContents)
      return new LinkFSPath(this.fileSystem, name, this, PathContents.MISSING); 
    throw new AssertionError("All content types should be already handled");
  }
  
  private static boolean isRelativeOrMissing(PathContents contents) {
    return (contents == PathContents.MISSING || contents == PathContents.RELATIVE);
  }
  
  public LinkFSPath relativize(Path other) {
    LinkFSPath otherLink = toLinkPath(other);
    if (isAbsolute() != otherLink.isAbsolute())
      throw new IllegalArgumentException("absolute mismatch"); 
    List<String> thisNames = pathToRoot();
    List<String> otherNames = otherLink.pathToRoot();
    if (thisNames.size() >= otherNames.size())
      throw new IllegalArgumentException(); 
    for (int i = 0; i < thisNames.size(); i++) {
      if (!thisNames.get(i).equals(otherNames.get(i)))
        throw new IllegalArgumentException(); 
    } 
    return otherLink.subpath(thisNames.size(), otherNames.size());
  }
  
  public URI toUri() {
    try {
      return new URI("x-mc-link", this.fileSystem.store().name(), pathToString(), null);
    } catch (URISyntaxException e) {
      throw new AssertionError("Failed to create URI", e);
    } 
  }
  
  public LinkFSPath toAbsolutePath() {
    if (isAbsolute())
      return this; 
    return this.fileSystem.rootPath().resolve(this);
  }
  
  public LinkFSPath toRealPath(LinkOption... options) {
    return toAbsolutePath();
  }
  
  public WatchKey register(WatchService watcher, WatchEvent.Kind<?>[] events, WatchEvent.Modifier... modifiers) {
    throw new UnsupportedOperationException();
  }
  
  public int compareTo(Path other) {
    LinkFSPath otherPath = toLinkPath(other);
    return PATH_COMPARATOR.compare(this, otherPath);
  }
  
  public boolean equals(Object other) {
    if (other == this)
      return true; 
    if (other instanceof LinkFSPath) {
      LinkFSPath that = (LinkFSPath)other;
      if (this.fileSystem != that.fileSystem)
        return false; 
      boolean hasRealContents = hasRealContents();
      if (hasRealContents != that.hasRealContents())
        return false; 
      if (hasRealContents)
        return (this.pathContents == that.pathContents); 
      return (Objects.equals(this.parent, that.parent) && Objects.equals(this.name, that.name));
    } 
    return false;
  }
  
  private boolean hasRealContents() {
    return !isRelativeOrMissing(this.pathContents);
  }
  
  public int hashCode() {
    return hasRealContents() ? this.pathContents.hashCode() : this.name.hashCode();
  }
  
  public String toString() {
    return pathToString();
  }
  
  private String pathToString() {
    if (this.pathString == null) {
      StringBuilder builder = new StringBuilder();
      if (isAbsolute())
        builder.append("/"); 
      Joiner.on("/").appendTo(builder, pathToRoot());
      this.pathString = builder.toString();
    } 
    return this.pathString;
  }
  
  private LinkFSPath toLinkPath(Path path) {
    if (path == null)
      throw new NullPointerException(); 
    if (path instanceof LinkFSPath) {
      LinkFSPath p = (LinkFSPath)path;
      if (p.fileSystem == this.fileSystem)
        return p; 
    } 
    throw new ProviderMismatchException();
  }
  
  public boolean exists() {
    return hasRealContents();
  }
  
  public Path getTargetPath() {
    PathContents pathContents = this.pathContents;
    PathContents.FileContents file = (PathContents.FileContents)pathContents;
    return (pathContents instanceof PathContents.FileContents) ? file.contents() : null;
  }
  
  public PathContents.DirectoryContents getDirectoryContents() {
    PathContents pathContents = this.pathContents;
    PathContents.DirectoryContents dir = (PathContents.DirectoryContents)pathContents;
    return (pathContents instanceof PathContents.DirectoryContents) ? dir : null;
  }
  
  public BasicFileAttributeView getBasicAttributeView() {
    return new BasicFileAttributeView() {
        public String name() {
          return "basic";
        }
        
        public BasicFileAttributes readAttributes() throws IOException {
          return LinkFSPath.this.getBasicAttributes();
        }
        
        public void setTimes(FileTime lastModifiedTime, FileTime lastAccessTime, FileTime createTime) {
          throw new ReadOnlyFileSystemException();
        }
      };
  }
  
  public BasicFileAttributes getBasicAttributes() throws IOException {
    if (this.pathContents instanceof PathContents.DirectoryContents)
      return DummyFileAttributes.DIRECTORY; 
    if (this.pathContents instanceof PathContents.FileContents)
      return DummyFileAttributes.FILE; 
    throw new NoSuchFileException(pathToString());
  }
}
