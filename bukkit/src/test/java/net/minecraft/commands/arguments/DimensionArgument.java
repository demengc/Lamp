package net.minecraft.commands.arguments;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

public class DimensionArgument {
    public static final DimensionArgument INSTANCE = new DimensionArgument();

    final ArgumentType<String> converted = StringArgumentType.word();

    private DimensionArgument() {
    }

    public ArgumentType<String> toBrigadier() {
        return converted;
    }
}
