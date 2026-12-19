package com.codewalnut.searchhub.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SampleProductGenerator {

  private static final Category[] CATEGORIES = {
    Category.TOOLS, Category.OFFICE, Category.ELECTRONICS
  };

  private static final String[] ADJECTIVES = {
    "Compact", "Heavy", "Mini", "Portable", "Rigid", "Silent", "Bright", "Rapid"
  };

  private static final String[] NOUNS = {
    "Hammer", "Stapler", "Lamp", "Cable", "Mouse", "Headset",
    "Bracket", "Tray", "Scanner", "Wrench", "Charger", "Speaker"
  };

  private SampleProductGenerator() {}

  public static String idFor(int index) {
    return String.format(Locale.ROOT, "GEN-%06d", index);
  }

  public static List<Product> generate(int count) {
    if (count < 0) {
      throw new IllegalArgumentException("count must be >= 0");
    }
    List<Product> products = new ArrayList<>(count);
    for (int index = 1; index <= count; index++) {
      Category category = CATEGORIES[(index - 1) % CATEGORIES.length];
      String adjective = ADJECTIVES[(index - 1) % ADJECTIVES.length];
      String noun = NOUNS[(index * 3) % NOUNS.length];
      String name = adjective + " " + noun + " " + index;
      boolean active = index % 17 != 0;
      int priceCents = 500 + (index * 37 % 20_000);
      products.add(Product.create(idFor(index), name, category, priceCents, active));
    }
    return products;
  }
}
