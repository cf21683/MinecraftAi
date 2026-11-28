export interface ChatMessage {
  role: "system" | "user" | "assistant" | "tool";
  content: string;
  name?: string;
}

export interface Session {
  key: string;
  worldId: string;
  playerUuid: string;
  messages: ChatMessage[];
  updatedAt: number;
}

/**
 * 按 `worldId + playerUuid` 隔离的会话存根（M0：仅内存）。
 * M5/M8 将加入落盘与互动记忆。
 */
export class SessionStore {
  private readonly sessions = new Map<string, Session>();

  static key(worldId: string, playerUuid: string): string {
    return `${worldId}:${playerUuid}`;
  }

  getOrCreate(worldId: string, playerUuid: string): Session {
    const key = SessionStore.key(worldId, playerUuid);
    let session = this.sessions.get(key);
    if (!session) {
      session = {
        key,
        worldId,
        playerUuid,
        messages: [],
        updatedAt: Date.now(),
      };
      this.sessions.set(key, session);
    }
    return session;
  }

  append(worldId: string, playerUuid: string, message: ChatMessage): Session {
    const session = this.getOrCreate(worldId, playerUuid);
    session.messages.push(message);
    session.updatedAt = Date.now();
    return session;
  }

  size(): number {
    return this.sessions.size;
  }
}
