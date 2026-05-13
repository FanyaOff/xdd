package net.minecraft.server.commands.data;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Iterables;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.CompoundTagArgument;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.commands.arguments.NbtTagArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class DataCommands {
  private static final SimpleCommandExceptionType ERROR_MERGE_UNCHANGED = new SimpleCommandExceptionType(Component.translatable("commands.data.merge.failed"));
  
  private static final DynamicCommandExceptionType ERROR_GET_NOT_NUMBER = new DynamicCommandExceptionType(path -> Component.translatableEscape("commands.data.get.invalid", new Object[] { path }));
  
  private static final DynamicCommandExceptionType ERROR_GET_NON_EXISTENT = new DynamicCommandExceptionType(path -> Component.translatableEscape("commands.data.get.unknown", new Object[] { path }));
  
  private static final SimpleCommandExceptionType ERROR_MULTIPLE_TAGS = new SimpleCommandExceptionType(Component.translatable("commands.data.get.multiple"));
  
  private static final DynamicCommandExceptionType ERROR_EXPECTED_OBJECT = new DynamicCommandExceptionType(node -> Component.translatableEscape("commands.data.modify.expected_object", new Object[] { node }));
  
  private static final DynamicCommandExceptionType ERROR_EXPECTED_VALUE = new DynamicCommandExceptionType(node -> Component.translatableEscape("commands.data.modify.expected_value", new Object[] { node }));
  
  private static final Dynamic2CommandExceptionType ERROR_INVALID_SUBSTRING = new Dynamic2CommandExceptionType((start, end) -> Component.translatableEscape("commands.data.modify.invalid_substring", new Object[] { start, end }));
  
  public static final List<Function<String, DataProvider>> ALL_PROVIDERS = (List<Function<String, DataProvider>>)ImmutableList.of(EntityDataAccessor.PROVIDER, BlockDataAccessor.PROVIDER, StorageDataAccessor.PROVIDER);
  
  public static final List<DataProvider> TARGET_PROVIDERS = (List<DataProvider>)ALL_PROVIDERS.stream().map(f -> f.apply("target")).collect(ImmutableList.toImmutableList());
  
  public static final List<DataProvider> SOURCE_PROVIDERS = (List<DataProvider>)ALL_PROVIDERS.stream().map(f -> f.apply("source")).collect(ImmutableList.toImmutableList());
  
  public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
    LiteralArgumentBuilder<CommandSourceStack> root = (LiteralArgumentBuilder<CommandSourceStack>)Commands.literal("data").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
    for (DataProvider targetProvider : TARGET_PROVIDERS) {
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)
        root.then(
          targetProvider.wrap((ArgumentBuilder)Commands.literal("merge"), p -> 
            p.then(
              Commands.argument("nbt", CompoundTagArgument.compoundTag())
              .executes(c -> mergeData((CommandSourceStack)c.getSource(), targetProvider.access(c), CompoundTagArgument.getCompoundTag(c, "nbt")))))))


        
        .then(
          targetProvider.wrap((ArgumentBuilder)Commands.literal("get"), p -> 
            p.executes(c -> getData((CommandSourceStack)c.getSource(), targetProvider.access(c)))
            .then((
              (RequiredArgumentBuilder)Commands.argument("path", NbtPathArgument.nbtPath())
              .executes(c -> getData((CommandSourceStack)c.getSource(), targetProvider.access(c), NbtPathArgument.getPath(c, "path"))))
              .then(
                Commands.argument("scale", DoubleArgumentType.doubleArg())
                .executes(c -> getNumeric((CommandSourceStack)c.getSource(), targetProvider.access(c), NbtPathArgument.getPath(c, "path"), DoubleArgumentType.getDouble(c, "scale"))))))))



        
        .then(
          targetProvider.wrap((ArgumentBuilder)Commands.literal("remove"), p -> 
            p.then(
              Commands.argument("path", NbtPathArgument.nbtPath())
              .executes(c -> removeData((CommandSourceStack)c.getSource(), targetProvider.access(c), NbtPathArgument.getPath(c, "path")))))))


        
        .then(
          decorateModification((parent, rest) -> 
            
            parent.then(
              Commands.literal("insert")
              .then(
                Commands.argument("index", IntegerArgumentType.integer())
                .then(
                  rest.create((context, target, targetPath, source) -> 
                    targetPath.insert(IntegerArgumentType.getInteger(context, "index"), target, source)))))



            
            .then(
              Commands.literal("prepend")
              .then(
                rest.create((context, target, targetPath, source) -> targetPath.insert(0, target, source))))

            
            .then(
              Commands.literal("append")
              .then(
                rest.create((context, target, targetPath, source) -> targetPath.insert(-1, target, source))))

            
            .then(
              Commands.literal("set")
              .then(
                rest.create((context, target, targetPath, source) -> targetPath.set(target, (Tag)Iterables.getLast(source)))))

            
            .then(
              Commands.literal("merge")
              .then(
                rest.create((context, target, targetPath, source) -> {
                    CompoundTag combinedSources = new CompoundTag();
                    for (Tag sourceTag : (Iterable<Tag>)source) {
                      if (NbtPathArgument.NbtPath.isTooDeep(sourceTag, 0))
                        throw NbtPathArgument.ERROR_DATA_TOO_DEEP.create(); 
                      if (sourceTag instanceof CompoundTag) {
                        CompoundTag tag = (CompoundTag)sourceTag;
                        combinedSources.merge(tag);
                        continue;
                      } 
                      throw ERROR_EXPECTED_OBJECT.create(sourceTag);
                    } 
                    Collection<Tag> targets = targetPath.getOrCreate(target, CompoundTag::new);
                    int changedCount = 0;
                    for (Tag targetTag : targets) {
                      CompoundTag targetObject;
                      if (targetTag instanceof CompoundTag) {
                        targetObject = (CompoundTag)targetTag;
                      } else {
                        throw ERROR_EXPECTED_OBJECT.create(targetTag);
                      } 
                      CompoundTag originalTarget = targetObject.copy();
                      targetObject.merge(combinedSources);
                      changedCount += originalTarget.equals(targetObject) ? 0 : 1;
                    } 
                    return changedCount;
                  })))));
    } 
    dispatcher.register(root);
  }
  
  private static String getAsText(Tag tag) throws CommandSyntaxException {
    assert false : "Decompilation failed at line #180 -> offsets [0, 88]";
    assert false : "Decompilation failed at line #181 -> offsets [44]";
    assert false : "Decompilation failed at line #182 -> offsets [64, 89]";
    assert false : "Decompilation failed at line #183 -> offsets [80]";
  }
  
  private static List<Tag> stringifyTagList(List<Tag> source, StringProcessor stringProcessor) throws CommandSyntaxException {
    List<Tag> result = new ArrayList<>(source.size());
    for (Tag tag : source) {
      String text = getAsText(tag);
      result.add(StringTag.valueOf(stringProcessor.process(text)));
    } 
    return result;
  }
  
  private static ArgumentBuilder<CommandSourceStack, ?> decorateModification(BiConsumer<ArgumentBuilder<CommandSourceStack, ?>, DataManipulatorDecorator> nodeSupplier) {
    LiteralArgumentBuilder<CommandSourceStack> modify = Commands.literal("modify");
    for (DataProvider targetProvider : TARGET_PROVIDERS) {
      targetProvider.wrap((ArgumentBuilder)modify, t -> {
            RequiredArgumentBuilder<CommandSourceStack, ?> requiredArgumentBuilder = Commands.argument("targetPath", NbtPathArgument.nbtPath());
            for (DataProvider sourceProvider : SOURCE_PROVIDERS) {
              nodeSupplier.accept(requiredArgumentBuilder, manipulator -> sourceProvider.wrap((ArgumentBuilder)Commands.literal("from"), s -> 
                    s.executes(c -> manipulateData(c, targetProvider, manipulator, getSingletonSource(c, sourceProvider)))
                    .then(
                      Commands.argument("sourcePath", NbtPathArgument.nbtPath())
                      .executes(c -> manipulateData(c, targetProvider, manipulator, resolveSourcePath(c, sourceProvider))))));
              nodeSupplier.accept(requiredArgumentBuilder, manipulator -> sourceProvider.wrap((ArgumentBuilder)Commands.literal("string"), s -> 
                    s.executes(c -> manipulateData(c, targetProvider, manipulator, stringifyTagList(getSingletonSource(c, sourceProvider), str -> str)))
                    .then((
                      (RequiredArgumentBuilder)Commands.argument("sourcePath", NbtPathArgument.nbtPath())
                      .executes(c -> manipulateData(c, targetProvider, manipulator, stringifyTagList(resolveSourcePath(c, sourceProvider), str -> str)))).then((
                        (RequiredArgumentBuilder)Commands.argument("start", IntegerArgumentType.integer())
                        .executes(c -> manipulateData(c, targetProvider, manipulator, stringifyTagList(resolveSourcePath(c, sourceProvider), str -> substring(str, IntegerArgumentType.getInteger(c, "start"))))))
                        .then(
                          Commands.argument("end", IntegerArgumentType.integer())
                          .executes(c -> manipulateData(c, targetProvider, manipulator, stringifyTagList(resolveSourcePath(c, sourceProvider), str -> substring(str, IntegerArgumentType.getInteger(c, "start"), IntegerArgumentType.getInteger(c, "end"))))))))));
            } 
            nodeSupplier.accept(requiredArgumentBuilder, manipulator -> 
                Commands.literal("value")
                .then(
                  Commands.argument("value", NbtTagArgument.nbtTag())
                  .executes(c -> {
                      List<Tag> source = Collections.singletonList(NbtTagArgument.getNbtTag(c, "value"));
                      return manipulateData(c, targetProvider, manipulator, source);
                    })));
            return t.then((ArgumentBuilder)requiredArgumentBuilder);
          });
    } 
    return (ArgumentBuilder)modify;
  }
  
  private static String validatedSubstring(String input, int start, int end) throws CommandSyntaxException {
    if (start < 0 || end > input.length() || start > end)
      throw ERROR_INVALID_SUBSTRING.create(Integer.valueOf(start), Integer.valueOf(end)); 
    return input.substring(start, end);
  }
  
  private static String substring(String input, int start, int end) throws CommandSyntaxException {
    int length = input.length();
    int absoluteStart = getOffset(start, length);
    int absoluteEnd = getOffset(end, length);
    return validatedSubstring(input, absoluteStart, absoluteEnd);
  }
  
  private static String substring(String input, int start) throws CommandSyntaxException {
    int length = input.length();
    return validatedSubstring(input, getOffset(start, length), length);
  }
  
  private static int getOffset(int index, int length) {
    return (index >= 0) ? index : (length + index);
  }
  
  private static List<Tag> getSingletonSource(CommandContext<CommandSourceStack> context, DataProvider sourceProvider) throws CommandSyntaxException {
    DataAccessor source = sourceProvider.access(context);
    return Collections.singletonList(source.getData());
  }
  
  private static List<Tag> resolveSourcePath(CommandContext<CommandSourceStack> context, DataProvider sourceProvider) throws CommandSyntaxException {
    DataAccessor source = sourceProvider.access(context);
    NbtPathArgument.NbtPath sourcePath = NbtPathArgument.getPath(context, "sourcePath");
    return sourcePath.get(source.getData());
  }
  
  private static int manipulateData(CommandContext<CommandSourceStack> context, DataProvider targetProvider, DataManipulator manipulator, List<Tag> source) throws CommandSyntaxException {
    DataAccessor target = targetProvider.access(context);
    NbtPathArgument.NbtPath targetPath = NbtPathArgument.getPath(context, "targetPath");
    CompoundTag targetData = target.getData();
    int result = manipulator.modify(context, targetData, targetPath, source);
    if (result == 0)
      throw ERROR_MERGE_UNCHANGED.create(); 
    target.setData(targetData);
    ((CommandSourceStack)context.getSource()).sendSuccess(() -> target.getModifiedSuccess(), true);
    return result;
  }
  
  private static int removeData(CommandSourceStack source, DataAccessor accessor, NbtPathArgument.NbtPath path) throws CommandSyntaxException {
    CompoundTag result = accessor.getData();
    int count = path.remove(result);
    if (count == 0)
      throw ERROR_MERGE_UNCHANGED.create(); 
    accessor.setData(result);
    source.sendSuccess(() -> accessor.getModifiedSuccess(), true);
    return count;
  }
  
  public static Tag getSingleTag(NbtPathArgument.NbtPath path, DataAccessor accessor) throws CommandSyntaxException {
    Collection<Tag> tags = path.get(accessor.getData());
    Iterator<Tag> iterator = tags.iterator();
    Tag result = iterator.next();
    if (iterator.hasNext())
      throw ERROR_MULTIPLE_TAGS.create(); 
    return result;
  }
  
  private static int getData(CommandSourceStack source, DataAccessor accessor, NbtPathArgument.NbtPath path) throws CommandSyntaxException {
    assert false : "Decompilation failed at line #330 -> offsets [0]";
    assert false : "Decompilation failed at line #331 -> offsets [6]";
    assert false : "Decompilation failed at line #332 -> offsets [70]";
    assert false : "Decompilation failed at line #333 -> offsets [90]";
    assert false : "Decompilation failed at line #334 -> offsets [107]";
    assert false : "Decompilation failed at line #335 -> offsets [122]";
    assert false : "Decompilation failed at line #336 -> offsets [148, 183]";
    assert false : "Decompilation failed at line #337 -> offsets [166]";
    assert false : "Decompilation failed at line #338 -> offsets [168]";
    assert false : "Decompilation failed at line #339 -> offsets [180]";
  }
  
  private static int getNumeric(CommandSourceStack source, DataAccessor accessor, NbtPathArgument.NbtPath path, double scale) throws CommandSyntaxException {
    NumericTag numericTag;
    Tag tag = getSingleTag(path, accessor);
    if (tag instanceof NumericTag) {
      numericTag = (NumericTag)tag;
    } else {
      throw ERROR_GET_NOT_NUMBER.create(path.toString());
    } 
    int result = Mth.floor(numericTag.doubleValue() * scale);
    source.sendSuccess(() -> accessor.getPrintSuccess(path, scale, result), false);
    return result;
  }
  
  private static int getData(CommandSourceStack source, DataAccessor accessor) throws CommandSyntaxException {
    CompoundTag data = accessor.getData();
    source.sendSuccess(() -> accessor.getPrintSuccess(data), false);
    return 1;
  }
  
  private static int mergeData(CommandSourceStack source, DataAccessor accessor, CompoundTag nbt) throws CommandSyntaxException {
    CompoundTag old = accessor.getData();
    if (NbtPathArgument.NbtPath.isTooDeep(nbt, 0))
      throw NbtPathArgument.ERROR_DATA_TOO_DEEP.create(); 
    CompoundTag result = old.copy().merge(nbt);
    if (old.equals(result))
      throw ERROR_MERGE_UNCHANGED.create(); 
    accessor.setData(result);
    source.sendSuccess(() -> accessor.getModifiedSuccess(), true);
    return 1;
  }
  
  public static interface DataProvider {
    DataAccessor access(CommandContext<CommandSourceStack> param1CommandContext) throws CommandSyntaxException;
    
    ArgumentBuilder<CommandSourceStack, ?> wrap(ArgumentBuilder<CommandSourceStack, ?> param1ArgumentBuilder, Function<ArgumentBuilder<CommandSourceStack, ?>, ArgumentBuilder<CommandSourceStack, ?>> param1Function);
  }
  
  @FunctionalInterface
  private static interface StringProcessor {
    String process(String param1String) throws CommandSyntaxException;
  }
  
  @FunctionalInterface
  private static interface DataManipulator {
    int modify(CommandContext<CommandSourceStack> param1CommandContext, CompoundTag param1CompoundTag, NbtPathArgument.NbtPath param1NbtPath, List<Tag> param1List) throws CommandSyntaxException;
  }
  
  @FunctionalInterface
  private static interface DataManipulatorDecorator {
    ArgumentBuilder<CommandSourceStack, ?> create(DataCommands.DataManipulator param1DataManipulator);
  }
}
