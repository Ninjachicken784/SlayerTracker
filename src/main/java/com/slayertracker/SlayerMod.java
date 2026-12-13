package com.slayertracker;

import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.slayertracker.core.BlazeDrops;
import com.slayertracker.core.SlayerType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public class SlayerMod implements ClientModInitializer {
	private static Screen openNext;

	@Override
	public void onInitializeClient() {
		Config.load();
		Tracker.init();
		Hud.register();

		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (overlay) return;
			Tracker.onChat(message.getString());
			Tracker.onSackMessage(message);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Tracker.onDisconnect());
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Tracker.tick(client);
			// Opened on the next tick, otherwise closing the chat would close it too.
			if (openNext != null) {
				Screen screen = openNext;
				openNext = null;
				client.gui.setScreen(screen);
			}
		});
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> registerCommands(dispatcher));
	}

	// Not "/slayer", so that a server command with that name keeps working.
	private static void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(ClientCommands.literal("slayertracker")
				.executes(context -> {
					openNext = new MenuScreen();
					return 1;
				})
				.then(ClientCommands.literal("move").executes(context -> {
					openNext = new MoveScreen();
					return 1;
				}))
				.then(ClientCommands.literal("help").executes(context -> {
					say(context.getSource(), "Commands: move, add <item> <amount>, remove <item> <amount>, toggle, reset, resetdrops, price <item> <coins>, setxp <total>, xpbuff <percent>, debug");
					return 1;
				}))
				.then(ClientCommands.literal("resetdrops").executes(context -> {
					Config.get().dropCounts.clear();
					Config.get().bossKills.remove(SlayerType.BLAZE.name());
					Config.save();
					say(context.getSource(), "Blaze drops and kill count reset. Prices kept.");
					return 1;
				}))
				.then(dropCommand("add", 1))
				.then(dropCommand("remove", -1))
				.then(ClientCommands.literal("price")
						.then(ClientCommands.argument("item", StringArgumentType.word())
								.suggests((context, builder) -> {
									for (BlazeDrops.Item item : BlazeDrops.Item.values()) builder.suggest(item.id);
									return builder.buildFuture();
								})
								.then(ClientCommands.argument("coins", StringArgumentType.word()).executes(context -> {
									BlazeDrops.Item item = BlazeDrops.Item.fromId(StringArgumentType.getString(context, "item"));
									double coins = BlazeDrops.parseCoins(StringArgumentType.getString(context, "coins"));
									if (item == null || coins < 0) {
										say(context.getSource(), "Use it like: /slayertracker price highclass 250m");
										return 0;
									}
									Config.get().prices.put(item.name(), coins);
									Config.save();
									say(context.getSource(), item.display + " price set to " + BlazeDrops.shortNumber(coins) + ".");
									return 1;
								}))))
				.then(ClientCommands.literal("toggle").executes(context -> {
					Config.get().showHud = !Config.get().showHud;
					Config.save();
					say(context.getSource(), Config.get().showHud ? "GUI on." : "GUI off.");
					return 1;
				}))
				.then(ClientCommands.literal("reset").executes(context -> {
					Tracker.LOGIC.reset();
					say(context.getSource(), "Timing stats reset. Total XP kept.");
					return 1;
				}))
				.then(ClientCommands.literal("setxp")
						.then(ClientCommands.argument("total", LongArgumentType.longArg(0)).executes(context -> {
							SlayerType type = Tracker.LOGIC.currentType();
							if (type == null) {
								say(context.getSource(), "Start a slayer quest first, so I know which slayer this is.");
								return 0;
							}
							long total = LongArgumentType.getLong(context, "total");
							Config.get().setXp(type, total);
							say(context.getSource(), type.display + " total XP set to " + total + ".");
							return 1;
						})))
				.then(ClientCommands.literal("xpbuff")
						.then(ClientCommands.argument("percent", DoubleArgumentType.doubleArg(0, 500)).executes(context -> {
							double percent = DoubleArgumentType.getDouble(context, "percent");
							Config.get().xpBuffPercent = percent;
							Config.save();
							Tracker.LOGIC.setXpBuffPercent(percent);
							say(context.getSource(), "Slayer XP buff set to " + percent + "%.");
							return 1;
						})))
				.then(ClientCommands.literal("debug").executes(context -> {
					Minecraft mc = Minecraft.getInstance();
					mc.keyboardHandler.setClipboard(Tracker.debugText(mc));
					say(context.getSource(), "Debug text copied. Paste it where you need it.");
					return 1;
				})));
	}

	/** "add High Class Archfiend Dice 11" or "remove dice 2". The sign is 1 to add and -1 to remove. */
	private static LiteralArgumentBuilder<FabricClientCommandSource> dropCommand(String name, int sign) {
		return ClientCommands.literal(name)
				.then(ClientCommands.argument("item and amount", StringArgumentType.greedyString())
						.suggests((context, builder) -> {
							for (BlazeDrops.Item item : BlazeDrops.Item.values()) {
								if (item.display.toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase())) {
									builder.suggest(item.display);
								}
							}
							return builder.buildFuture();
						})
						.executes(context -> {
							BlazeDrops.Typed typed = BlazeDrops.parseTyped(
									StringArgumentType.getString(context, "item and amount"));
							if (typed == null) {
								say(context.getSource(), "Use it like: /slayertracker " + name + " High Class Archfiend Dice 11");
								return 0;
							}
							BlazeDrops drops = Tracker.blazeDrops();
							drops.set(typed.item(), drops.count(typed.item()) + sign * typed.amount());
							Config.save();
							say(context.getSource(), typed.item().display + " is now " + drops.count(typed.item()) + ".");
							return 1;
						}));
	}

	private static void say(FabricClientCommandSource source, String text) {
		source.sendFeedback(Component.literal("[Slayer Tracker] " + text));
	}
}
