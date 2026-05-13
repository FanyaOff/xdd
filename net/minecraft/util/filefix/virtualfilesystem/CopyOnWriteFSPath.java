package net.minecraft.util.filefix.virtualfilesystem;

import java.io.IOException;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.Objects;
import net.minecraft.util.filefix.virtualfilesystem.exception.CowFSIllegalArgumentException;
import net.minecraft.util.filefix.virtualfilesystem.exception.CowFSNoSuchFileException;

public class CopyOnWriteFSPath implements Path {
  private final Path path;
  
  private final CopyOnWriteFileSystem fs;
  
  private final boolean isAbsolute;
  
  private CopyOnWriteFSPath(Path path, CopyOnWriteFileSystem fs, boolean isAbsolute) {
    this.path = path;
    this.fs = fs;
    this.isAbsolute = isAbsolute;
  }
  
  protected static CopyOnWriteFSPath of(CopyOnWriteFileSystem fs, String first, String... more) {
    boolean isAbsolute = false;
    while (first.startsWith("/")) {
      isAbsolute = true;
      first = first.substring(1);
    } 
    return new CopyOnWriteFSPath(fs.backingFileSystem().getPath(first, more), fs, isAbsolute);
  }
  
  public CopyOnWriteFileSystem getFileSystem() {
    return this.fs;
  }
  
  public boolean isAbsolute() {
    return this.isAbsolute;
  }
  
  public Path getRoot() {
    if (isAbsolute())
      return this.fs.rootPath(); 
    return null;
  }
  
  public CopyOnWriteFSPath getFileName() {
    if (isRoot())
      return null; 
    return new CopyOnWriteFSPath(this.path.getFileName(), this.fs, false);
  }
  
  public CopyOnWriteFSPath getParent() {
    if (isRoot())
      return null; 
    Path parent = this.path.getParent();
    if (parent == null) {
      if (isAbsolute())
        return this.fs.rootPath(); 
      return null;
    } 
    return new CopyOnWriteFSPath(parent, this.fs, isAbsolute());
  }
  
  public int getNameCount() {
    return (this.path.toString().isEmpty() && this.isAbsolute) ? 0 : this.path.getNameCount();
  }
  
  public Path getName(int index) {
    if (isRoot())
      throw new IllegalArgumentException(); 
    return new CopyOnWriteFSPath(this.path.getName(index), this.fs, false);
  }
  
  public Path subpath(int beginIndex, int endIndex) {
    return new CopyOnWriteFSPath(this.path.subpath(beginIndex, endIndex), this.fs, false);
  }
  
  public boolean startsWith(Path other) {
    CopyOnWriteFSPath otherCow = asCow(other);
    if (isAbsolute() != otherCow.isAbsolute())
      return false; 
    return this.path.startsWith(otherCow.path);
  }
  
  public boolean endsWith(Path other) {
    CopyOnWriteFSPath otherCow = asCow(other);
    if (otherCow.isAbsolute()) {
      if (isAbsolute())
        return equals(otherCow); 
      return false;
    } 
    return this.path.endsWith(otherCow.path);
  }
  
  public CopyOnWriteFSPath normalize() {
    Path normalize = this.path.normalize();
    if (isAbsolute() && (normalize.startsWith(".") || normalize.startsWith("..")))
      return this.fs.rootPath(); 
    return new CopyOnWriteFSPath(normalize, this.fs, isAbsolute());
  }
  
  public CopyOnWriteFSPath resolve(Path other) {
    CopyOnWriteFSPath otherCow = asCow(other);
    if (other.isAbsolute())
      return otherCow; 
    Path result = this.path.resolve(otherCow.path);
    return new CopyOnWriteFSPath(result, this.fs, isAbsolute());
  }
  
  public CopyOnWriteFSPath resolve(String other) {
    return resolve(getFileSystem().getPath(other, new String[0]));
  }
  
  public CopyOnWriteFSPath resolve(String first, String... more) {
    CopyOnWriteFSPath result = resolve(first);
    for (String s : more)
      result = result.resolve(s); 
    return result;
  }
  
  public CopyOnWriteFSPath relativize(Path other) {
    CopyOnWriteFSPath otherCow = asCow(other);
    if (isAbsolute() != otherCow.isAbsolute())
      throw new IllegalArgumentException("'other' is different type of Path"); 
    Path result = this.path.relativize(otherCow.path);
    return new CopyOnWriteFSPath(result, this.fs, false);
  }
  
  public URI toUri() {
    throw new UnsupportedOperationException();
  }
  
  public CopyOnWriteFSPath toAbsolutePath() {
    if (isAbsolute())
      return this; 
    return new CopyOnWriteFSPath(this.path, this.fs, true);
  }
  
  public CopyOnWriteFSPath toRealPath(LinkOption... options) throws CowFSNoSuchFileException {
    return this.fs.provider().getRealPath(this);
  }
  
  public WatchKey register(WatchService watcher, WatchEvent.Kind<?>[] events, WatchEvent.Modifier... modifiers) throws IOException {
    throw new UnsupportedOperationException();
  }
  
  public int compareTo(Path other) {
    CopyOnWriteFSPath otherCow = asCow(other);
    return toString().compareTo(otherCow.toString());
  }
  
  public String toString() {
    return isAbsolute() ? ("/" + String.valueOf(this.path)) : this.path.toString();
  }
  
  public boolean equals(Object o) {
    if (o == null || getClass() != o.getClass())
      return false; 
    CopyOnWriteFSPath paths = (CopyOnWriteFSPath)o;
    return (this.isAbsolute == paths.isAbsolute && Objects.equals(this.path, paths.path) && Objects.equals(this.fs, paths.fs));
  }
  
  public int hashCode() {
    return Objects.hash(this.path, this.fs, this.isAbsolute);
  }
  
  protected boolean isRoot() {
    return (getNameCount() == 0);
  }
  
  protected static CopyOnWriteFSPath asCow(Path other) {
    if (other instanceof CopyOnWriteFSPath) {
      CopyOnWriteFSPath copyOnWriteFSPath = (CopyOnWriteFSPath)other;
      return copyOnWriteFSPath;
    } 
    throw new CowFSIllegalArgumentException("Other path is of mismatching file system");
  }
}
