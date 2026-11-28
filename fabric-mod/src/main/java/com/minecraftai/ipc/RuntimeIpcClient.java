package com.minecraftai.ipc;

import com.minecraftai.MinecraftAiMod;

/**
 * Agent Runtime IPC 客户端桩（M0）。
 * <p>
 * 后续将实现 WebSocket / HTTP 握手与双向消息（见 {@code schemas/ipc.schema.json}）。
 * 默认连接 {@code ws://127.0.0.1:8787} 与 {@code http://127.0.0.1:8787/health}。
 */
public final class RuntimeIpcClient {
	public static final String DEFAULT_HTTP_BASE = "http://127.0.0.1:8787";
	public static final String DEFAULT_WS_URL = "ws://127.0.0.1:8787/ws";

	private final String httpBase;
	private final String wsUrl;
	private volatile boolean connected;

	public RuntimeIpcClient() {
		this(DEFAULT_HTTP_BASE, DEFAULT_WS_URL);
	}

	public RuntimeIpcClient(String httpBase, String wsUrl) {
		this.httpBase = httpBase;
		this.wsUrl = wsUrl;
		this.connected = false;
		MinecraftAiMod.LOGGER.info(
			"Runtime IPC client stub ready (http={}, ws={}) — connect() not implemented in M0",
			httpBase,
			wsUrl
		);
	}

	/** M0 桩：尚未真正连接 Runtime。 */
	public boolean connect() {
		MinecraftAiMod.LOGGER.warn("RuntimeIpcClient.connect() stub — no-op until M1");
		connected = false;
		return false;
	}

	public void disconnect() {
		connected = false;
	}

	public boolean isConnected() {
		return connected;
	}

	public String getHttpBase() {
		return httpBase;
	}

	public String getWsUrl() {
		return wsUrl;
	}

	/**
	 * 发送一条 IPC 消息（M0 桩）。
	 *
	 * @param type    消息类型，如 {@code handshake} / {@code chat} / {@code action_result}
	 * @param payload JSON 字符串载荷
	 * @return 是否入队成功（桩恒为 false）
	 */
	public boolean send(String type, String payload) {
		MinecraftAiMod.LOGGER.debug("IPC stub send type={} payloadLen={}", type, payload == null ? 0 : payload.length());
		return false;
	}

	public String describeStatus() {
		return connected ? "connected" : "disconnected(stub)";
	}
}
