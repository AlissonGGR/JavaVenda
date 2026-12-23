package com.devjavastore.service;

import static com.devjavastore.service.Problem.require;

import com.devjavastore.model.Store.*;
import java.math.BigDecimal;
import java.util.*;

public final class Shopping {
  private Shopping() {}

  public static Product product(List<Product> products, int id) {
    return products.stream()
        .filter(p -> p.id() == id)
        .findFirst()
        .orElseThrow(() -> new Problem(404, "Produto indisponível."));
  }

  public static Cart quote(List<Product> products, Map<Integer, Integer> quantities) {
    var items = new ArrayList<Item>();
    BigDecimal total = BigDecimal.ZERO;
    for (var entry : quantities.entrySet()) {
      var p = product(products, entry.getKey());
      int n = entry.getValue();
      require(n >= 1 && n <= 10);
      var item = new Item(p.id(), p.name(), p.price(), n);
      items.add(item);
      total = total.add(item.subtotal());
    }
    return new Cart(items, total);
  }
}
