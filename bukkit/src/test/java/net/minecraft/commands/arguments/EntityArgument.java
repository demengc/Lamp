package net.minecraft.commands.arguments;

import com.mojang.brigadier.arguments.ArgumentType;

public class EntityArgument {
    private final boolean single;
    private final boolean playersOnly;

    private EntityArgument(boolean single, boolean playersOnly) {
        this.single = single;
        this.playersOnly = playersOnly;
    }

    public ArgumentType<String> toBrigadier() {
        return reader -> (single ? "single " : "multiple ") + (playersOnly ? "player" : "entities");
    }
}
