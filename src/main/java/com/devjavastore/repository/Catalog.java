package com.devjavastore.repository;

import com.devjavastore.model.Store.Product;
import java.sql.*;
import java.util.*;

public record Catalog(Database db) {
  public List<Product> list() throws SQLException {
    var products = new ArrayList<Product>();
    try (var c = db.open();
        var p =
            c.prepareStatement(
                "SELECT p.id,p.nome,c.nome,p.descricao,p.detalhes,p.selo,p.preco FROM produtos p"
                    + " JOIN categorias c ON p.categoria=c.id WHERE ativo ORDER BY p.id");
        var r = p.executeQuery()) {
      while (r.next())
        products.add(
            new Product(
                r.getInt(1),
                r.getString(2),
                r.getString(3),
                r.getString(4),
                r.getString(5),
                r.getString(6),
                r.getBigDecimal(7)));
    }
    return products;
  }
}
