package com.autostartstop.update;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class UpdateCheckerTest {
  @ParameterizedTest
  @ValueSource(strings = {"1.1.0-beta", "1.1.0-beta\n", " 1.1.0-beta\r\n"})
  void readsVersionFile(String contents) {
    assertEquals(Optional.of("1.1.0-beta"), UpdateChecker.parseVersion(contents));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "\r\n", "\t"})
  void ignoresEmptyVersionFile(String contents) {
    assertTrue(UpdateChecker.parseVersion(contents).isEmpty());
  }
}
