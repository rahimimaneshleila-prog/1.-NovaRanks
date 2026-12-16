package com.nova.ranks.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.nova.ranks.NovaMenu;
import com.nova.ranks.data.RankData;
import com.nova.ranks.data.RankStore;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public final class NovaCommands {
    private NovaCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("nova").requires(s -> s.hasPermission(2))
            .executes(c -> {
                if (c.getSource().getEntity() instanceof ServerPlayer player) {
                    player.openMenu(new SimpleMenuProvider((id, inv, p) -> new NovaMenu(id, inv),
                        Component.literal("NOVA Ranks")));
                    return 1;
                }
                c.getSource().sendFailure(Component.literal("Run this command in-game."));
                return 0;
            })
            .then(Commands.literal("rank")
                .then(Commands.literal("create")
                    .then(Commands.argument("name", StringArgumentType.word())
                        .then(Commands.argument("prefix", StringArgumentType.greedyString()).executes(c -> {
                            String name = key(StringArgumentType.getString(c, "name"));
                            String prefix = StringArgumentType.getString(c, "prefix");
                            if (RankStore.ranks().containsKey(name)) return fail(c.getSource(), "Rank already exists.");
                            RankStore.ranks().put(name, new RankData(name, prefix, "white"));
                            RankStore.save(c.getSource().getServer());
                            return ok(c.getSource(), "Created rank " + name);
                        }))))
                .then(Commands.literal("delete").then(Commands.argument("name", StringArgumentType.word()).executes(c -> {
                    String name = key(StringArgumentType.getString(c, "name"));
                    if (name.equals("default")) return fail(c.getSource(), "Default rank cannot be deleted.");
                    if (RankStore.ranks().remove(name) == null) return fail(c.getSource(), "Unknown rank.");
                    RankStore.assignments().replaceAll((uuid, rank) -> rank.equalsIgnoreCase(name) ? "default" : rank);
                    RankStore.ranks().values().forEach(r -> {
                        if (r.parent != null && r.parent.equalsIgnoreCase(name)) r.parent = "";
                    });
                    RankStore.save(c.getSource().getServer());
                    return ok(c.getSource(), "Deleted rank " + name);
                })))
                .then(Commands.literal("id").then(Commands.argument("rank", StringArgumentType.word()).executes(c -> {
                    RankData rank = RankStore.findRank(StringArgumentType.getString(c, "rank"));
                    if (rank == null) return fail(c.getSource(), "Unknown rank.");
                    Component line = Component.literal(rank.name + " ID: " + rank.id)
                        .withStyle(style -> style.withColor(0x55FFFF)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, rank.id))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy rank ID"))));
                    c.getSource().sendSuccess(() -> line, false);
                    return 1;
                })))
                .then(Commands.literal("list").executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal("Ranks — click a line to copy its ID:"), false);
                    RankStore.ranks().forEach((key, rank) -> {
                        Component line = Component.literal(rank.name + " [" + rank.id + "]")
                            .withStyle(style -> style.withColor(0x55FFFF)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, rank.id))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to copy rank ID"))));
                        c.getSource().sendSuccess(() -> line, false);
                    });
                    return 1;
                })))
            .then(Commands.literal("player")
                .then(Commands.literal("set")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("rank", StringArgumentType.word())
                            .then(Commands.argument("days", IntegerArgumentType.integer(1, 3650).executes(c ->
                                assign(c.getSource(), EntityArgument.getPlayer(c, "player"),
                                    StringArgumentType.getString(c, "rank"), IntegerArgumentType.getInteger(c, "days"))))))))
                .then(Commands.literal("setid")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("rankId", StringArgumentType.word())
                            .then(Commands.argument("days", IntegerArgumentType.integer(1, 3650).executes(c ->
                                assign(c.getSource(), EntityArgument.getPlayer(c, "player"),
                                    StringArgumentType.getString(c, "rankId"), IntegerArgumentType.getInteger(c, "days"))))))))
                .then(Commands.literal("remove").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "player");
                    RankStore.assignments().remove(p.getUUID());
                    RankStore.expirations().remove(p.getUUID());
                    RankStore.save(c.getSource().getServer());
                    return ok(c.getSource(), "Reset rank for " + p.getGameProfile().getName());
                }))))
            .then(Commands.literal("permission")
                .then(Commands.literal("group")
                    .then(Commands.argument("rank", StringArgumentType.word())
                        .then(Commands.literal("add").then(Commands.argument("node", StringArgumentType.word()).executes(c ->
                            editGroupPermission(c.getSource(), StringArgumentType.getString(c, "rank"), StringArgumentType.getString(c, "node"), true))))
                        .then(Commands.literal("remove").then(Commands.argument("node", StringArgumentType.word()).executes(c ->
                            editGroupPermission(c.getSource(), StringArgumentType.getString(c, "rank"), StringArgumentType.getString(c, "node"), false))))
                        .then(Commands.literal("list").executes(c -> {
                            RankData r = RankStore.ranks().get(key(StringArgumentType.getString(c, "rank")));
                            if (r == null) return fail(c.getSource(), "Unknown rank.");
                            return ok(c.getSource(), "Permissions for " + r.name + ": " + String.join(", ", r.permissions));
                        }))
                        .then(Commands.literal("parent").then(Commands.argument("parent", StringArgumentType.word()).executes(c -> {
                            String child = key(StringArgumentType.getString(c, "rank"));
                            String parent = key(StringArgumentType.getString(c, "parent"));
                            RankData r = RankStore.ranks().get(child);
                            if (r == null || !RankStore.ranks().containsKey(parent)) return fail(c.getSource(), "Unknown rank or parent.");
                            if (child.equals(parent) || createsCycle(child, parent)) return fail(c.getSource(), "That parent would create an inheritance cycle.");
                            r.parent = parent;
                            RankStore.save(c.getSource().getServer());
                            return ok(c.getSource(), child + " now inherits " + parent);
                        })))))
                .then(Commands.literal("player")
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.literal("add").then(Commands.argument("node", StringArgumentType.word()).executes(c ->
                            editPlayerPermission(c.getSource(), EntityArgument.getPlayer(c, "player"), StringArgumentType.getString(c, "node"), true))))
                        .then(Commands.literal("remove").then(Commands.argument("node", StringArgumentType.word()).executes(c ->
                            editPlayerPermission(c.getSource(), EntityArgument.getPlayer(c, "player"), StringArgumentType.getString(c, "node"), false))))
                        .then(Commands.literal("list").executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                            Set<String> nodes = RankStore.playerPermissions().getOrDefault(p.getUUID(), Set.of());
                            return ok(c.getSource(), "Direct permissions for " + p.getGameProfile().getName() + ": " + String.join(", ", nodes));
                        }))))
                .then(Commands.literal("check").then(Commands.argument("player", EntityArgument.player())
                    .then(Commands.argument("node", StringArgumentType.word()).executes(c -> {
                        ServerPlayer p = EntityArgument.getPlayer(c, "player");
                        String node = StringArgumentType.getString(c, "node");
                        boolean allowed = RankStore.hasPermission(p.getUUID(), node);
                        return ok(c.getSource(), p.getGameProfile().getName() + " -> " + node + " = " + (allowed ? "TRUE" : "FALSE"));
                    })))))
            .then(Commands.literal("effect").then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("effect", StringArgumentType.word())
                    .then(Commands.argument("level", IntegerArgumentType.integer(1, 255))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 86400)).executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                            String raw = StringArgumentType.getString(c, "effect");
                            ResourceLocation id = ResourceLocation.tryParse(raw.contains(":") ? raw : "minecraft:" + raw);
                            MobEffect effect = id == null ? null : BuiltInRegistries.MOB_EFFECT.getOptional(id).orElse(null);
                            if (effect == null) return fail(c.getSource(), "Unknown potion effect.");
                            int level = IntegerArgumentType.getInteger(c, "level");
                            int seconds = IntegerArgumentType.getInteger(c, "seconds");
                            p.addEffect(new MobEffectInstance(effect, seconds * 20, level - 1));
                            return ok(c.getSource(), "Applied " + raw + " to " + p.getGameProfile().getName());
                        })))))));
    }

    private static int assign(CommandSourceStack source, ServerPlayer player, String rankKeyOrId, int days) {
        RankData rank = RankStore.findRank(rankKeyOrId);
        if (rank == null) return fail(source, "Unknown rank name or ID.");
        RankStore.assignments().put(player.getUUID(), rank.name.toLowerCase(Locale.ROOT));
        if (days > 0) RankStore.expirations().put(player.getUUID(),
            System.currentTimeMillis() + days * 86_400_000L);
        else RankStore.expirations().remove(player.getUUID());
        RankStore.save(source.getServer());
        return ok(source, "Assigned " + rank.name + " to " + player.getGameProfile().getName()
            + (days > 0 ? " for " + days + " day(s)." : " permanently."));
    }

    private static int editGroupPermission(CommandSourceStack source, String rankName, String rawNode, boolean add) {
        RankData rank = RankStore.ranks().get(key(rankName));
        if (rank == null) return fail(source, "Unknown rank.");
        String node = key(rawNode);
        if (add) rank.permissions.add(node); else rank.permissions.remove(node);
        RankStore.save(source.getServer());
        return ok(source, (add ? "Added " : "Removed ") + node + (add ? " to " : " from ") + rank.name);
    }

    private static int editPlayerPermission(CommandSourceStack source, ServerPlayer player, String rawNode, boolean add) {
        Set<String> nodes = RankStore.playerPermissions().computeIfAbsent(player.getUUID(), id -> new LinkedHashSet<>());
        String node = key(rawNode);
        if (add) nodes.add(node); else nodes.remove(node);
        RankStore.save(source.getServer());
        return ok(source, (add ? "Added " : "Removed ") + node + (add ? " to " : " from ") + player.getGameProfile().getName());
    }

    private static boolean createsCycle(String child, String proposedParent) {
        Set<String> seen = new LinkedHashSet<>();
        String current = proposedParent;
        while (current != null && !current.isBlank() && seen.add(current)) {
            if (current.equals(child)) return true;
            RankData r = RankStore.ranks().get(current);
            current = r == null ? "" : r.parent;
        }
        return false;
    }

    private static String key(String value) { return value.trim().toLowerCase(Locale.ROOT); }
    private static int ok(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal("§a[NOVA] §f" + message), true);
        return 1;
    }
    private static int fail(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal("§c[NOVA] " + message));
        return 0;
    }
}
