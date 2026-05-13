package net.minecraft.locale;

import com.google.common.collect.ImmutableList;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.StringDecomposer;
import org.slf4j.Logger;

public abstract class Language {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private static final Gson GSON = new Gson();
  
  private static final Pattern UNSUPPORTED_FORMAT_PATTERN = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");
  
  public static final String DEFAULT = "en_us";
  
  public static final Language DEFAULT_INSTANCE = loadDefault();
  
  private static volatile Language instance = DEFAULT_INSTANCE;
  
  private static Language loadDefault() {
    DeprecatedTranslationsInfo deprecatedInfo = DeprecatedTranslationsInfo.loadFromDefaultResource();
    Map<String, String> loadedData = new HashMap<>();
    Objects.requireNonNull(loadedData);
    BiConsumer<String, String> output = loadedData::put;
    parseTranslations(output, "/assets/minecraft/lang/en_us.json");
    deprecatedInfo.applyToMap(loadedData);
    final Map<String, String> storage = Map.copyOf(loadedData);
    return new Language() {
        public String getOrDefault(String elementId, String defaultValue) {
          return (String)storage.getOrDefault(elementId, defaultValue);
        }
        
        public boolean has(String elementId) {
          return storage.containsKey(elementId);
        }
        
        public boolean isDefaultRightToLeft() {
          return false;
        }
        
        public FormattedCharSequence getVisualOrder(FormattedText logicalOrderText) {
          return output -> logicalOrderText.visit((style, contents) -> 
              StringDecomposer.iterateFormatted(contents, style, output) ? Optional.empty() : FormattedText.STOP_ITERATION, Style.EMPTY)
            .isPresent();
        }
      };
  }
  
  private static void parseTranslations(BiConsumer<String, String> output, String path) {
    try (InputStream stream = Language.class.getResourceAsStream(path)) {
      loadFromJson(stream, output);
    } catch (IOException|com.google.gson.JsonParseException e) {
      LOGGER.error("Couldn't read strings from {}", path, e);
    } 
  }
  
  public static void loadFromJson(InputStream stream, BiConsumer<String, String> output) {
    JsonObject entries = (JsonObject)GSON.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), JsonObject.class);
    for (Map.Entry<String, JsonElement> entry : (Iterable<Map.Entry<String, JsonElement>>)entries.entrySet()) {
      String text = UNSUPPORTED_FORMAT_PATTERN.matcher(GsonHelper.convertToString(entry.getValue(), entry.getKey())).replaceAll("%$1s");
      output.accept(entry.getKey(), text);
    } 
  }
  
  public static Language getInstance() {
    return instance;
  }
  
  public static void inject(Language language) {
    instance = language;
  }
  
  public String getOrDefault(String elementId) {
    return getOrDefault(elementId, elementId);
  }
  
  public abstract String getOrDefault(String paramString1, String paramString2);
  
  public abstract boolean has(String paramString);
  
  public abstract boolean isDefaultRightToLeft();
  
  public abstract FormattedCharSequence getVisualOrder(FormattedText paramFormattedText);
  
  public List<FormattedCharSequence> getVisualOrder(List<FormattedText> lines) {
    return (List<FormattedCharSequence>)lines.stream().map(this::getVisualOrder).collect(ImmutableList.toImmutableList());
  }
}
