package com.devjavastore.security;

import com.devjavastore.model.Store.User;
import com.devjavastore.service.Problem;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.*;

public class Sessions {
  private static final SecureRandom RANDOM = new SecureRandom();
  private final Clock clock;
  private final Map<String, Session> all = new HashMap<>();

  public Sessions(Clock clock) {
    this.clock = clock;
  }

  private static String token() {
    byte[] b = new byte[32];
    RANDOM.nextBytes(b);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
  }

  public record Session(
      String key, String csrf, User user, long expires, Map<Integer, Integer> cart) {}

  public synchronized void clean() {
    all.values().removeIf(s -> s.expires() <= clock.millis());
  }

  public synchronized Session find(String key) {
    var s = all.get(key);
    return s != null && s.expires() > clock.millis() ? s : null;
  }

  public synchronized Session rotate(Session old, User user) {
    if (old != null) all.remove(old.key());
    if (all.size() >= 4096) {
      clean();
      if (all.size() >= 4096) throw new Problem(503, "Tente novamente mais tarde.");
    }
    var s =
        new Session(
            token(),
            token(),
            user,
            clock.millis() + 1800000,
            user == null ? new LinkedHashMap<>() : new LinkedHashMap<>(old.cart()));
    all.put(s.key(), s);
    return s;
  }
}
