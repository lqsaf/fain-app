// Рассылка новых новостей FAIN в UnifiedPush endpoints.
// Без собственного сервера: реестр endpoints — открытые issues репозитория
// с заголовком, начинающимся на "push-endpoint"; состояние рассылки лежит
// в push_state.json на отдельной ветке push-state (main защищён правилами).
import { readFileSync, writeFileSync } from "node:fs";

const NEWS_URL = process.env.NEWS_URL || "https://free-autonomy-harness.github.io/fain/data/news.json";
const ENDPOINTS_FILE = process.env.ENDPOINTS_FILE || "endpoints.txt";
const STATE_FILE = process.env.STATE_FILE || "push_state.json";
const MAX_SENDS = Number(process.env.MAX_SENDS || 3);
const MAX_STATE_IDS = 200;
const FRESH_WINDOW_MS = 3 * 24 * 60 * 60 * 1000;
const REQUEST_TIMEOUT_MS = 15000;

function loadState() {
  try {
    return JSON.parse(readFileSync(STATE_FILE, "utf8"));
  } catch {
    return null;
  }
}

function writeState(sentIds) {
  const state = { version: 1, sent_ids: [...new Set(sentIds)].slice(-MAX_STATE_IDS) };
  writeFileSync(STATE_FILE, JSON.stringify(state, null, 2) + "\n");
}

function loadEndpoints() {
  try {
    return [...new Set(
      readFileSync(ENDPOINTS_FILE, "utf8")
        .split(/\s+/)
        .map(line => line.trim())
        .filter(line => line.startsWith("http"))
    )];
  } catch {
    return [];
  }
}

async function fetchNews() {
  const response = await fetch(NEWS_URL, {
    headers: { "User-Agent": "fain-push-bot/1.0", Accept: "application/json" },
    signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS)
  });
  if (!response.ok) throw new Error(`news.json: HTTP ${response.status}`);
  const data = await response.json();
  if (!data || !Array.isArray(data.items)) throw new Error("news.json: некорректный формат");
  return data.items;
}

function isPostable(item) {
  return Boolean(item && typeof item.id === "string" && item.id && typeof item.title === "string");
}

function buildPayload(item) {
  return {
    version: 1,
    id: item.id,
    title: String(item.title_ru || item.title).slice(0, 200),
    body: String(item.summary_ru || item.summary || "").slice(0, 300)
  };
}

async function sendToEndpoint(endpoint, payload) {
  const response = await fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json", "User-Agent": "fain-push-bot/1.0" },
    body: JSON.stringify(payload),
    signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS)
  });
  return response.ok;
}

async function main() {
  const now = Date.now();
  const items = (await fetchNews()).filter(isPostable);
  const state = loadState();

  // Первый запуск: запоминаем текущую ленту, ничего не отправляем.
  if (!state) {
    writeState(items.map(item => item.id));
    console.log(`bootstrap: ${items.length} item помечены, отправка не выполнялась`);
    return;
  }

  const sent = new Set(Array.isArray(state.sent_ids) ? state.sent_ids : []);
  const fresh = items
    .filter(item => !sent.has(item.id))
    .filter(item => {
      const timestamp = Date.parse(item.publishedAt);
      return Number.isNaN(timestamp) || now - timestamp <= FRESH_WINDOW_MS;
    })
    .sort((a, b) => Date.parse(a.publishedAt) - Date.parse(b.publishedAt))
    .slice(-MAX_SENDS);

  const endpoints = loadEndpoints();
  let delivered = 0;
  let failed = 0;

  if (fresh.length > 0 && endpoints.length > 0) {
    for (const item of fresh) {
      const payload = buildPayload(item);
      for (const endpoint of endpoints) {
        const host = new URL(endpoint).host;
        try {
          if (await sendToEndpoint(endpoint, payload)) {
            delivered++;
          } else {
            failed++;
            console.warn(`push ${item.id} -> ${host}: ответ не 2xx`);
          }
        } catch (error) {
          failed++;
          console.warn(`push ${item.id} -> ${host}: ${error?.name || "ошибка сети"}`);
        }
      }
    }
  }

  console.log(
    `отправлено ${delivered}, ошибок ${failed}, новых item ${fresh.length}, endpoints ${endpoints.length}`
  );

  // Неудачные доставки не повторяем бесконечно: item считается обработанным.
  writeState([...sent, ...fresh.map(item => item.id)]);
}

main().catch(error => {
  console.error("push: ошибка", error?.message || error);
  process.exit(1);
});
