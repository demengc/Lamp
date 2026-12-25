package revxrsal.commands.bukkit.brigadier;

import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import io.netty.buffer.Unpooled;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.command.CraftCommandMap;
import org.bukkit.craftbukkit.command.VanillaCommandWrapper;
import org.bukkit.craftbukkit.scheduler.CraftScheduler;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import revxrsal.commands.annotation.Command;
import revxrsal.commands.bukkit.BukkitLamp;
import revxrsal.commands.bukkit.actor.BukkitCommandActor;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import static org.mockito.Mockito.*;

// Runs against a real Spigot jar, see spigot-smoke.sh.
public final class SpigotSmoke {
    private int result;

    @Command("probe number")
    public void number(int value) {
        result = value;
    }

    @Command("probe name")
    public void name(String value) {}

    @Command("probe player")
    public void player(BukkitCommandActor actor, Player player) {}

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var server = mock(CraftServer.class);
        when(server.getBukkitVersion()).thenReturn(SharedConstants.getCurrentVersion().name() + "-R0.1-SNAPSHOT");
        when(server.getLogger()).thenReturn(Logger.getGlobal());
        Bukkit.setServer(server);
        var map = new CraftCommandMap(server);
        var field = CraftServer.class.getDeclaredField("commandMap");
        field.setAccessible(true);
        field.set(server, map);
        when(server.getCommandMap()).thenReturn(map);
        var scheduler = mock(CraftScheduler.class);
        when(server.getScheduler()).thenReturn(scheduler);
        var plugin = mock(JavaPlugin.class);
        when(plugin.getName()).thenReturn("Demo");
        when(plugin.getServer()).thenReturn(server);

        var sender = mock(CommandSender.class);
        var context = mock(ParseContext.class);
        when(context.getBukkitSender()).thenReturn(sender);
        var lamp = BukkitLamp.builder(plugin).build();
        var handler = new SpigotSmoke();
        lamp.register(handler);
        var registered = (VanillaCommandWrapper) map.getCommand("probe");
        if (registered == null || registered != map.getCommand("demo:probe"))
            throw new AssertionError(map.getKnownCommands());
        verify(scheduler).runTask(eq(plugin), any(Runnable.class));
        var parser = commands(registered).parseBox();
        for (String input : List.of("probe number 42", "probe name Steve", "probe player Steve"))
            parser.parse(input, context).unpack();

        var source = mock(CommandSourceStack.class);
        when(source.getBukkitSender()).thenReturn(sender);
        parser.parse("probe number 42", context).unpack().executeAll(source, (ctx, success, result) -> {});
        if (handler.result != 42)
            throw new AssertionError("Lamp handler did not execute");
        checkConversion(sender, context);
        System.out.println("Spigot smoke passed");
    }

    private static Commands commands(Object wrapper) throws Exception {
        var field = VanillaCommandWrapper.class.getDeclaredField("dispatcher");
        field.setAccessible(true);
        return (Commands) field.get(wrapper);
    }

    private static void checkConversion(CommandSender sender, ParseContext context) throws Exception {
        var boxes = new SpigotCommandBoxes(Commands.class, CraftServer.class);
        var suggestions = mock(SuggestionContext.class);
        when(suggestions.getBukkitSender()).thenReturn(sender);
        when(suggestions.server()).thenReturn(mock(MinecraftServer.class));
        var root = LiteralArgumentBuilder.literal("lamp").requires(s -> boxes.sender(s) == sender)
                .then(RequiredArgumentBuilder.argument("value", IntegerArgumentType.integer(1, 3))
                        .suggests((ctx, builder) -> {
                            if (boxes.sender(ctx.getSource()) != sender)
                                throw new AssertionError("Lost suggestion sender");
                            return builder.suggest("2").buildFuture();
                        }).executes(c -> 1)).build();
        var ctor = VanillaCommandWrapper.class.getConstructor(Commands.class, CommandNode.class);
        var commands = commands(boxes.wrap(root, ctor));
        commands.parseBox().parse("lamp 2", context).unpack();
        expectRejected(commands, "lamp 4", context);
        expectRejected(commands, "lamp 2", mock(ParseContext.class));
        var results = commands.suggestionBox().parse("lamp ", suggestions).computeSuggestions().get().getList();
        if (results.stream().noneMatch(s -> s.getText().equals("2")))
            throw new AssertionError(results);

        var types = new ArrayList<ArgumentType<?>>(List.of(
                StringArgumentType.string(), StringArgumentType.word(), StringArgumentType.greedyString(),
                BoolArgumentType.bool(), IntegerArgumentType.integer(), LongArgumentType.longArg(),
                FloatArgumentType.floatArg(), DoubleArgumentType.doubleArg()));
        for (var type : MinecraftArgumentType.values()) {
            if (type.isSupported())
                types.add(type.requiresParameters() ? type.create(true, true) : type.get());
        }
        for (var type : types) {
            var node = LiteralArgumentBuilder.literal("demo")
                    .then(RequiredArgumentBuilder.argument("value", type)).build();
            encode(((VanillaCommandWrapper) boxes.wrap(node, ctor)).vanillaCommand);
        }

        var shared = RequiredArgumentBuilder.argument("value", IntegerArgumentType.integer()).build();
        var diamond = LiteralArgumentBuilder.literal("demo").then(LiteralArgumentBuilder.literal("a").then(shared))
                .then(LiteralArgumentBuilder.literal("b").then(shared)).build();
        var converted = ((VanillaCommandWrapper) boxes.wrap(diamond, ctor)).vanillaCommand;
        if (converted.getChild("a").getChild("value") != converted.getChild("b").getChild("value"))
            throw new AssertionError("Shared node was duplicated");
    }

    // The server kicks players when it can't encode the command tree.
    private static void encode(CommandNode<CommandSourceStack> node) {
        var root = new RootCommandNode<CommandSourceStack>();
        root.addChild(node);
        var packet = new ClientboundCommandsPacket(root, mock(ClientboundCommandsPacket.NodeInspector.class));
        ClientboundCommandsPacket.STREAM_CODEC.encode(new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY), packet);
    }

    private static void expectRejected(Commands commands, String input, ParseContext context) throws Exception {
        try {
            commands.parseBox().parse(input, context).unpack();
            throw new AssertionError("Accepted " + input);
        } catch (CommandSyntaxException expected) {
            // Rejected by the native parser.
        }
    }
}
