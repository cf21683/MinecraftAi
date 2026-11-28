package com.minecraftai.command;

import static net.minecraft.commands.Commands.literal;

import com.minecraftai.MinecraftAiMod;
import com.minecraftai.fakeplayer.FakePlayerManager;
import com.minecraftai.ipc.RuntimeIpcClient;
import com.mojang.brigadier.Command;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

/**
 * `/ai ...` 指令树。M0 仅实现 {@code /ai status} 桩。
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

		String message = String.format(
			"[MinecraftAi] status=ok milestone=M0 ipc=%s fakePlayer=%s",
			ipc.describeStatus(),
			fake.describeStatus()
		);

		source.sendSuccess(() -> Component.literal(message), false);
		return Command.SINGLE_SUCCESS;
	}
}
