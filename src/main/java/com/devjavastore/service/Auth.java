package com.devjavastore.service;

import static com.devjavastore.service.Problem.require;
import static java.nio.charset.StandardCharsets.UTF_8;

import com.devjavastore.model.Store.User;
import com.devjavastore.repository.Users;
import com.devjavastore.security.Limiter;
import java.sql.SQLException;
import java.util.Locale;
import org.mindrot.jbcrypt.BCrypt;

public record Auth(Users users, Limiter limiter, boolean demo) {
  private static final String DUMMY = hash("dummy-user-unavailable");

  public static String hash(String password) {
    return BCrypt.hashpw(password, BCrypt.gensalt(12));
  }

  public User authenticate(
      boolean signup, String name, String mail, String password, String address)
      throws SQLException {
    String email = mail.strip().toLowerCase(Locale.ROOT);
    require(
        email.length() <= 254
            && email.matches("[a-z0-9._+%-]+@[a-z0-9.-]+[.][a-z]{2,}")
            && (!demo || email.endsWith("@example.com")));
    require(
        password.length() >= 10
            && password.getBytes(UTF_8).length <= 72
            && !password.isBlank()
            && password.indexOf(0) < 0);
    if (address != null) limiter.reserve("ip:" + address, 30);
    else limiter.reserve("global", 120);
    if (signup) {
      limiter.reserve("signup:" + email, 5);
      require(name.matches("[\\p{L}0-9 ._'-]{2,60}") && !name.isBlank());
      try {
        return users.create(name, email, hash(password));
      } catch (SQLException e) {
        if (!"23505".equals(e.getSQLState())) throw e;
        throw new Problem(409, "Cadastro indisponível. Confira os dados ou tente entrar.");
      }
    }
    limiter.reserve(email, 5);
    var entry = users.find(email);
    if (!BCrypt.checkpw(password, entry == null ? DUMMY : entry.hash()) || entry == null)
      throw new Problem(401, "E-mail ou senha inválidos.");
    limiter.success(email);
    return entry.user();
  }
}
