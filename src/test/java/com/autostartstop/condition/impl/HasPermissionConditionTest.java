package com.autostartstop.condition.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.autostartstop.condition.ConditionContext;
import com.autostartstop.condition.ConditionType;
import com.autostartstop.config.ConfigException;
import com.autostartstop.context.ExecutionContext;
import com.autostartstop.context.VariableResolver;
import com.autostartstop.util.TargetResolver;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("HasPermissionCondition")
class HasPermissionConditionTest {

  @Mock ProxyServer proxy;
  @Mock Player player;

  private ExecutionContext context;
  private ConditionContext conditionContext;

  @BeforeEach
  void setUp() {
    VariableResolver resolver = new VariableResolver();
    context = new ExecutionContext();
    conditionContext =
        ConditionContext.builder()
            .variableResolver(resolver)
            .targetResolver(new TargetResolver(resolver, proxy))
            .build();
  }

  private HasPermissionCondition create(String target, String permission) {
    return HasPermissionCondition.create(
        Map.of("player", target, "permission", permission), conditionContext);
  }

  // ========== Factory ==========

  @Nested
  @DisplayName("Factory")
  class Factory {

    @Test
    @DisplayName("create throws when player is missing or blank")
    void createThrowsWhenPlayerMissingOrBlank() {
      assertThrows(
          ConfigException.class,
          () ->
              HasPermissionCondition.create(
                  Map.of("permission", "servers.start"), conditionContext));
      assertThrows(ConfigException.class, () -> create(" ", "servers.start"));
    }

    @Test
    @DisplayName("create throws when permission is missing or blank")
    void createThrowsWhenPermissionMissingOrBlank() {
      assertThrows(
          ConfigException.class,
          () -> HasPermissionCondition.create(Map.of("player", "Steve"), conditionContext));
      assertThrows(ConfigException.class, () -> create("Steve", " "));
    }

    @Test
    @DisplayName("create preserves player and permission parameters")
    void createPreservesParameters() {
      HasPermissionCondition condition = create("${connection.player}", "servers.start");
      assertEquals("${connection.player}", condition.getPlayer());
      assertEquals("servers.start", condition.getPermission());
      assertEquals(ConditionType.HAS_PERMISSION, condition.getType());
    }
  }

  // ========== Permission Evaluation ==========

  @Nested
  @DisplayName("Permission evaluation")
  class PermissionEvaluation {

    @Test
    @DisplayName("true when a player resolved by name has permission")
    void trueWhenPlayerHasPermission() {
      when(proxy.getPlayer("Steve")).thenReturn(Optional.of(player));
      when(player.hasPermission("servers.start")).thenReturn(true);
      assertTrue(create("Steve", "servers.start").evaluate(context));
    }

    @Test
    @DisplayName("false when the player lacks permission")
    void falseWhenPlayerLacksPermission() {
      when(proxy.getPlayer("Steve")).thenReturn(Optional.of(player));
      when(player.hasPermission("servers.start")).thenReturn(false);
      assertFalse(create("Steve", "servers.start").evaluate(context));
    }

    @Test
    @DisplayName("resolves a player by UUID")
    void resolvesPlayerByUuid() {
      UUID uuid = UUID.fromString("12345678-1234-1234-1234-123456789abc");
      when(proxy.getPlayer(uuid.toString())).thenReturn(Optional.empty());
      when(proxy.getPlayer(uuid)).thenReturn(Optional.of(player));
      when(player.hasPermission("servers.start")).thenReturn(true);
      assertTrue(create(uuid.toString(), "servers.start").evaluate(context));
    }

    @Test
    @DisplayName("resolves a Player object and variables in the permission")
    void resolvesPlayerObjectAndPermissionVariables() {
      context.setVariable("connection.player", player);
      context.setVariable("connection.server.name", "survival");
      when(player.hasPermission("servers.start.survival")).thenReturn(true);
      assertTrue(
          create("${connection.player}", "servers.start.${connection.server.name}")
              .evaluate(context));
      verifyNoInteractions(proxy);
    }

    @Test
    @DisplayName("resolves a player name from a variable")
    void resolvesPlayerNameVariable() {
      context.setVariable("target", "Steve");
      when(proxy.getPlayer("Steve")).thenReturn(Optional.of(player));
      when(player.hasPermission("servers.start")).thenReturn(true);
      assertTrue(create("${target}", "servers.start").evaluate(context));
    }

    @Test
    @DisplayName("false when the player is missing or offline")
    void falseWhenPlayerNotFound() {
      assertFalse(create("Steve", "servers.start").evaluate(context));
      assertFalse(create("${missing}", "servers.start").evaluate(context));
      verifyNoInteractions(player);
    }

    @Test
    @DisplayName("false for unresolved or blank permission variables")
    void falseWhenPermissionUnresolvedOrBlank() {
      context.setVariable("blank", " ");
      assertFalse(create("Steve", "${missing}").evaluate(context));
      assertFalse(create("Steve", "${blank}").evaluate(context));
      verifyNoInteractions(player, proxy);
    }

    @Test
    @DisplayName("false when a player variable resolves to multiple players")
    void falseWhenMultiplePlayersResolved() {
      context.setVariable("targets", List.of(player, mock(Player.class)));
      assertFalse(create("${targets}", "servers.start").evaluate(context));
      verifyNoInteractions(player);
    }
  }
}
