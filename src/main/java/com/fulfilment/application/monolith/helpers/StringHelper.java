package com.fulfilment.application.monolith.helpers;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class StringHelper {

  public static boolean isMissing(final String str) {
    return str == null || str.trim().isEmpty();
  }

  public static boolean isPresent(final String str) {
    return !isMissing(str);
  }
}
