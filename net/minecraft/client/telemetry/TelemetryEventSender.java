package net.minecraft.client.telemetry;

import java.util.function.Consumer;

@FunctionalInterface
public interface TelemetryEventSender {
  public static final TelemetryEventSender DISABLED = (type, buildFunction) -> {
    
    };
  
  default TelemetryEventSender decorate(Consumer<TelemetryPropertyMap.Builder> decorator) {
    return (type, buildFunction) -> send(type, properties -> {
          buildFunction.accept(properties);
          decorator.accept(properties);
        });
  }
  
  void send(TelemetryEventType paramTelemetryEventType, Consumer<TelemetryPropertyMap.Builder> paramConsumer);
}
