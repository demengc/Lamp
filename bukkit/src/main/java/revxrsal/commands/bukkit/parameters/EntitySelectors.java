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
     * Spigot 26.4.1 parses the selector without binding the parse context that the
     * native argument requires, which fails with a {@link NoSuchElementException}.
     * In that case, this binds one and tries again.
     */
    static @NotNull List<Entity> select(@NotNull CommandSender sender, @NotNull String selector) {
        try {
            return Bukkit.selectEntities(sender, selector);
        } catch (NoSuchElementException e) {
            return selectWithParseContext(sender, selector);
        }
    }

    @SneakyThrows
    private static @NotNull List<Entity> selectWithParseContext(@NotNull CommandSender sender, @NotNull String selector) {
        Class<?> parseContext = BukkitVersion.findNmsClass("commands.ParseContext");
        Method run = BukkitVersion.findNmsClass("commands.CommandBox")
                .getDeclaredMethod("runWithParseContext", Runnable.class, parseContext);
        run.setAccessible(true);
        List<Entity> entities = new ArrayList<>();
        try {
            Object source = BukkitVersion.findOcbClass("command.VanillaCommandWrapper")
                    .getMethod("getListener", CommandSender.class).invoke(null, sender);
            Object context = parseContext.getMethod("of", BukkitVersion.findNmsClass("commands.CommandSourceStack"))
                    .invoke(null, source);
            run.invoke(null, (Runnable) () -> entities.addAll(Bukkit.selectEntities(sender, selector)), context);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
        return entities;
    }
}
