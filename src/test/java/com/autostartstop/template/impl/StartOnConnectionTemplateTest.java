package com.autostartstop.template.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.autostartstop.config.TemplateConfig;
import com.autostartstop.context.VariableResolver;
import com.autostartstop.server.ServerManager;
import com.autostartstop.template.TemplateContext;
import com.autostartstop.template.impl.StartOnConnectionTemplate.ConnectionMode;
import com.autostartstop.trigger.impl.ConnectionTrigger;
import com.autostartstop.util.MiniMessageUtil;
import com.velocitypowered.api.event.EventManager;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.proxy.server.ServerInfo;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("StartOnConnectionTemplate")
class StartOnConnectionTemplateTest {

  @Mock ProxyServer proxy;
  @Mock EventManager eventManager;
  @Mock ServerManager serverManager;
  @Mock Player player;
  @Mock RegisteredServer server;
  @Mock ServerInfo serverInfo;

  private ServerPreConnectEvent event;
  private TemplateContext context;

  @BeforeEach
  void setUp() {
    when(proxy.getEventManager()).thenReturn(eventManager);
    when(server.getServerInfo()).thenReturn(serverInfo);
    when(serverInfo.getName()).thenReturn("survival");
    when(server.getPlayersConnected()).thenReturn(List.of());
    when(player.getUniqueId()).thenReturn(UUID.randomUUID());
    when(player.getUsername()).thenReturn("Steve");
    event = new ServerPreConnectEvent(player, server, null);
    context =
        TemplateContext.builder()
            .proxy(proxy)
            .plugin(this)
            .serverManager(serverManager)
            .variableResolver(new VariableResolver())
            .build();
  }

  private void connect(ConnectionMode mode, Map<String, Object> options) {
    Map<String, Object> rawConfig = new HashMap<>(options);
    rawConfig.put("servers", List.of("survival"));
    rawConfig.put("mode", mode.name().toLowerCase(java.util.Locale.ROOT));
    if (mode == ConnectionMode.WAITING_SERVER) {
      rawConfig.put("waiting_server", Map.of("server", "limbo"));
    }
    TemplateConfig config = new TemplateConfig();
    config.setRawConfig(rawConfig);
    StartOnConnectionTemplate.create(config, context).activate("permitted-start");

    ArgumentCaptor<Object> listener = ArgumentCaptor.forClass(Object.class);
    verify(eventManager).register(eq(this), listener.capture());
    ((ConnectionTrigger) listener.getValue()).onServerPreConnect(event);
  }

  // ========== Mode Parsing ==========

  @Nested
  @DisplayName("Mode parsing")
  class ModeParsing {

    @ParameterizedTest
    @EnumSource(
        value = ConnectionMode.class,
        names = {"DISCONNECT", "WAITING_SERVER"})
    @DisplayName("mode parsing is independent of the system locale")
    @ResourceLock("java.util.Locale.default")
    void modeParsingIgnoresSystemLocale(ConnectionMode mode) {
      Locale originalLocale = Locale.getDefault();
      try {
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        when(serverManager.isServerOnline("survival")).thenReturn(true);
        when(serverManager.getRegisteredServer("survival")).thenReturn(server);
        connect(mode, Map.of());

        // These modes deny initially, then explicitly allow an already-online target.
        verify(serverManager).getRegisteredServer("survival");
        assertTrue(event.getResult().isAllowed());
      } finally {
        Locale.setDefault(originalLocale);
      }
    }
  }

  // ========== Startup Permission ==========

  @Nested
  @DisplayName("Startup permission")
  class StartupPermission {

    @ParameterizedTest
    @EnumSource(ConnectionMode.class)
    @DisplayName("denied permission prevents target and waiting server startup in every mode")
    void deniedPermissionPreventsStartup(ConnectionMode mode) {
      when(player.hasPermission("servers.start.survival")).thenReturn(false);
      connect(mode, Map.of("start_permission", "servers.start.${connection.server.name}"));

      assertFalse(event.getResult().isAllowed());
      verify(serverManager, never()).startServer(anyString());
      verify(serverManager, never()).isServerOnline("limbo");
      verify(player)
          .disconnect(
              MiniMessageUtil.parse(
                  "<red>You don't have permission to start <gold>survival</gold>."));
      verify(player, never()).createConnectionRequest(any());
    }

    @ParameterizedTest
    @EnumSource(ConnectionMode.class)
    @DisplayName("joining an online server does not require startup permission in any mode")
    void onlineServerBypassesPermission(ConnectionMode mode) {
      when(serverManager.isServerOnline("survival")).thenReturn(true);
      if (mode != ConnectionMode.NONE) {
        when(serverManager.getRegisteredServer("survival")).thenReturn(server);
      }
      connect(mode, Map.of("start_permission", "servers.start.survival"));

      assertTrue(event.getResult().isAllowed());
      verify(player, never()).hasPermission(anyString());
      verify(player, never()).disconnect(any(Component.class));
      verify(serverManager, never()).startServer(anyString());
    }

    @ParameterizedTest
    @EnumSource(
        value = ConnectionMode.class,
        names = {"NONE", "DISCONNECT", "HOLD"})
    @DisplayName("granted startup permission proceeds with the configured connection mode")
    void grantedPermissionStartsServer(ConnectionMode mode) {
      when(player.hasPermission("servers.start.survival")).thenReturn(true);
      when(serverManager.startServer("survival"))
          .thenReturn(CompletableFuture.completedFuture(true));
      if (mode == ConnectionMode.HOLD) {
        // Offline during context creation and permission check, online after the start command.
        when(serverManager.isServerOnline("survival")).thenReturn(false, false, true);
        when(serverManager.getRegisteredServer("survival")).thenReturn(server);
      }
      connect(mode, Map.of("start_permission", "servers.start.${connection.server.name}"));

      verify(serverManager).startServer("survival");
      if (mode == ConnectionMode.HOLD) {
        assertTrue(event.getResult().isAllowed());
      }
    }

    @Test
    @DisplayName("omitting start_permission preserves unrestricted startup")
    void missingPermissionAllowsStartup() {
      when(serverManager.startServer("survival"))
          .thenReturn(CompletableFuture.completedFuture(true));
      connect(ConnectionMode.NONE, Map.of());

      verify(serverManager).startServer("survival");
      verify(player, never()).hasPermission(anyString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    @DisplayName("empty start_permission disables the check")
    void emptyPermissionDisablesCheck(String permission) {
      when(serverManager.startServer("survival"))
          .thenReturn(CompletableFuture.completedFuture(true));
      connect(ConnectionMode.NONE, Map.of("start_permission", permission));

      verify(serverManager).startServer("survival");
      verify(player, never()).hasPermission(anyString());
    }

    @Test
    @DisplayName("unresolved permission variables deny startup")
    void unresolvedPermissionDeniesStartup() {
      connect(ConnectionMode.NONE, Map.of("start_permission", "servers.start.${missing}"));

      assertFalse(event.getResult().isAllowed());
      verify(serverManager, never()).startServer(anyString());
      verify(player, never()).hasPermission(anyString());
    }

    @Test
    @DisplayName("denial message supports variables and MiniMessage formatting")
    void denialMessageSupportsVariables() {
      connect(
          ConnectionMode.NONE,
          Map.of(
              "start_permission", "servers.start",
              "permission_denied_message",
                  "<gold>${connection.player.name}: cannot start ${connection.server.name}."));

      verify(player).disconnect(MiniMessageUtil.parse("<gold>Steve: cannot start survival."));
    }
  }
}
