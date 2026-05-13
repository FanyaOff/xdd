package net.minecraft.client.data;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import joptsimple.AbstractOptionSpec;
import joptsimple.ArgumentAcceptingOptionSpec;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import joptsimple.OptionSpec;
import joptsimple.OptionSpecBuilder;
import net.minecraft.SharedConstants;
import net.minecraft.SuppressForbidden;
import net.minecraft.client.ClientBootstrap;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataProvider;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.Util;

public class Main {
  @SuppressForbidden(reason = "System.out needed before bootstrap")
  public static void main(String[] args) throws IOException {
    SharedConstants.tryDetectVersion();
    OptionParser parser = new OptionParser();
    AbstractOptionSpec abstractOptionSpec = parser.accepts("help", "Show the help menu").forHelp();
    OptionSpecBuilder optionSpecBuilder1 = parser.accepts("client", "Include client generators");
    OptionSpecBuilder optionSpecBuilder2 = parser.accepts("all", "Include all generators");
    ArgumentAcceptingOptionSpec argumentAcceptingOptionSpec = parser.accepts("output", "Output folder").withRequiredArg().defaultsTo("generated", new String[0]);
    OptionSet optionSet = parser.parse(args);
    if (optionSet.has((OptionSpec)abstractOptionSpec) || !optionSet.hasOptions()) {
      parser.printHelpOn(System.out);
      return;
    } 
    Path output = Paths.get((String)argumentAcceptingOptionSpec.value(optionSet));
    boolean allOptions = optionSet.has((OptionSpec)optionSpecBuilder2);
    boolean client = (allOptions || optionSet.has((OptionSpec)optionSpecBuilder1));
    Bootstrap.bootStrap();
    ClientBootstrap.bootstrap();
    DataGenerator generator = new DataGenerator.Cached(output, SharedConstants.getCurrentVersion(), true);
    addClientProviders(generator, client);
    generator.run();
    Util.shutdownExecutors();
  }
  
  public static void addClientProviders(DataGenerator generator, boolean client) {
    DataGenerator.PackGenerator clientVanillaPack = generator.getVanillaPack(client);
    clientVanillaPack.addProvider(net.minecraft.client.data.models.ModelProvider::new);
    clientVanillaPack.addProvider(net.minecraft.client.data.models.EquipmentAssetProvider::new);
    clientVanillaPack.addProvider(net.minecraft.client.data.models.WaypointStyleProvider::new);
    clientVanillaPack.addProvider(AtlasProvider::new);
  }
}
