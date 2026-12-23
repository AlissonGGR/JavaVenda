package com.devjavastore.repository;

import com.devjavastore.model.Store.*;
import java.sql.*;
import java.util.*;

public record Orders(Database db) {
  public long save(long user, Cart cart) throws SQLException {
    try (var c = db.open()) {
      c.setAutoCommit(false);
      try (var p =
              c.prepareStatement(
                  "INSERT INTO pedidos(usuario,total,status) VALUES (?,?,'Confirmado')",
                  new String[] {"id"});
          var line =
              c.prepareStatement(
                  "INSERT INTO itens_pedido(pedido,produto,nome,quantidade,preco) VALUES"
                      + " (?,?,?,?,?)")) {
        p.setLong(1, user);
        p.setBigDecimal(2, cart.total());
        p.executeUpdate();
        long id;
        try (var keys = p.getGeneratedKeys()) {
          keys.next();
          id = keys.getLong(1);
        }
        for (var i : cart.items()) {
          line.setLong(1, id);
          line.setInt(2, i.id());
          line.setString(3, i.name());
          line.setInt(4, i.quantity());
          line.setBigDecimal(5, i.price());
          line.addBatch();
        }
        line.executeBatch();
        c.commit();
        return id;
      } catch (SQLException ex) {
        c.rollback();
        throw ex;
      }
    }
  }

  public List<Order> history(long user) throws SQLException {
    List<Order> orders = new ArrayList<>();
    try (var c = db.open();
        var p =
            c.prepareStatement(
                "SELECT p.id,p.criado,p.status,p.total,i.produto,i.nome,i.preco,i.quantidade FROM"
                    + " pedidos p JOIN itens_pedido i ON i.pedido=p.id WHERE p.usuario=? ORDER BY"
                    + " p.id DESC,i.produto")) {
      p.setLong(1, user);
      try (var r = p.executeQuery()) {
        while (r.next()) {
          long id = r.getLong(1);
          if (orders.isEmpty() || orders.get(orders.size() - 1).id() != id)
            orders.add(
                new Order(
                    id,
                    r.getTimestamp(2).toInstant().toString(),
                    r.getString(3),
                    new Cart(new ArrayList<>(), r.getBigDecimal(4))));
          orders
              .get(orders.size() - 1)
              .cart()
              .items()
              .add(new Item(r.getInt(5), r.getString(6), r.getBigDecimal(7), r.getInt(8)));
        }
      }
    }
    return orders;
  }
}
