import { readFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

export interface PersonaAppearance {
  display_name: string;
  skin: string;
}

export interface Persona {
  id: string;
  name: string;
  style: string;
  backstory: string;
  taboos: string[];
  language: string;
  appearance: PersonaAppearance;
  /** 注入 LLM 的 system 人设全文（M0 由字段拼装）。 */
  systemPrompt: string;
}

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../..");

/**
 * 极简 TOML 子集解析（仅支持本仓库 persona/*.toml 的扁平 + appearance 表）。
 * M4 可替换为正式 TOML 库。
 */
function parseSimpleToml(text: string): Record<string, unknown> {
  const result: Record<string, unknown> = {};
  let section = "";
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.replace(/#.*$/, "").trim();
    if (!line) continue;
    const sectionMatch = line.match(/^\[([^\]]+)\]$/);
    if (sectionMatch) {
      section = sectionMatch[1]!;
      if (!(section in result)) result[section] = {};
      continue;
    }
    const kv = line.match(/^([A-Za-z0-9_]+)\s*=\s*(.+)$/);
    if (!kv) continue;
    const key = kv[1]!;
    let value: unknown = kv[2]!.trim();
    if (typeof value === "string") {
      if (value.startsWith('"') && value.endsWith('"')) {
        value = value.slice(1, -1);
      } else if (value.startsWith("[") && value.endsWith("]")) {
        value = value
          .slice(1, -1)
          .split(",")
          .map((s) => s.trim().replace(/^"|"$/g, ""))
          .filter(Boolean);
      }
    }
    if (section) {
      (result[section] as Record<string, unknown>)[key] = value;
    } else {
      result[key] = value;
    }
  }
  return result;
}

/** 加载 `persona/<id>.toml`；缺失时回退内置默认。 */
export async function loadPersona(id: string): Promise<Persona> {
  const file = path.join(ROOT, "persona", `${id}.toml`);
  try {
    const raw = await readFile(file, "utf8");
    const data = parseSimpleToml(raw);
    const appearance = (data.appearance ?? {}) as Record<string, string>;
    const name = String(data.name ?? id);
    const style = String(data.style ?? "");
    const backstory = String(data.backstory ?? "");
    const taboos = Array.isArray(data.taboos) ? (data.taboos as string[]) : [];
    const language = String(data.language ?? "zh-CN");
    const persona: Persona = {
      id,
      name,
      style,
      backstory,
      taboos,
      language,
      appearance: {
        display_name: String(appearance.display_name ?? name),
        skin: String(appearance.skin ?? "default"),
      },
      systemPrompt: [
        `你是 Minecraft 多人服上的 AI 伙伴「${name}」。`,
        style ? `语气风格：${style}` : "",
        backstory ? `背景：${backstory}` : "",
        taboos.length ? `禁忌：${taboos.join("；")}` : "",
        `回复语言：${language}`,
      ]
        .filter(Boolean)
        .join("\n"),
    };
    console.log(`[persona] loaded ${file}`);
    return persona;
  } catch {
    console.warn(`[persona] missing ${file}, using built-in default`);
    return {
      id: "default",
      name: "AI Partner",
      style: "友好、简洁",
      backstory: "M0 脚手架默认人设",
      taboos: [],
      language: "zh-CN",
      appearance: { display_name: "AI Partner", skin: "default" },
      systemPrompt: "你是 Minecraft 多人服上的 AI 伙伴。",
    };
  }
}
