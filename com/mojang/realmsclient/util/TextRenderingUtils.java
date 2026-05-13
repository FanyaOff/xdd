package com.mojang.realmsclient.util;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Lists;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class TextRenderingUtils {
  public static class Line {
    public final List<TextRenderingUtils.LineSegment> segments;
    
    public Line(TextRenderingUtils.LineSegment... segments) {
      this(Arrays.asList(segments));
    }
    
    public Line(List<TextRenderingUtils.LineSegment> segments) {
      this.segments = segments;
    }
    
    public String toString() {
      return "Line{segments=" + String.valueOf(this.segments) + "}";
    }
    
    public boolean equals(Object o) {
      if (this == o)
        return true; 
      if (o == null || getClass() != o.getClass())
        return false; 
      Line line = (Line)o;
      return Objects.equals(this.segments, line.segments);
    }
    
    public int hashCode() {
      return Objects.hash(this.segments);
    }
  }
  
  public static class LineSegment {
    private final String fullText;
    
    private final String linkTitle;
    
    private final String linkUrl;
    
    private LineSegment(String fullText) {
      this.fullText = fullText;
      this.linkTitle = null;
      this.linkUrl = null;
    }
    
    private LineSegment(String fullText, String linkTitle, String linkUrl) {
      this.fullText = fullText;
      this.linkTitle = linkTitle;
      this.linkUrl = linkUrl;
    }
    
    public boolean equals(Object o) {
      if (this == o)
        return true; 
      if (o == null || getClass() != o.getClass())
        return false; 
      LineSegment segment = (LineSegment)o;
      return (Objects.equals(this.fullText, segment.fullText) && 
        Objects.equals(this.linkTitle, segment.linkTitle) && 
        Objects.equals(this.linkUrl, segment.linkUrl));
    }
    
    public int hashCode() {
      return Objects.hash(this.fullText, this.linkTitle, this.linkUrl);
    }
    
    public String toString() {
      return "Segment{fullText='" + this.fullText + "', linkTitle='" + this.linkTitle + "', linkUrl='" + this.linkUrl + "'}";
    }
    
    public String renderedText() {
      return isLink() ? this.linkTitle : this.fullText;
    }
    
    public boolean isLink() {
      return (this.linkTitle != null);
    }
    
    public String getLinkUrl() {
      if (!isLink())
        throw new IllegalStateException("Not a link: " + String.valueOf(this)); 
      return this.linkUrl;
    }
    
    public static LineSegment link(String linkTitle, String linkUrl) {
      return new LineSegment(null, linkTitle, linkUrl);
    }
    
    @VisibleForTesting
    protected static LineSegment text(String fullText) {
      return new LineSegment(fullText);
    }
  }
  
  @VisibleForTesting
  protected static List<String> lineBreak(String text) {
    return Arrays.asList(text.split("\\n"));
  }
  
  public static List<Line> decompose(String text, LineSegment... links) {
    return decompose(text, Arrays.asList(links));
  }
  
  private static List<Line> decompose(String text, List<LineSegment> links) {
    List<String> brokenLines = lineBreak(text);
    return insertLinks(brokenLines, links);
  }
  
  private static List<Line> insertLinks(List<String> lines, List<LineSegment> links) {
    int linkCount = 0;
    List<Line> processedLines = Lists.newArrayList();
    for (String line : lines) {
      List<LineSegment> segments = Lists.newArrayList();
      List<String> parts = split(line, "%link");
      for (String part : parts) {
        if ("%link".equals(part)) {
          segments.add(links.get(linkCount++));
          continue;
        } 
        segments.add(LineSegment.text(part));
      } 
      processedLines.add(new Line(segments));
    } 
    return processedLines;
  }
  
  public static List<String> split(String line, String delimiter) {
    if (delimiter.isEmpty())
      throw new IllegalArgumentException("Delimiter cannot be the empty string"); 
    List<String> parts = Lists.newArrayList();
    int searchStart = 0;
    int matchIndex;
    while ((matchIndex = line.indexOf(delimiter, searchStart)) != -1) {
      if (matchIndex > searchStart)
        parts.add(line.substring(searchStart, matchIndex)); 
      parts.add(delimiter);
      searchStart = matchIndex + delimiter.length();
    } 
    if (searchStart < line.length())
      parts.add(line.substring(searchStart)); 
    return parts;
  }
}
