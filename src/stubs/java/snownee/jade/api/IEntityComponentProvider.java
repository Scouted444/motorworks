package snownee.jade.api;

import snownee.jade.api.config.IPluginConfig;

public interface IEntityComponentProvider extends IToggleableProvider {
    void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config);
}
