package com.devjavastore;

import static org.junit.jupiter.api.Assertions.*;

import com.devjavastore.security.*;
import com.devjavastore.service.*;
import com.google.gson.*;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mindrot.jbcrypt.BCrypt;

class StoreTest {
  HttpServer server;
  String base, cookie = "", csrf = "";
  HttpClient client = HttpClient.newHttpClient();
  String email = "user" + UUID.randomUUID() + "@example.com";
  String login = "email=" + email + "&password=TesteApenas123";
  String signup = "name=Visitante&" + login;

  static List<String> databases() {
    List<String> urls = new ArrayList<>();
    urls.add("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
    if (System.getenv("TEST_DATABASE") != null) urls.add(System.getenv("TEST_DATABASE"));
    return urls;
  }

  void start(String url) throws Exception {
    server = App.start(0, url, false, true);
    base = "http://localhost:" + server.getAddress().getPort();
    get("/api/session", 200);
  }

  @AfterEach
  void stop() {
    if (server != null) server.stop(0);
  }

  String get(String path, int code) throws Exception {
    return request(path, null, code);
  }

  String post(String path, String body, int code) throws Exception {
    return request("/api/" + path, body, code);
  }

  String request(String path, String body, int code) throws Exception {
    var b = HttpRequest.newBuilder(URI.create(base + path)).header("Cookie", cookie);
    if (body != null)
      b.header("X-CSRF-Token", csrf)
          .header("Content-Type", "application/x-www-form-urlencoded")
          .POST(HttpRequest.BodyPublishers.ofString(body));
    var response = client.send(b.build(), HttpResponse.BodyHandlers.ofString());
    assertEquals(code, response.statusCode(), path);
    assertEquals("DENY", response.headers().firstValue("X-Frame-Options").orElseThrow());
    assertFalse(
        response
            .headers()
            .firstValue("Content-Security-Policy")
            .orElseThrow()
            .contains("unsafe-inline"));
    var next = response.headers().firstValue("Set-Cookie");
    if (next.isPresent()) {
      assertTrue(next.get().contains("HttpOnly") && next.get().contains("SameSite=Strict"));
      cookie = next.get().split(";")[0];
      csrf = JsonParser.parseString(response.body()).getAsJsonObject().get("csrf").getAsString();
    }
    return response.body();
  }

  @Test
  void catalog() throws Exception {
    start(databases().get(0));
    assertEquals("OK", get("/health", 200));
    for (String path : List.of("/", "/produtos", "/style.css", "/script.js", "/images/hero.svg"))
      assertFalse(get(path, 200).isBlank());
    assertEquals(4, JsonParser.parseString(get("/api/products", 200)).getAsJsonArray().size());
    assertEquals(
        1,
        JsonParser.parseString(get("/api/products?category=Cursos&q=spring", 200))
            .getAsJsonArray()
            .size());
    get("/api/products/888", 404);
    get("/api/login", 405);
  }

  @Test
  void validation() throws Exception {
    start(databases().get(0));
    post("register", "name=Ana&email=a@example.com&password=curta", 400);
    post("register", "name=%3Ctag%3E&" + login, 400);
    post("register", "name=Ana&email=bad%27@example.com&password=TesteApenas123", 400);
    post("login", "a".repeat(4097), 413);
    for (String n : List.of("-1", "11", "2.5", "invalid")) post("cart", "id=1&quantity=" + n, 400);
    post("cart", "id=888&quantity=1", 404);
    post("cart", "id=1&quantity=2&price=1", 400);
    post("cart", "id=1&quantity=1", 200);
    assertTrue(post("cart", "id=1&quantity=0", 200).contains("\"items\":[]"));
    csrf = "wrong";
    post("cart", "id=1&quantity=2", 403);
  }

  @ParameterizedTest
  @MethodSource("databases")
  void orders(String url) throws Exception {
    start(url);
    post("checkout", "", 401);
    get("/api/orders", 401);
    post("cart", "id=1&quantity=2", 200);
    String before = cookie;
    String data = post("register", signup, 200);
    assertFalse(data.contains("password") || data.contains("$2a$"));
    assertTrue(data.contains("259.80"));
    assertNotEquals(before, cookie);
    post("checkout", "total=1", 400);
    post("checkout", "", 200);
    post("checkout", "", 400);
    String history = get("/api/orders", 200);
    assertTrue(history.contains("259.80") && history.contains("Confirmado"));
    String authenticated = cookie;
    post("logout", "", 200);
    String anon = cookie;
    cookie = authenticated;
    get("/api/orders", 401);
    cookie = anon;
    post("register", signup, 409);
    post("register", signup.replace(email, "other" + email), 200);
    assertEquals("[]", get("/api/orders?usuario=1", 200));
    post("logout", "", 200);
    post("login", login + "x", 401);
    server.stop(0);
    cookie = "";
    start(url);
    post("login", login, 200);
    assertEquals(history, get("/api/orders", 200));
  }

  @Test
  void rate() throws Exception {
    start(databases().get(0));
    for (int i = 0; i < 5; i++) post("login", login, 401);
    post("login", login, 429);
  }

  @Test
  void password() {
    String a = Auth.hash("TesteApenas123");
    assertNotEquals(a, Auth.hash("TesteApenas123"));
    assertTrue(BCrypt.checkpw("TesteApenas123", a));
    assertFalse(BCrypt.checkpw("OutraSenha", a));
  }

  @Test
  void expiration() {
    var clock =
        new Clock() {
          Instant now = Instant.EPOCH;

          public ZoneId getZone() {
            return ZoneOffset.UTC;
          }

          public Clock withZone(ZoneId z) {
            return this;
          }

          public Instant instant() {
            return now;
          }
        };
    var sessions = new Sessions(clock);
    var s = sessions.rotate(null, null);
    assertSame(s, sessions.find(s.key()));
    var limiter = new Limiter(clock);
    limiter.reserve("test", 1);
    assertThrows(Problem.class, () -> limiter.reserve("test", 1));
    clock.now = clock.now.plusSeconds(300);
    limiter.reserve("test", 1);
    clock.now = clock.now.plusSeconds(1500);
    assertNull(sessions.find(s.key()));
  }
}
