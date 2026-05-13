package net.minecraft.util.monitoring.jmx;

import com.mojang.logging.LogUtils;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.management.Attribute;
import javax.management.AttributeList;
import javax.management.DynamicMBean;
import javax.management.JMException;
import javax.management.MBeanAttributeInfo;
import javax.management.MBeanInfo;
import javax.management.MalformedObjectNameException;
import javax.management.ObjectName;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

public final class MinecraftServerStatistics implements DynamicMBean {
  private static final Logger LOGGER = LogUtils.getLogger();
  
  private final MinecraftServer server;
  
  private final MBeanInfo mBeanInfo;
  
  private final Map<String, AttributeDescription> attributeDescriptionByName;
  
  private MinecraftServerStatistics(MinecraftServer server) {
    this

      
      .attributeDescriptionByName = (Map<String, AttributeDescription>)Stream.<AttributeDescription>of(new AttributeDescription("tickTimes", this::getTickTimes, "Historical tick times (ms)", long[].class), new AttributeDescription("averageTickTime", this::getAverageTickTime, "Current average tick time (ms)", long.class)).collect(Collectors.toMap(attributeDescription -> attributeDescription.name, Function.identity()));
    this.server = server;
    MBeanAttributeInfo[] mBeanAttributeInfos = (MBeanAttributeInfo[])this.attributeDescriptionByName.values().stream()
      .map(AttributeDescription::asMBeanAttributeInfo)
      .toArray(x$0 -> new MBeanAttributeInfo[x$0]);
    this.mBeanInfo = new MBeanInfo(MinecraftServerStatistics.class.getSimpleName(), "metrics for dedicated server", mBeanAttributeInfos, null, null, new javax.management.MBeanNotificationInfo[0]);
  }
  
  public static void registerJmxMonitoring(MinecraftServer server) {
    try {
      ManagementFactory.getPlatformMBeanServer().registerMBean(new MinecraftServerStatistics(server), new ObjectName("net.minecraft.server:type=Server"));
    } catch (MalformedObjectNameException|javax.management.InstanceAlreadyExistsException|javax.management.MBeanRegistrationException|javax.management.NotCompliantMBeanException e) {
      LOGGER.warn("Failed to initialise server as JMX bean", (Throwable)e);
    } 
  }
  
  private float getAverageTickTime() {
    return this.server.getCurrentSmoothedTickTime();
  }
  
  private long[] getTickTimes() {
    return this.server.getTickTimesNanos();
  }
  
  public Object getAttribute(String attribute) {
    AttributeDescription attributeDescription = this.attributeDescriptionByName.get(attribute);
    return (attributeDescription == null) ? 
      null : 
      attributeDescription.getter.get();
  }
  
  public void setAttribute(Attribute attribute) {}
  
  public AttributeList getAttributes(String[] attributes) {
    Objects.requireNonNull(this.attributeDescriptionByName);
    List<Attribute> attributeList = (List<Attribute>)Arrays.<String>stream(attributes).map(this.attributeDescriptionByName::get)
      .filter(Objects::nonNull)
      .map(attributeDescription -> new Attribute(attributeDescription.name, attributeDescription.getter.get()))
      .collect(Collectors.toList());
    return new AttributeList(attributeList);
  }
  
  public AttributeList setAttributes(AttributeList attributes) {
    return new AttributeList();
  }
  
  public Object invoke(String actionName, Object[] params, String[] signature) {
    return null;
  }
  
  public MBeanInfo getMBeanInfo() {
    return this.mBeanInfo;
  }
  
  private static final class AttributeDescription {
    private final String name;
    
    private final Supplier<Object> getter;
    
    private final String description;
    
    private final Class<?> type;
    
    private AttributeDescription(String name, Supplier<Object> getter, String description, Class<?> type) {
      this.name = name;
      this.getter = getter;
      this.description = description;
      this.type = type;
    }
    
    private MBeanAttributeInfo asMBeanAttributeInfo() {
      return new MBeanAttributeInfo(this.name, this.type.getSimpleName(), this.description, true, false, false);
    }
  }
}
