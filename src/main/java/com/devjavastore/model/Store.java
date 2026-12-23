package com.devjavastore.model;

import java.math.BigDecimal;
import java.util.List;

public final class Store {
  private Store() {}

  public record User(long id, String name, String email) {}

  public record Product(
      int id,
      String name,
      String category,
      String description,
      String details,
      String badge,
      BigDecimal price) {}

  public record Item(int id, String name, BigDecimal price, int quantity) {
    public BigDecimal subtotal() {
      return price.multiply(BigDecimal.valueOf(quantity));
    }
  }

  public record Cart(List<Item> items, BigDecimal total) {}

  public record Order(long id, String date, String status, Cart cart) {}
}
