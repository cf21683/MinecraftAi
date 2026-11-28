package com.minecraftai.fakeplayer;

import com.minecraftai.MinecraftAiMod;
import java.util.UUID;

/**
 * Fake Player 管理器占位（M0）。
 * <p>
 * M2 将实现基于服务端 {@code ServerPlayer} 仿真的伪玩家生成 / 销毁，
 * 以及显示名、皮肤等外观同步。
 */
public final class FakePlayerManager {
	public static final String DEFAULT_DISPLAY_NAME = "AI Partner";
	public static final UUID PLACEHOLDER_UUID = UUID.fromString("00000000-0000-4000-8000-00000000a100");

	private boolean spawned;
	private String displayName;

	public FakePlayerManager() {
		this.spawned = false;
		this.displayName = DEFAULT_DISPLAY_NAME;
		MinecraftAiMod.LOGGER.info(
			"FakePlayerManager placeholder ready (uuid={}, displayName={})",
			PLACEHOLDER_UUID,
			displayName
		);
	}

	/** M0 桩：不真正生成实体。 */
	public boolean spawn() {
		MinecraftAiMod.LOGGER.warn("FakePlayerManager.spawn() stub — deferred to M2");
		return false;
	}

	/** M0 桩。 */
	public boolean despawn() {
		spawned = false;
		return true;
	}

	public boolean isSpawned() {
		return spawned;
	}

	public String getDisplayName() {
		return displayName;
	}

	public void setDisplayName(String displayName) {
		this.displayName = displayName == null || displayName.isBlank() ? DEFAULT_DISPLAY_NAME : displayName;
	}

	public String describeStatus() {
		return spawned ? "spawned" : "not_spawned(stub)";
	}
}
