package net.minecraft.server.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class TeleportCommand {
  private static final SimpleCommandExceptionType INVALID_POSITION = new SimpleCommandExceptionType(Component.translatable("commands.teleport.invalidPosition"));
  
  public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
    LiteralCommandNode<CommandSourceStack> teleport = dispatcher.register(
        (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("teleport")
        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
        .then(
          Commands.argument("location", Vec3Argument.vec3())
          .executes(c -> teleportToPos((CommandSourceStack)c.getSource(), Collections.singleton(((CommandSourceStack)c.getSource()).getEntityOrException()), ((CommandSourceStack)c.getSource()).getLevel(), Vec3Argument.getCoordinates(c, "location"), null, null))))
        
        .then(
          Commands.argument("destination", EntityArgument.entity())
          .executes(c -> teleportToEntity((CommandSourceStack)c.getSource(), Collections.singleton(((CommandSourceStack)c.getSource()).getEntityOrException()), EntityArgument.getEntity(c, "destination")))))
        
        .then((
          (RequiredArgumentBuilder)Commands.argument("targets", EntityArgument.entities())
          .then((
            (RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument("location", Vec3Argument.vec3())
            .executes(c -> teleportToPos((CommandSourceStack)c.getSource(), EntityArgument.getEntities(c, "targets"), ((CommandSourceStack)c.getSource()).getLevel(), Vec3Argument.getCoordinates(c, "location"), null, null)))
            .then(
              Commands.argument("rotation", RotationArgument.rotation())
              .executes(c -> teleportToPos((CommandSourceStack)c.getSource(), EntityArgument.getEntities(c, "targets"), ((CommandSourceStack)c.getSource()).getLevel(), Vec3Argument.getCoordinates(c, "location"), RotationArgument.getRotation(c, "rotation"), null))))
            
            .then((
              (LiteralArgumentBuilder)Commands.literal("facing")
              .then(
                Commands.literal("entity")
                .then((
                  (RequiredArgumentBuilder)Commands.argument("facingEntity", EntityArgument.entity())
                  .executes(c -> teleportToPos((CommandSourceStack)c.getSource(), EntityArgument.getEntities(c, "targets"), ((CommandSourceStack)c.getSource()).getLevel(), Vec3Argument.getCoordinates(c, "location"), null, new LookAt.LookAtEntity(EntityArgument.getEntity(c, "facingEntity"), EntityAnchorArgument.Anchor.FEET))))
                  .then(
                    Commands.argument("facingAnchor", EntityAnchorArgument.anchor())
                    .executes(c -> teleportToPos((CommandSourceStack)c.getSource(), EntityArgument.getEntities(c, "targets"), ((CommandSourceStack)c.getSource()).getLevel(), Vec3Argument.getCoordinates(c, "location"), null, new LookAt.LookAtEntity(EntityArgument.getEntity(c, "facingEntity"), EntityAnchorArgument.getAnchor(c, "facingAnchor"))))))))


              
              .then(
                Commands.argument("facingLocation", Vec3Argument.vec3())
                .executes(c -> teleportToPos((CommandSourceStack)c.getSource(), EntityArgument.getEntities(c, "targets"), ((CommandSourceStack)c.getSource()).getLevel(), Vec3Argument.getCoordinates(c, "location"), null, new LookAt.LookAtPosition(Vec3Argument.getVec3(c, "facingLocation"))))))))


          
          .then(
            Commands.argument("destination", EntityArgument.entity())
            .executes(c -> teleportToEntity((CommandSourceStack)c.getSource(), EntityArgument.getEntities(c, "targets"), EntityArgument.getEntity(c, "destination"))))));
    dispatcher.register(
        (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("tp")
        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
        .redirect((CommandNode)teleport));
  }
  
  private static int teleportToEntity(CommandSourceStack source, Collection<? extends Entity> entities, Entity destination) throws CommandSyntaxException {
    for (Entity entity : entities)
      performTeleport(source, entity, (ServerLevel)destination.level(), destination.getX(), destination.getY(), destination.getZ(), EnumSet.noneOf(Relative.class), destination.getYRot(), destination.getXRot(), null); 
    if (entities.size() == 1) {
      source.sendSuccess(() -> Component.translatable("commands.teleport.success.entity.single", new Object[] { entities.iterator().next().getDisplayName(), destination.getDisplayName() }), true);
    } else {
      source.sendSuccess(() -> Component.translatable("commands.teleport.success.entity.multiple", new Object[] { entities.size(), destination.getDisplayName() }), true);
    } 
    return entities.size();
  }
  
  private static int teleportToPos(CommandSourceStack source, Collection<? extends Entity> entities, ServerLevel level, Coordinates destination, Coordinates rotation, LookAt lookAt) throws CommandSyntaxException {
    Vec3 pos = destination.getPosition(source);
    Vec2 rot = (rotation == null) ? null : rotation.getRotation(source);
    for (Entity entity : entities) {
      Set<Relative> relatives = getRelatives(destination, rotation, (entity.level().dimension() == level.dimension()));
      if (rot == null) {
        performTeleport(source, entity, level, pos.x, pos.y, pos.z, relatives, entity.getYRot(), entity.getXRot(), lookAt);
        continue;
      } 
      performTeleport(source, entity, level, pos.x, pos.y, pos.z, relatives, rot.y, rot.x, lookAt);
    } 
    if (entities.size() == 1) {
      source.sendSuccess(() -> Component.translatable("commands.teleport.success.location.single", new Object[] { entities.iterator().next().getDisplayName(), formatDouble(pos.x), formatDouble(pos.y), formatDouble(pos.z) }), true);
    } else {
      source.sendSuccess(() -> Component.translatable("commands.teleport.success.location.multiple", new Object[] { entities.size(), formatDouble(pos.x), formatDouble(pos.y), formatDouble(pos.z) }), true);
    } 
    return entities.size();
  }
  
  private static Set<Relative> getRelatives(Coordinates destination, Coordinates rotation, boolean sameDimension) {
    Set<Relative> dir = Relative.direction(destination.isXRelative(), destination.isYRelative(), destination.isZRelative());
    Set<Relative> pos = sameDimension ? Relative.position(destination.isXRelative(), destination.isYRelative(), destination.isZRelative()) : Set.<Relative>of();
    Set<Relative> rot = (rotation == null) ? Relative.ROTATION : Relative.rotation(rotation.isYRelative(), rotation.isXRelative());
    return Relative.union(new Set[] { dir, pos, rot });
  }
  
  private static String formatDouble(double value) {
    return String.format(Locale.ROOT, "%f", value);
  }
  
  private static void performTeleport(CommandSourceStack source, Entity victim, ServerLevel level, double x, double y, double z, Set<Relative> relatives, float yRot, float xRot, LookAt lookAt) throws CommandSyntaxException {
    assert false : "Decompilation failed at line #150 -> offsets [0]";
    assert false : "Decompilation failed at line #151 -> offsets [10]";
    assert false : "Decompilation failed at line #152 -> offsets [18]";
    assert false : "Decompilation failed at line #156 -> offsets [25]";
    assert false : "Decompilation failed at line #157 -> offsets [50]";
    assert false : "Decompilation failed at line #158 -> offsets [77]";
    assert false : "Decompilation failed at line #159 -> offsets [104]";
    assert false : "Decompilation failed at line #160 -> offsets [131]";
    assert false : "Decompilation failed at line #162 -> offsets [158]";
    assert false : "Decompilation failed at line #163 -> offsets [165]";
    assert false : "Decompilation failed at line #165 -> offsets [172]";
    assert false : "Decompilation failed at line #166 -> offsets [193]";
    assert false : "Decompilation failed at line #169 -> offsets [194]";
    assert false : "Decompilation failed at line #170 -> offsets [199]";
    assert false : "Decompilation failed at line #173 -> offsets [208]";
    assert false : "Decompilation failed at line #174 -> offsets [229]";
    assert false : "Decompilation failed at line #175 -> offsets [243]";
    assert false : "Decompilation failed at line #178 -> offsets [248]";
    assert false : "Decompilation failed at line #179 -> offsets [261]";
    assert false : "Decompilation failed at line #181 -> offsets [269]";
  }
}
