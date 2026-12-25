/*
 * This file is part of lamp, licensed under the MIT License.
 *
 *  Copyright (c) Revxrsal <reflxction.github@gmail.com>
 *
 *  Permission is hereby granted, free of charge, to any person obtaining a copy
 *  of this software and associated documentation files (the "Software"), to deal
 *  in the Software without restriction, including without limitation the rights
 *  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *  copies of the Software, and to permit persons to whom the Software is
 *  furnished to do so, subject to the following conditions:
 *
 *  The above copyright notice and this permission notice shall be included in all
 *  copies or substantial portions of the Software.
 *
 *  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 *  SOFTWARE.
 */
package revxrsal.commands.bukkit.parameters;

import com.mojang.brigadier.StringReader;
import lombok.SneakyThrows;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;
import revxrsal.commands.bukkit.util.BukkitVersion;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

final class EntitySelectors {

    private EntitySelectors() {
    }

    /**
     * Selects entities using {@link Bukkit#selectEntities(CommandSender, String)}.
     * <p>
     * That always fails on Spigot 26.4.1 with a {@link NoSuchElementException}, because
     * it doesn't bind the context its parser needs. In that case, this parses the selector
     * the way earlier versions do, without checking the sender's permission. Otherwise,
     * defaults such as {@code @s} would only work for operators.
     */
    static @NotNull List<Entity> select(@NotNull CommandSender sender, @NotNull String selector) {
        try {
            return Bukkit.selectEntities(sender, selector);
        } catch (NoSuchElementException e) {
            return selectNatively(sender, selector);
        }
    }

    @SneakyThrows
    private static @NotNull List<Entity> selectNatively(@NotNull CommandSender sender, @NotNull String selector) {
        Class<?> argument = BukkitVersion.findNmsClass("commands.arguments.EntityArgument");
        Method parse = argument.getMethod("parse", StringReader.class, boolean.class, boolean.class);
        Method getBukkitEntity = BukkitVersion.findNmsClass("world.entity.Entity").getMethod("getBukkitEntity");
        StringReader reader = new StringReader(selector);
        List<Entity> entities = new ArrayList<>();
        try {
            Object parsed = parse.invoke(argument.getConstructor(boolean.class, boolean.class).newInstance(false, false),
                    reader, true, true);
            if (reader.canRead())
                throw new IllegalArgumentException(selector, new IllegalArgumentException("Unexpected text after the selector"));
            Object source = BukkitVersion.findOcbClass("command.VanillaCommandWrapper")
                    .getMethod("getListener", CommandSender.class).invoke(null, sender);
            Method findEntities = parsed.getClass().getMethod("findEntities", source.getClass());
            for (Object entity : (List<?>) findEntities.invoke(parsed, source))
                entities.add((Entity) getBukkitEntity.invoke(entity));
        } catch (InvocationTargetException e) {
            throw new IllegalArgumentException("Could not parse selector: " + selector, e.getCause());
        }
        return entities;
    }
}
