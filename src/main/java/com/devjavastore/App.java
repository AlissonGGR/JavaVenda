package com.devjavastore;

import com.devjavastore.controller.Router;
import com.devjavastore.repository.Database;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.*;

public final class App {
  public static HttpServer start(int port, String url, boolean secure, boolean demo)
      throws Exception {
    var router = new Router(new Database(url), secure, demo);
    var server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 64);
    server.createContext("/", router);
    server.setExecutor(
        new ThreadPoolExecutor(
            0,
            8,
            10,
            TimeUnit.SECONDS,
            new SynchronousQueue<>(),
            new ThreadPoolExecutor.CallerRunsPolicy()));
    var timer =
        Executors.newSingleThreadScheduledExecutor(
            r -> {
              Thread t = new Thread(r);
              t.setDaemon(true);
              return t;
            });
    timer.scheduleAtFixedRate(router::clean, 1, 1, TimeUnit.MINUTES);
    server.start();
    return server;
  }

  public static void main(String[] args) {
    try {
      var env = System.getenv();
      boolean secure = env.containsKey("RENDER") || Boolean.parseBoolean(env.get("SECURE_COOKIES"));
      boolean demo = !env.containsKey("JDBC_URL");
      String url =
          env.getOrDefault("JDBC_URL", "jdbc:h2:mem:store;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
      if (secure && !demo && !url.startsWith("jdbc:postgresql:"))
        throw new IllegalArgumentException();
      start(Integer.parseInt(env.getOrDefault("PORT", "8080")), url, secure, demo);
      System.out.println("DevJava Store iniciada. Demonstração temporária = " + demo);
    } catch (Exception e) {
      System.err.println("Falha ao iniciar: " + e.getClass().getSimpleName());
      System.exit(1);
    }
  }
}
