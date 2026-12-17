package com.autostartstop.condition.impl;

import com.autostartstop.PluginLogger;
import com.autostartstop.condition.Condition;
import com.autostartstop.condition.ConditionContext;
import com.autostartstop.condition.ConditionType;
import com.autostartstop.config.ConfigAccessor;
import com.autostartstop.context.ExecutionContext;
import com.autostartstop.context.VariableResolver;
import com.autostartstop.util.TargetResolver;
import com.velocitypowered.api.proxy.Player;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;

/** Checks whether a single player has a permission on the proxy. */
public class HasPermissionCondition implements Condition {
  private static final Logger logger = PluginLogger.get(HasPermissionCondition.class);

  private final String player;
  private final String permission;
  private final VariableResolver variableResolver;
  private final TargetResolver targetResolver;

  public HasPermissionCondition(
      String player,
      String permission,
      VariableResolver variableResolver,
      TargetResolver targetResolver) {
    this.player = player;
    this.permission = permission;
    this.variableResolver = variableResolver;
    this.targetResolver = targetResolver;
  }

  /** Creates a HasPermissionCondition from configuration. */
  public static HasPermissionCondition create(Map<String, Object> config, ConditionContext ctx) {
    ConfigAccessor accessor = new ConfigAccessor(config, "has_permission");
    return new HasPermissionCondition(
        accessor.requireString("player"),
        accessor.requireString("permission"),
        ctx.variableResolver(),
        ctx.targetResolver());
  }

  @Override
  public ConditionType getType() {
    return ConditionType.HAS_PERMISSION;
  }

  @Override
  public boolean evaluate(ExecutionContext context) {
    String resolvedPermission = variableResolver.resolve(permission, context);
    if (resolvedPermission == null
        || resolvedPermission.isBlank()
        || resolvedPermission.contains("${")
        || targetResolver == null) {
      return false;
    }

    Set<Player> players =
        targetResolver.resolvePlayersOnly(player, null, context, "has_permission");
    if (players.size() != 1) {
      logger.debug("has_permission: expected one player, resolved {}", players.size());
      return false;
    }

    Player resolvedPlayer = players.iterator().next();
    boolean result = resolvedPlayer.hasPermission(resolvedPermission);
    logger.debug(
        "has_permission: player '{}' permission '{}' -> {}",
        resolvedPlayer.getUsername(),
        resolvedPermission,
        result);
    return result;
  }

  public String getPlayer() {
    return player;
  }

  public String getPermission() {
    return permission;
  }
}
