export interface ProviderMessage {
  role: "system" | "user" | "assistant" | "tool";
  content: string;
}

export interface CompleteRequest {
  messages: ProviderMessage[];
  tools?: unknown[];
  temperature?: number;
}

export interface CompleteResponse {
  content: string;
  model: string;
  stub: boolean;
}

/**
 * OpenAI 兼容 Provider Adapter 桩（M0）。
 * API Key 仅从环境变量读取：`OPENAI_API_KEY`（或 `LLM_API_KEY`）。
 * `LLM_BASE_URL` / `LLM_MODEL` 可选。
 */
export class OpenAiCompatibleProvider {
  readonly baseUrl: string;
  readonly model: string;
  private readonly apiKey: string | undefined;

  constructor() {
    this.baseUrl = (process.env.LLM_BASE_URL ?? "https://api.openai.com/v1").replace(/\/$/, "");
    this.model = process.env.LLM_MODEL ?? "gpt-4o-mini";
    this.apiKey = process.env.OPENAI_API_KEY ?? process.env.LLM_API_KEY;
  }

  describe(): string {
    const keyState = this.apiKey ? "set" : "missing";
    return `openai-compatible model=${this.model} base=${this.baseUrl} apiKey=${keyState}`;
  }

  hasApiKey(): boolean {
    return Boolean(this.apiKey);
  }

  /**
   * M0 桩：不发起真实 HTTP；有 Key 时也只返回占位回复。
   * M6 起实现 `POST {baseUrl}/chat/completions`。
   */
  async complete(req: CompleteRequest): Promise<CompleteResponse> {
    const lastUser = [...req.messages].reverse().find((m) => m.role === "user");
    return {
      content: `[M1] 已收到：${lastUser?.content ?? "(empty)"}。（LLM 真实调用将在后续里程碑接入；当前为人设会话桩回复）`,
      model: this.model,
      stub: true,
    };
  }
}
