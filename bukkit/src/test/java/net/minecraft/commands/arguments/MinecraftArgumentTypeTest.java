package net.minecraft.commands.arguments;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static revxrsal.commands.bukkit.brigadier.MinecraftArgumentType.*;

public class MinecraftArgumentTypeTest {

    public interface Wrapper {
        default ArgumentType<String> toBrigadier() {
            return StringArgumentType.word();
        }
    }

    @Test
    void convertsParameterizedArgumentsOnBothCreationPaths() throws Exception {
        assertThrows(IllegalArgumentException.class, ENTITY::get);
        assertEquals("single player", ENTITY.create(true, true).parse(new StringReader("")));
        assertEquals("multiple entities", ENTITY.createIfPresent(false, false).get().parse(new StringReader("")));
    }

    @Test
    void cachesConvertedDefaultsIncludingFallbackConstructors() {
        assertSame(UUID.get(), UUID.createIfPresent().get());
        assertTrue(UUID.<String>get() instanceof StringArgumentType);
        assertSame(TIME.getIfPresent().get(), TIME.create());
        assertTrue(TIME.<String>get() instanceof StringArgumentType);
    }

    @Test
    void usesTheNativeInstanceWhenThereIsOne() {
        assertSame(DimensionArgument.INSTANCE.converted, DIMENSION.get());
        assertSame(DIMENSION.get(), DIMENSION.create());
    }

    @Test
    void preservesDirectTypesAndRejectsInvalidConverters() {
        assertTrue(MESSAGE.<String>get() instanceof MessageArgument);
        assertFalse(COLOR.isSupported());
        assertFalse(COLOR.createIfPresent().isPresent());
        assertThrows(IllegalArgumentException.class, COLOR::get);
    }
}

class UuidArgument implements MinecraftArgumentTypeTest.Wrapper {}

class TimeArgument implements MinecraftArgumentTypeTest.Wrapper {
    private TimeArgument(int minimum) {
        assertEquals(0, minimum);
    }
}

class MessageArgument implements ArgumentType<String> {
    public String parse(StringReader reader) {
        return reader.readUnquotedString();
    }
}

class ColorArgument {
    public String toBrigadier() {
        return "invalid";
    }
}
