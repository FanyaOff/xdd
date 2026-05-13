package net.minecraft.commands.functions;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntLists;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import net.minecraft.commands.ExecutionCommandSource;
import net.minecraft.commands.FunctionInstantiationException;
import net.minecraft.commands.execution.UnboundEntryAction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

public class MacroFunction<T extends ExecutionCommandSource<T>> implements CommandFunction<T> {
  private static final DecimalFormat DECIMAL_FORMAT = Util.<DecimalFormat>make(new DecimalFormat("#", DecimalFormatSymbols.getInstance(Locale.ROOT)), format -> 
      format.setMaximumFractionDigits(15));
  
  private static final int MAX_CACHE_ENTRIES = 8;
  
  private final List<String> parameters;
  
  private final Object2ObjectLinkedOpenHashMap<List<String>, InstantiatedFunction<T>> cache = new Object2ObjectLinkedOpenHashMap(8, 0.25F);
  
  private final Identifier id;
  
  private final List<Entry<T>> entries;
  
  public MacroFunction(Identifier id, List<Entry<T>> entries, List<String> parameters) {
    this.id = id;
    this.entries = entries;
    this.parameters = parameters;
  }
  
  public Identifier id() {
    return this.id;
  }
  
  public InstantiatedFunction<T> instantiate(CompoundTag arguments, CommandDispatcher<T> dispatcher) throws FunctionInstantiationException {
    if (arguments == null)
      throw new FunctionInstantiationException(Component.translatable("commands.function.error.missing_arguments", new Object[] { Component.translationArg(id()) })); 
    List<String> parameterValues = new ArrayList<>(this.parameters.size());
    for (String argument : this.parameters) {
      Tag argumentValue = arguments.get(argument);
      if (argumentValue == null)
        throw new FunctionInstantiationException(Component.translatable("commands.function.error.missing_argument", new Object[] { Component.translationArg(id()), argument })); 
      parameterValues.add(stringify(argumentValue));
    } 
    InstantiatedFunction<T> cachedFunction = (InstantiatedFunction<T>)this.cache.getAndMoveToLast(parameterValues);
    if (cachedFunction != null)
      return cachedFunction; 
    if (this.cache.size() >= 8)
      this.cache.removeFirst(); 
    InstantiatedFunction<T> function = substituteAndParse(this.parameters, parameterValues, dispatcher);
    this.cache.put(parameterValues, function);
    return function;
  }
  
  private static String stringify(Tag tag) {
    assert false : "Decompilation failed at line #84 -> offsets [0, 297]";
    assert false : "Decompilation failed at line #86 -> offsets [56]";
    assert false : "Decompilation failed at line #87 -> offsets [99]";
    assert false : "Decompilation failed at line #88 -> offsets [143]";
    assert false : "Decompilation failed at line #89 -> offsets [184]";
    assert false : "Decompilation failed at line #90 -> offsets [225]";
    assert false : "Decompilation failed at line #92 -> offsets [266, 298]";
    assert false : "Decompilation failed at line #93 -> offsets [288]";
  }
  
  private static void lookupValues(List<String> values, IntList indicesToSelect, List<String> selectedValuesOutput) {
    selectedValuesOutput.clear();
    indicesToSelect.forEach(index -> selectedValuesOutput.add(values.get(index)));
  }
  
  private InstantiatedFunction<T> substituteAndParse(List<String> keys, List<String> values, CommandDispatcher<T> dispatcher) throws FunctionInstantiationException {
    List<UnboundEntryAction<T>> newEntries = new ArrayList<>(this.entries.size());
    List<String> entryArguments = new ArrayList<>(values.size());
    for (Entry<T> entry : this.entries) {
      lookupValues(values, entry.parameters(), entryArguments);
      newEntries.add(entry.instantiate(entryArguments, dispatcher, this.id));
    } 
    return new PlainTextFunction<>(id().withPath((UnaryOperator<String>)(id -> id + "/" + id)), newEntries);
  }
  
  static class PlainTextEntry<T> implements Entry<T> {
    private final UnboundEntryAction<T> compiledAction;
    
    public PlainTextEntry(UnboundEntryAction<T> compiledAction) {
      this.compiledAction = compiledAction;
    }
    
    public IntList parameters() {
      return IntLists.emptyList();
    }
    
    public UnboundEntryAction<T> instantiate(List<String> substitutions, CommandDispatcher<T> dispatcher, Identifier functionId) {
      return this.compiledAction;
    }
  }
  
  static class MacroEntry<T extends ExecutionCommandSource<T>> implements Entry<T> {
    private final StringTemplate template;
    
    private final IntList parameters;
    
    private final T compilationContext;
    
    public MacroEntry(StringTemplate template, IntList parameters, T compilationContext) {
      this.template = template;
      this.parameters = parameters;
      this.compilationContext = compilationContext;
    }
    
    public IntList parameters() {
      return this.parameters;
    }
    
    public UnboundEntryAction<T> instantiate(List<String> substitutions, CommandDispatcher<T> dispatcher, Identifier functionId) throws FunctionInstantiationException {
      String command = this.template.substitute(substitutions);
      try {
        return CommandFunction.parseCommand(dispatcher, this.compilationContext, new StringReader(command));
      } catch (CommandSyntaxException e) {
        throw new FunctionInstantiationException(Component.translatable("commands.function.error.parse", new Object[] { Component.translationArg(functionId), command, e.getMessage() }));
      } 
    }
  }
  
  static interface Entry<T> {
    IntList parameters();
    
    UnboundEntryAction<T> instantiate(List<String> param1List, CommandDispatcher<T> param1CommandDispatcher, Identifier param1Identifier) throws FunctionInstantiationException;
  }
}
