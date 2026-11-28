package com.minecraftai.command;

import static net.minecraft.commands.Commands.literal;

import com.minecraftai.MinecraftAiMod;
import com.minecraftai.config.ModConfig;
import com.minecraftai.fakeplayer.FakePlayerManager;
import com.minecraftai.ipc.RuntimeIpcClient;
import com.mojang.brigadier.Command;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

/**
 * `/ai ...` 指令树。M1：{@code /ai status} 真实探测 Runtime。
 */
public final class AiCommands {
	private AiCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(
				literal("ai")
					.then(literal("status").executes(ctx -> status(ctx.getSource())))
			);
		});
		MinecraftAiMod.LOGGER.info("Registered /ai status");
	}

	private static int status(CommandSourceStack source) {
		RuntimeIpcClient ipc = MinecraftAiMod.getIpcClient();
		FakePlayerManager fake = MinecraftAiMod.getFakePlayerManager();
		ModConfig config = MinecraftAiMod.getConfig();

		boolean ok = ipc.refreshHealth();
		String message = String.format(
			"[MinecraftAi] milestone=M1 runtime=%s ipc=%s base=%s fakePlayer=%s prefixes=%s",
			ok ? "up" : "down",
			ipc.describeStatus(),
			config.runtimeHttpBase,
			fake.describeStatus(),
			config.chatPrefixes
		);

		if (ok) {
			source.sendSuccess(() -> Component.literal(message), false);
		} else {
			source.sendFailure(Component.literal(message));
			source.sendFailure(Component.literal(
				"[MinecraftAi] 无法连接 Runtime。请先启动 agent-runtime（npm start），并检查 config/minecraft_ai.json"
			));
		}
		return Command.SINGLE_SUCCESS;
	}
}
