package com.devjavastore.security;

import com.devjavastore.service.Problem;
import java.time.Clock;
import java.util.*;

public class Limiter {
  private final Clock clock;

  private record Window(int attempts, long end) {}

  private final Map<String, Window> windows = new HashMap<>();

  public Limiter(Clock clock) {
    this.clock = clock;
  }

  public synchronized void clean() {
    windows.values().removeIf(w -> w.end <= clock.millis());
  }

  public synchronized void reserve(String key, int limit) {
    long now = clock.millis();
    Window w = windows.get(key);
    if (w == null || w.end <= now) {
      if (windows.size() >= 8192) {
        clean();
        if (windows.size() >= 8192) throw blocked();
      }
      w = new Window(0, now + 300000);
    }
    if (w.attempts >= limit) throw blocked();
    windows.put(key, new Window(w.attempts + 1, w.attempts + 1 == limit ? now + 300000 : w.end));
  }

  private Problem blocked() {
    return new Problem(429, "Muitas tentativas. Tente novamente em cinco minutos.");
  }

  public synchronized void success(String key) {
    windows.remove(key);
  }
}
