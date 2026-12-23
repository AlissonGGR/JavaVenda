package com.devjavastore.repository;

import com.devjavastore.model.Store.User;
import java.sql.*;

public record Users(Database db) {
  public record Credentials(User user, String hash) {}

  public Credentials find(String email) throws SQLException {
    try (var c = db.open();
        var p = c.prepareStatement("SELECT id,nome,senha FROM usuarios WHERE email=?")) {
      p.setString(1, email);
      try (var r = p.executeQuery()) {
        return r.next()
            ? new Credentials(new User(r.getLong(1), r.getString(2), email), r.getString(3))
            : null;
      }
    }
  }

  public User create(String name, String email, String hash) throws SQLException {
    try (var c = db.open();
        var p =
            c.prepareStatement(
                "INSERT INTO usuarios(nome,email,senha) VALUES (?,?,?)", new String[] {"id"})) {
      p.setString(1, name);
      p.setString(2, email);
      p.setString(3, hash);
      p.executeUpdate();
      try (var r = p.getGeneratedKeys()) {
        r.next();
        return new User(r.getLong(1), name, email);
      }
    }
  }
}
