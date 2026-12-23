package com.devjavastore.controller;

import static com.devjavastore.service.Problem.require;
import static java.nio.charset.StandardCharsets.UTF_8;

import com.devjavastore.repository.*;
import com.devjavastore.security.*;
import com.devjavastore.security.Sessions.Session;
import com.devjavastore.service.*;
import com.google.gson.Gson;
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.URLDecoder;
import java.time.Clock;
import java.util.*;

public final class Router implements HttpHandler {
  private final Sessions sessions = new Sessions(Clock.systemUTC());
  private final Limiter limiter = new Limiter(Clock.systemUTC());
  private final Catalog catalog;
  private final Orders orders;
  private final Auth auth;
  private final boolean secure;
  private final Gson gson = new Gson();

  public Router(Database db, boolean secure, boolean demo) {
    this.secure = secure;
    catalog = new Catalog(db);
    orders = new Orders(db);
    auth = new Auth(new Users(db), limiter, demo);
  }

  public void clean() {
    sessions.clean();
    limiter.clean();
  }

  public void handle(HttpExchange x) throws IOException {
    var h = x.getResponseHeaders();
    h.set(
        "Content-Security-Policy",
        "default-src 'self'; object-src 'none'; base-uri 'none'; form-action 'self';"
            + " frame-ancestors 'none'");
    h.set("X-Content-Type-Options", "nosniff");
    h.set("X-Frame-Options", "DENY");
    h.set("Referrer-Policy", "no-referrer");
    h.set("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
    h.set("Cache-Control", "no-store");
    if (secure) h.set("Strict-Transport-Security", "max-age=31536000");
    try {
      try {
        route(x);
      } catch (Problem e) {
        json(x, e.status, Map.of("error", e.getMessage()));
      } catch (IllegalArgumentException e) {
        json(x, 400, Map.of("error", "Dados inválidos."));
      } catch (Exception e) {
        System.err.println("Erro HTTP: " + e.getClass().getSimpleName());
        if (x.getResponseCode() < 0)
          json(x, 500, Map.of("error", "Serviço indisponível. Tente novamente."));
      }
    } finally {
      x.close();
    }
  }

  private void send(HttpExchange x, int status, String type, byte[] data) throws IOException {
    x.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
    x.sendResponseHeaders(status, data.length);
    x.getResponseBody().write(data);
  }

  private void json(HttpExchange x, int status, Object data) throws IOException {
    send(x, status, "application/json", gson.toJson(data).getBytes(UTF_8));
  }

  private static Map<String, String> parse(String data) {
    Map<String, String> map = new HashMap<>();
    if (data != null && !data.isEmpty())
      for (String field : data.split("&")) {
        String[] pair = field.split("=", 2);
        require(
            pair.length == 2
                && map.putIfAbsent(
                        URLDecoder.decode(pair[0], UTF_8), URLDecoder.decode(pair[1], UTF_8))
                    == null);
      }
    return map;
  }

  private static Problem missing() {
    return new Problem(404, "Página não encontrada.");
  }

  private void route(HttpExchange x) throws Exception {
    String path = x.getRequestURI().getPath();
    boolean post =
        Set.of("/api/register", "/api/login", "/api/logout", "/api/cart", "/api/checkout")
            .contains(path);
    if (!x.getRequestMethod().equals(post ? "POST" : "GET")) {
      x.getResponseHeaders().set("Allow", post ? "POST" : "GET");
      throw new Problem(405, "Método não permitido.");
    }
    if (path.equals("/health")) {
      send(x, 200, "text/plain", "OK".getBytes(UTF_8));
      return;
    }
    if (!path.startsWith("/api/")) {
      String asset = path;
      String type;
      if (path.matches(
          "/(produtos|produto|carrinho|entrar|cadastro|checkout|confirmacao|conta)?")) {
        asset = "/index.html";
        type = "text/html";
      } else if (path.equals("/style.css")) type = "text/css";
      else if (path.equals("/script.js")) type = "text/javascript";
      else if (path.matches("/images/[a-z0-9-]+[.]svg")) type = "image/svg+xml";
      else throw missing();
      try (var in = getClass().getResourceAsStream("/static" + asset)) {
        if (in == null) throw missing();
        send(x, 200, type, in.readAllBytes());
      }
      return;
    }
    if (path.equals("/api/products")) {
      var q = parse(x.getRequestURI().getRawQuery());
      String term = q.getOrDefault("q", "").strip().toLowerCase(Locale.ROOT);
      require(term.length() <= 100);
      json(
          x,
          200,
          catalog.list().stream()
              .filter(
                  p ->
                      (!q.containsKey("category") || p.category().equals(q.get("category")))
                          && (p.name() + " " + p.description())
                              .toLowerCase(Locale.ROOT)
                              .contains(term))
              .toList());
      return;
    }
    if (path.matches("/api/products/[0-9]+")) {
      json(x, 200, Shopping.product(catalog.list(), Integer.parseInt(path.substring(14))));
      return;
    }
    if (!post && !Set.of("/api/session", "/api/orders").contains(path)) throw missing();
    var headers = x.getRequestHeaders();
    String key =
        Arrays.stream(Objects.toString(headers.getFirst("Cookie"), "").split("; *"))
            .filter(c -> c.startsWith("sid="))
            .map(c -> c.substring(4))
            .findFirst()
            .orElse("");
    Session session = sessions.find(key);
    if (session == null) {
      if (!path.equals("/api/session"))
        throw new Problem(401, "Sessão expirada. Atualize a página.");
      session = rotate(x, null, null);
    }
    Object result;
    synchronized (session) {
      if (sessions.find(session.key()) != session) throw new Problem(401, "Sessão expirada.");
      if (post) {
        String origin = headers.getFirst("Origin");
        if (!session.csrf().equals(headers.getFirst("X-CSRF-Token"))
            || (origin != null
                && !origin.equals((secure ? "https://" : "http://") + headers.getFirst("Host"))))
          throw new Problem(403, "Atualize a página e tente novamente.");
        if (!Objects.toString(headers.getFirst("Content-Type"), "")
            .split(";")[0]
            .equalsIgnoreCase("application/x-www-form-urlencoded"))
          throw new Problem(415, "Formato inválido.");
        byte[] body = x.getRequestBody().readNBytes(4097);
        if (body.length > 4096) throw new Problem(413, "Dados muito grandes.");
        result = change(x, path, session, parse(new String(body, UTF_8)));
      } else if (path.equals("/api/orders")) {
        checkUser(session);
        result = orders.history(session.user().id());
      } else result = state(session);
    }
    json(x, 200, result);
  }

  private Session rotate(HttpExchange x, Session old, com.devjavastore.model.Store.User user) {
    Session next = sessions.rotate(old, user);
    x.getResponseHeaders()
        .set(
            "Set-Cookie",
            "sid="
                + next.key()
                + "; HttpOnly; SameSite=Strict; Path=/; Max-Age=1800"
                + (secure ? "; Secure" : ""));
    return next;
  }

  private Object state(Session s) throws Exception {
    return Map.of(
        "user",
        Optional.ofNullable(s.user()).stream().toList(),
        "csrf",
        s.csrf(),
        "demo",
        auth.demo(),
        "cart",
        Shopping.quote(catalog.list(), s.cart()));
  }

  private void checkUser(Session s) {
    if (s.user() == null) throw new Problem(401, "Entre para continuar.");
  }

  private Object change(HttpExchange x, String path, Session s, Map<String, String> data)
      throws Exception {
    switch (path) {
      case "/api/register", "/api/login":
        require(s.user() == null);
        var user =
            auth.authenticate(
                path.endsWith("register"),
                data.getOrDefault("name", "").strip(),
                data.getOrDefault("email", ""),
                data.getOrDefault("password", ""),
                secure ? null : x.getRemoteAddress().getAddress().getHostAddress());
        return state(rotate(x, s, user));
      case "/api/logout":
        return state(rotate(x, s, null));
      case "/api/cart":
        require(data.keySet().equals(Set.of("id", "quantity")));
        int id = Integer.parseInt(data.get("id")), n = Integer.parseInt(data.get("quantity"));
        require(n >= 0 && n <= 10);
        Shopping.product(catalog.list(), id);
        if (n == 0) s.cart().remove(id);
        else s.cart().put(id, n);
        return state(s);
      case "/api/checkout":
        checkUser(s);
        require(data.isEmpty() && !s.cart().isEmpty());
        var cart = Shopping.quote(catalog.list(), s.cart());
        long order = orders.save(s.user().id(), cart);
        s.cart().clear();
        return Map.of("id", order);
      default:
        throw missing();
    }
  }
}
