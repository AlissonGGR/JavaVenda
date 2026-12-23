package com.devjavastore.service;

public class Problem extends RuntimeException {
  private static final long serialVersionUID = 1L;
  public final int status;

  public Problem(int status, String message) {
    super(message);
    this.status = status;
  }

  public static void require(boolean condition) {
    if (!condition) throw new Problem(400, "Confira os dados informados.");
  }
}
