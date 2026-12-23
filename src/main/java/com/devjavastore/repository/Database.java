package com.devjavastore.repository;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;

public final class Database {
  private final String url;

  public Database(String url) throws SQLException, IOException {
    this.url = url;
    if (url.startsWith("jdbc:postgresql:")
        && "false".equalsIgnoreCase(System.getenv("DB_INIT"))) return;
    try (var stream = Database.class.getResourceAsStream("/db/V1.sql");
        var c = open()) {
      c.setAutoCommit(false);
      for (String sql : new String(stream.readAllBytes(), StandardCharsets.UTF_8).split(";")) {
        if (!sql.isBlank())
          try (var p = c.prepareStatement(sql)) {
            p.execute();
          }
      }
      c.commit();
    }
  }

  public Connection open() throws SQLException {
    if (url.startsWith("jdbc:postgresql:"))
      return DriverManager.getConnection(
          url, System.getenv("DB_USER"), System.getenv("DB_PASSWORD"));
    return DriverManager.getConnection(url);
  }
}
