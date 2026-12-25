package revxrsal.commands.bukkit.brigadier;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import lombok.SneakyThrows;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import revxrsal.commands.bukkit.util.BukkitVersion;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandleProxies;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * CraftBukkit 26.4 builds immutable parsing and suggestion trees from a full dispatcher.
 * Its node converter only accepts native argument, permission and suggestion wrappers.
 */
final class SpigotCommandBoxes {
    private final Constructor<?> commands;
    private final Constructor<?> permission;
    private final Method getSender;
    private final Method sync;
    private final Method serverOnly;

    SpigotCommandBoxes(Class<?> commands, Class<?> craftServer) throws ReflectiveOperationException {
        this.commands = commands.getConstructor(CommandDispatcher.class);
        permission = BukkitVersion.findOcbClass("command.BukkitCommandWrapper").getConstructor(craftServer, Command.class);
        getSender = BukkitVersion.findNmsClass("server.permissions.PermissionSetSupplier").getMethod("getBukkitSender");
        sync = craftServer.getMethod("syncCommands");
        serverOnly = BukkitVersion.findNmsClass("commands.suggestions.SuggestionProviders").getMethod("serverOnly",
                BukkitVersion.findNmsClass("commands.suggestions.ServerOnlyCustomSuggestion"));
    }

    @SneakyThrows
    CommandSender sender(Object source) {
        return source instanceof CommandSender ? (CommandSender) source : (CommandSender) getSender.invoke(source);
    }

    @SneakyThrows
    Command wrap(CommandNode<Object> root, Constructor<?> wrapper) {
        CommandDispatcher<Object> dispatcher = new CommandDispatcher<>();
        CommandNode<Object> copy = convert(root, new IdentityHashMap<>());
        dispatcher.getRoot().addChild(copy);
        Command command = (Command) wrapper.newInstance(commands.newInstance(dispatcher), copy);
        command.setPermission(null);
        return command;
    }

    // Copies the tree, since later registrations still merge into Lamp's original.
    // Flags share nodes, so convert each node once. Otherwise, every flag doubles the tree.
    @SuppressWarnings("unchecked")
    private CommandNode<Object> convert(CommandNode<Object> node, Map<CommandNode<Object>, CommandNode<Object>> converted)
            throws ReflectiveOperationException {
        CommandNode<Object> existing = converted.get(node);
        if (existing != null)
            return existing;
        ArgumentBuilder<Object, ?> builder;
        if (node instanceof ArgumentCommandNode) {
            ArgumentCommandNode<Object, ?> argument = (ArgumentCommandNode<Object, ?>) node;
            RequiredArgumentBuilder<Object, ?> result = RequiredArgumentBuilder.argument(node.getName(), nativeType(argument.getType()));
            if (argument.getCustomSuggestions() != null)
                result.suggests(suggestions(argument.getCustomSuggestions()));
            builder = result;
        } else {
            builder = node.createBuilder();
        }
        Command check = new Command(node.getName()) {
            @Override public boolean testPermissionSilent(CommandSender sender) {
                return node.canUse(sender);
            }

            @Override public boolean execute(CommandSender sender, String label, String[] args) {
                throw new UnsupportedOperationException("Permission check only");
            }
        };
        builder.requires((Predicate<Object>) permission.newInstance(Bukkit.getServer(), check));
        if (node.getCommand() != null)
            builder.executes(node.getCommand());
        for (CommandNode<Object> child : node.getChildren())
            builder.then(convert(child, converted));
        CommandNode<Object> result = builder.build();
        converted.put(node, result);
        return result;
    }

    @SuppressWarnings("unchecked")
    private SuggestionProvider<Object> suggestions(SuggestionProvider<Object> provider) throws ReflectiveOperationException {
        // ServerOnlyCustomSuggestion.generate adds a MinecraftServer before the Brigadier arguments.
        MethodHandle suggest = MethodHandles.lookup().unreflect(SuggestionProvider.class.getMethod(
                "getSuggestions", CommandContext.class, SuggestionsBuilder.class)).bindTo(provider);
        Object adapter = MethodHandleProxies.asInterfaceInstance(serverOnly.getParameterTypes()[0],
                MethodHandles.dropArguments(suggest, 0, Object.class));
        return (SuggestionProvider<Object>) serverOnly.invoke(null, adapter);
    }

    private static ArgumentType<?> nativeType(ArgumentType<?> type) throws ReflectiveOperationException {
        if (type instanceof StringArgumentType) {
            StringArgumentType.StringType mode = ((StringArgumentType) type).getType();
            String method = mode == StringArgumentType.StringType.SINGLE_WORD ? "word"
                    : mode == StringArgumentType.StringType.GREEDY_PHRASE ? "greedyString" : "string";
            return (ArgumentType<?>) argument("String").getMethod(method).invoke(null);
        }
        if (type instanceof BoolArgumentType)
            return (ArgumentType<?>) argument("Boolean").getMethod("bool").invoke(null);
        if (type instanceof IntegerArgumentType)
            return number(type, "Integer", "integer", int.class);
        if (type instanceof LongArgumentType)
            return number(type, "Long", "longArg", long.class);
        if (type instanceof DoubleArgumentType)
            return number(type, "Double", "doubleArg", double.class);
        if (type instanceof FloatArgumentType)
            return number(type, "Float", "floatArg", float.class);
        return type;
    }

    private static Class<?> argument(String name) {
        return BukkitVersion.findNmsClass("commands.arguments." + name + "Argument");
    }

    private static ArgumentType<?> number(ArgumentType<?> type, String name, String factory, Class<?> primitive)
            throws ReflectiveOperationException {
        return (ArgumentType<?>) argument(name).getMethod(factory, primitive, primitive).invoke(null,
                type.getClass().getMethod("getMinimum").invoke(type), type.getClass().getMethod("getMaximum").invoke(type));
    }

    @SneakyThrows
    void syncCommands() {
        sync.invoke(Bukkit.getServer());
    }
}
