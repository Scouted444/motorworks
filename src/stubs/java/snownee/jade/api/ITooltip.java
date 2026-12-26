package snownee.jade.api;

import net.minecraft.network.chat.Component;

public interface ITooltip {
    default void add(Component text) {
    }
}
