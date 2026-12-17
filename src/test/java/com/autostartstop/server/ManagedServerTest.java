package com.autostartstop.server;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.autostartstop.api.ServerControlApi;
import com.autostartstop.config.ServerConfig;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("ManagedServer")
class ManagedServerTest {

  @Mock ServerControlApi controlApi;
  @Mock ServerConfig config;

  private ManagedServer server;

  @BeforeEach
  void setUp() {
    server = spy(new ManagedServer("survival", config, controlApi));
  }

  // ========== Startup Generation ==========

  @Nested
  @DisplayName("Startup generation")
  class StartupGeneration {

    @Test
    @DisplayName("starts at zero before any start command")
    void startsAtZero() {
      assertEquals(0, server.getStartupGeneration());
    }

    @Test
    @DisplayName("increments after each successful start command")
    void incrementsAfterSuccessfulStart() {
      doReturn(false).when(server).isOnline();
      when(controlApi.start()).thenReturn(CompletableFuture.completedFuture(true));

      assertTrue(server.start().join());
      assertEquals(1, server.getStartupGeneration());
      assertTrue(server.start().join());
      assertEquals(2, server.getStartupGeneration());
    }

    @Test
    @DisplayName("increments after a successful restart command")
    void incrementsAfterSuccessfulRestart() {
      when(controlApi.restart()).thenReturn(CompletableFuture.completedFuture(true));

      assertTrue(server.restart().join());
      assertEquals(1, server.getStartupGeneration());
    }

    @Test
    @DisplayName("does not increment when start is skipped for an online server")
    void doesNotIncrementForAlreadyOnlineServer() {
      doReturn(true).when(server).isOnline();

      assertTrue(server.start().join());
      assertEquals(0, server.getStartupGeneration());
      verify(controlApi, never()).start();
    }

    @Test
    @DisplayName("increments after a successful forced start without checking online status")
    void incrementsAfterSuccessfulForcedStart() {
      when(controlApi.start()).thenReturn(CompletableFuture.completedFuture(true));

      assertTrue(server.start(true).join());
      assertEquals(1, server.getStartupGeneration());
      verify(server, never()).isOnline();
    }

    @Test
    @DisplayName("does not increment when the start command returns failure")
    void doesNotIncrementAfterFailedStart() {
      doReturn(false).when(server).isOnline();
      when(controlApi.start()).thenReturn(CompletableFuture.completedFuture(false));

      assertFalse(server.start().join());
      assertEquals(0, server.getStartupGeneration());
    }

    @Test
    @DisplayName("does not increment when the start command completes exceptionally")
    void doesNotIncrementAfterStartException() {
      doReturn(false).when(server).isOnline();
      when(controlApi.start())
          .thenReturn(CompletableFuture.failedFuture(new RuntimeException("failed")));

      assertFalse(server.start().join());
      assertEquals(0, server.getStartupGeneration());
    }

    @Test
    @DisplayName("does not increment when the restart command returns failure")
    void doesNotIncrementAfterFailedRestart() {
      when(controlApi.restart()).thenReturn(CompletableFuture.completedFuture(false));

      assertFalse(server.restart().join());
      assertEquals(0, server.getStartupGeneration());
    }

    @Test
    @DisplayName("does not increment when the restart command completes exceptionally")
    void doesNotIncrementAfterRestartException() {
      when(controlApi.restart())
          .thenReturn(CompletableFuture.failedFuture(new RuntimeException("failed")));

      assertFalse(server.restart().join());
      assertEquals(0, server.getStartupGeneration());
    }
  }
}
