package com.troll.megatrollmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class TrollCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("troll")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("toggle")
                .executes(ctx -> {
                    MegaTrollMod.TROLL_ENABLED = !MegaTrollMod.TROLL_ENABLED;
                    ctx.getSource().sendSuccess(() -> Component.literal("§e[MegaTroll] §fРежим троллинга: " +
                        (MegaTrollMod.TROLL_ENABLED ? "§aВКЛЮЧЁН" : "§cВЫКЛЮЧЕН")), true);
                    return 1;
                }))
            .then(Commands.literal("roulette")
                .then(Commands.argument("target", EntityArgument.player())
                    .executes(ctx -> {
                        ServerPlayer player = EntityArgument.getPlayer(ctx, "target");
                        TrollRouletteEngine.startRoulette(player, -1);
                        return 1;
                    })
                    .then(Commands.argument("id", IntegerArgumentType.integer(1, 25))
                        .executes(ctx -> {
                            ServerPlayer player = EntityArgument.getPlayer(ctx, "target");
                            int id = IntegerArgumentType.getInteger(ctx, "id");
                            TrollRouletteEngine.startRoulette(player, id - 1);
                            return 1;
                        }))))
            .then(Commands.literal("bomb")
                .then(Commands.argument("target", EntityArgument.player())
                    .executes(ctx -> {
                        TrollRouletteEngine.executeEvent(EntityArgument.getPlayer(ctx, "target"), 0);
                        return 1;
                    })))
            .then(Commands.literal("hammer")
                .then(Commands.argument("target", EntityArgument.player())
                    .executes(ctx -> {
                        TrollRouletteEngine.executeEvent(EntityArgument.getPlayer(ctx, "target"), 1);
                        return 1;
                    })))
            .then(Commands.literal("drone")
                .then(Commands.argument("target", EntityArgument.player())
                    .executes(ctx -> {
                        TrollRouletteEngine.executeEvent(EntityArgument.getPlayer(ctx, "target"), 2);
                        return 1;
                    })))
            .then(Commands.literal("rocket")
                .then(Commands.argument("target", EntityArgument.player())
                    .executes(ctx -> {
                        TrollRouletteEngine.executeEvent(EntityArgument.getPlayer(ctx, "target"), 3);
                        return 1;
                    })))
        );
    }
}