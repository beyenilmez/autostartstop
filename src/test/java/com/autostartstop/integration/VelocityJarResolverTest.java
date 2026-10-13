package com.autostartstop.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import org.junit.jupiter.api.Test;

class VelocityJarResolverTest {

  @Test
  void latestTracksNewestFamilyIncludingSnapshots() throws IOException {
    String response =
        """
        {"versions": {
          "4.0.0": ["4.2.1-SNAPSHOT", "4.2.0"],
          "3.0.0": ["3.5.1", "3.6.0-SNAPSHOT"]
        }}
        """;

    assertEquals("4.2.1-SNAPSHOT", VelocityJarResolver.parseLatestVersion(response));
  }

  @Test
  void latestTracksFutureFamilies() throws IOException {
    String response =
        """
        {"versions": {"5.0.0": ["5.0.0-SNAPSHOT"], "4.0.0": ["4.2.0"]}}
        """;

    assertEquals("5.0.0-SNAPSHOT", VelocityJarResolver.parseLatestVersion(response));
  }

  @Test
  void latestRejectsEmptyVersionLists() {
    assertThrows(
        IOException.class,
        () -> VelocityJarResolver.parseLatestVersion("{\"versions\": {\"4.0.0\": []}}"));
  }
}
