package net.minecraft.stats;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Locale;

public interface StatFormatter {
  public static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("########0.00", DecimalFormatSymbols.getInstance(Locale.ROOT));
  
  public static final StatFormatter DEFAULT = NumberFormat.getIntegerInstance(Locale.US)::format;
  
  public static final StatFormatter DIVIDE_BY_TEN = value -> DECIMAL_FORMAT.format((double)value * 0.1D);
  
  public static final StatFormatter DISTANCE = cm -> {
      double meters = (double)cm / 100.0D;
      double kilometers = meters / 1000.0D;
      if (kilometers > 0.5D)
        return DECIMAL_FORMAT.format(kilometers) + " km"; 
      if (meters > 0.5D)
        return DECIMAL_FORMAT.format(meters) + " m"; 
      return "" + cm + " cm";
    };
  
  public static final StatFormatter TIME;
  
  static {
    TIME = (value -> {
        double seconds = (double)value / 20.0D;
        double minutes = seconds / 60.0D;
        double hours = minutes / 60.0D;
        double days = hours / 24.0D;
        double years = days / 365.0D;
        if (years > 0.5D)
          return DECIMAL_FORMAT.format(years) + " y"; 
        if (days > 0.5D)
          return DECIMAL_FORMAT.format(days) + " d"; 
        if (hours > 0.5D)
          return DECIMAL_FORMAT.format(hours) + " h"; 
        if (minutes > 0.5D)
          return DECIMAL_FORMAT.format(minutes) + " min"; 
        return "" + seconds + " s";
      });
  }
  
  String format(int paramInt);
}
