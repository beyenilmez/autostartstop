package com.autostartstop.condition;

import com.autostartstop.config.SettingsConfig;
import com.autostartstop.context.VariableResolver;
import com.autostartstop.server.ServerManager;
import com.autostartstop.util.TargetResolver;

/** Context object that provides all dependencies needed by condition factories. */
public record ConditionContext(
    VariableResolver variableResolver,
    ServerManager serverManager,
    SettingsConfig settings,
    TargetResolver targetResolver) {
  public ConditionContext(
      VariableResolver variableResolver, ServerManager serverManager, SettingsConfig settings) {
    this(variableResolver, serverManager, settings, null);
  }

  /** Creates a builder for constructing a ConditionContext. */
  public static Builder builder() {
    return new Builder();
  }

  public static class Builder {
    private VariableResolver variableResolver;
    private ServerManager serverManager;
    private SettingsConfig settings;
    private TargetResolver targetResolver;

    public Builder variableResolver(VariableResolver variableResolver) {
      this.variableResolver = variableResolver;
      return this;
    }

    public Builder serverManager(ServerManager serverManager) {
      this.serverManager = serverManager;
      return this;
    }

    public Builder settings(SettingsConfig settings) {
      this.settings = settings;
      return this;
    }

    public Builder targetResolver(TargetResolver targetResolver) {
      this.targetResolver = targetResolver;
      return this;
    }

    public ConditionContext build() {
      return new ConditionContext(variableResolver, serverManager, settings, targetResolver);
    }
  }
}
