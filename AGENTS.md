# AGENTS.md — Fain (Android)

Инструкции для ИИ-агентов и разработчиков, поддерживающих этот продукт.
Этот файл — единственный источник правды для агентов. Не плодите копии
(`CLAUDE.md`, `.cursor/rules` и т.п.) — они разойдутся с этим.

## TL;DR

FAIN for Android — полностью нативное приложение (Kotlin + Jetpack Compose,
single-activity) с лентой AI-новостей в терминальном стиле fain.
Данные читаются из `data/news.json` сайта
`https://free-autonomy-harness.github.io/fain/` по HTTPS.
Бэкенда у приложения нет: серверный конвейер живёт в веб-репозитории.

**Жёсткое правило: никакого WebView, HTML/CSS-интерфейса, iframe и
веб-обёрток.** Интерфейс реализуется только нативными средствами Compose.
Если для элемента есть нативное решение — используется оно.

## Порядок работы: только ветки и pull request (ОБЯЗАТЕЛЬНО)

1. **Никогда не коммитить и не пушить напрямую в `main`.** В `main` стоит
   ruleset `main protection`: обязательный PR, обязательная зелёная проверка
   `build-and-test`, запрет force-push и удаления ветки. Bypass-акторов нет.
2. Перед любыми изменениями: `git checkout main && git pull --ff-only`,
   затем новая ветка `type/short-slug` (`fix/…`, `feat/…`, `refactor/…`, `docs/…`).
3. Все коммиты задачи — только в своей ветке, логическими коммитами в стиле
   репозитория: короткий английский imperative, один коммит = одна мысль.
4. Перед PR обязательна локальная проверка: минимум
   `:app:testDebugUnitTest` + `:app:assembleDebug`; для релизных изменений
   также `:app:lintDebug` + `:app:assembleRelease`. На PR дополнительно
   гоняется CI (`.github/workflows/ci.yml`) — мерж только с зелёным CI.
5. PR создаётся в `main` через `gh pr create`: заголовок — суть изменения,
   в описании — что сделано, чем проверено, влияет ли на версию/релиз.
   Бамп версии делается в ветке PR, но **тег до мержа не ставится**.
6. После мержа: `gh pr merge <n> --merge --delete-branch`, `main` подтянуть,
   локальную ветку удалить.
7. Релиз — только после мержа: тег `vX.Y.Z` ставится на коммит в `main`
   и пушится (см. «Релизный процесс»).

## Репозитории и внешние связи

| Что | Где | Зачем |
|---|---|---|
| Этот репозиторий (приложение) | `github.com/lqsaf/fain-app` | Android APK, релизы, проверка обновлений |
| Веб-версия FAIN | `github.com/free-autonomy-harness/fain` → `free-autonomy-harness.github.io/fain/` | Источник `data/news.json`; серверный конвейер RSS/NVIDIA/Telegram; эталон дизайна |
| Зеркало релизов | `github.com/lqsaf/fain` | Релизные APK дублируются туда workflow-ом (старый репозиторий, живёт отдельно) |

Контракт приложения с вебом — **только чтение `data/news.json`**.
Веб-контракта темы/JS больше нет: WebView удалён вместе с JS-бриджем.

### Формат news.json (не ломать без синхронной правки веб-репозитория)

```json
{
  "updated_at": "ISO-8601 | null",
  "sources": ["OpenAI", "…"],
  "items": [{
    "id": "fain_<hash>", "title": "оригинал", "title_ru": "перевод",
    "url": "https://…", "source": "…", "publishedAt": "ISO-8601",
    "summary": "оригинал", "summary_ru": "перевод", "analysis": "ИИ-анализ",
    "lang": "en|ru", "tag": "необязательный"
  }]
}
```

Пустая лента-сид: `{"updated_at": null, "sources": [], "items": []}`.
`id`, `url`, `publishedAt`, `lang` не меняются при переводе.

## Карта кода

Один модуль `:app`, пакет `cc.liqs.fain`:

| Файл | Что внутри |
|---|---|
| `MainActivity.kt` | Единственная Activity: edge-to-edge, тема, системные бары, проверка обновлений. |
| `FainApp.kt` | Двухэкранная навигация (`Feed`/`Settings`) + `BackHandler`. |
| `FainServices.kt` | Ручной Service Locator: `SettingsStore`, `NewsRepository`. |
| `data/model/NewsModels.kt` | `NewsItem`, `NewsFeed`, `CachedFeed`, lenient-сериализатор id. |
| `data/model/UserSettings.kt` | `UserSettings`, `FainTheme`, `FainLanguage`, `CustomColors`, `HexColor`. |
| `data/local/SettingsStore.kt` | SharedPreferences: тема, язык, шрифт, ASCII, масштаб интерфейса, пользовательские цвета. |
| `data/local/ReadIdsStore.kt` | Прочитанные id с TTL 30 дней. |
| `data/local/NewsCacheStore.kt` | JSON-файл кэша ленты в `filesDir` (atomic write). |
| `data/remote/NewsApi.kt` | `HttpURLConnection`: GET news.json, таймауты, ручные редиректы. |
| `data/NewsRepository.kt` | Кэш + сеть + слияние + `Result`, без исключений наружу. |
| `domain/NewsParser.kt` | Разбор news.json: корень с `items`, некорректные item пропускаются. |
| `domain/NewsMerger.kt` | Слияние по id, TTL 30 дней, сортировка, чистка read ids. |
| `domain/TimeBuckets.kt` | Группы «сегодня/вчера/неделя/месяц». |
| `domain/RelativeTime.kt` | Относительное время + русская плюрализация. |
| `domain/AsciiWaves.kt` | Математика боковых ASCII-синусоид (чистая, тестируемая). |
| `domain/IsoTime.kt` | ISO-8601 → millis без java.time (minSdk 24), строгий разбор. |
| `domain/HsvColor.kt`, `domain/SliderMath.kt`, `domain/NewItems.kt` | Чистая математика палитры, привязки ползунков и отбора новых новостей (всё покрыто unit-тестами). |
| `ui/i18n/Strings.kt` | Полные словари ru/en/zh (порт `I18N` из веба). |
| `ui/theme/{Color,Theme,Type}.kt` | 4 палитры по 11 токенов, `FainTheme` (CompositionLocals: цвета, строки, шрифт `LocalFainFontFamily`, масштаб через `LocalDensity`), типографика от выбранного шрифта. |
| `ui/components/…` | `TermButton`, `TermCombobox` (стилизованное меню), `StatusLine`, `NewsCard`, `FeedHeader/Footer`, `AsciiWavesOverlay`. |
| `ui/feed/{FeedScreen,FeedViewModel}.kt` | Лента и её состояние (кэш → сеть → merge) + тихий опрос раз в 10 секунд, пока экран активен. |
| `ui/settings/{SettingsScreen,SettingsViewModel}.kt` | Настройки: несворачиваемые секции, тема, язык, ASCII (только на широких экранах), редактор цветов с HSV-палитрой. |
| `ui/UpdateChecker.kt`, `ui/UpdateDialog.kt` | Проверка и установка обновлений APK через GitHub Releases; notes из API или atom-фида. |
| `ui/notifications/NewsNotifier.kt` | Системные уведомления о новых новостях (канал `fain_news`, разрешение POST_NOTIFICATIONS). |
| `push/{FainPushReceiver,PushEndpointStore}.kt` | UnifiedPush: приём сообщений distributor'а, хранение endpoint, регистрация instance `fain_news`. |
| `.github/workflows/push-send.yml` | Отправка новых новостей в endpoints каждые 10 минут; реестр — issues, состояние — ветка `push-state`. |
| `.github/scripts/send_push.mjs` | Логика рассылки: bootstrap, окно свежести 3 дня, до 3 item за прогон, fail-soft по endpoint. |
| `.github/ISSUE_TEMPLATE/push-endpoint.yml` | Форма self-service регистрации endpoint'а. |
| `app/src/main/keepRules/rules.keep` | R8-правила (см. инварианты). |
| `.github/workflows/ci.yml` | Проверки на PR и push в main: тесты, lint, debug и release (R8) сборки. |
| `.github/workflows/release.yml` | Сборка и публикация релиза по тегу `v*`. |

Тесты:

| Набор | Где | Запуск |
|---|---|---|
| Unit (58) | `app/src/test/…` — домен, репозиторий, i18n, настройки, апдейтер, форматирование | `:app:testDebugUnitTest` |
| UI (Compose) | `app/src/androidTest/…` — лента, настройки | Требует эмулятор/устройство; в CI не гоняются |

Инструментированные тесты написаны, но без устройства не выполняются —
не заявляйте об их прохождении, если они не были запущены.

## Стек

- Kotlin 2.2.10, AGP 9.5.3, Gradle 9.6.0 (wrapper), Java 11 (source/target),
  CI — JDK 21 (локально проверено и на JDK 25).
- Compose BOM 2026.02.01, Material3, kotlinx-serialization-json 1.9.0,
  kotlinx-coroutines 1.10.2, lifecycle-viewmodel-compose 2.11.1.
- Без Navigation/DI/Room: навигация — sealed-подобный enum + `BackHandler`,
  DI — `FainServices`, хранение — `SharedPreferences` + файл кэша.
  Не вводите тяжёлую архитектуру без явной задачи.
- `minSdk = 24`, `targetSdk/compileSdk = 37` (`app/build.gradle.kts`).
- `kotlin.code.style=official` (`gradle.properties`), ktlint нет.

## Сборка, тесты, запуск

```bash
./gradlew :app:testDebugUnitTest   # unit-тесты
./gradlew :app:assembleDebug       # debug APK
./gradlew :app:lintDebug           # lint
./gradlew :app:installDebug        # установка на устройство/эмулятор
./gradlew :app:assembleRelease     # release: подпись из env, R8
```

`local.properties` (путь к SDK) не коммитится. Подпись релиза берётся
только из окружения: `KEYSTORE_FILE`, `KEY_STORE_PASSWORD`, `ALIAS`,
`KEY_PASSWORD`. Если `KEYSTORE_FILE` пуст, release-APK собирается
**неподписанным молча** — проверяйте перед ручным релизом.

## Критичные инварианты (не ломать)

1. **Никакого WebView/HTML-интерфейса.** Нативность подтверждается кодом:
   нет `android.webkit.*` в UI, нет встроенного сайта.
2. **Версионная связка:** тег git `vX.Y.Z` ↔ `versionName "X.Y.Z"` ↔
   `versionCode` (+1 на релиз) ↔ имя APK `fain-<тег>.apk`, которое генерирует
   release workflow. Fallback-URL апдейтера собирается по той же схеме
   (`UpdateChecker.kt`). Переименование APK или тег без `v` сломают
   внутриприложенное обновление у всех пользователей.
3. **Проверка обновлений — только репозиторий `lqsaf/fain-app`.**
   Основной путь — GitHub API `releases/latest`, fallback — редирект
   с `…/releases/latest` плюс atom-фид `releases.atom` для списка изменений
   (у анонимного API жёсткий рейтлимит). Fallback не удалять.
4. **R8 keep-правила обязательны** (`rules.keep`): методы
   `@JavascriptInterface` больше не нужны, но `androidx.startup.**` нужны.
   Проверяйте release-сборку после изменения зависимостей.
5. **FileProvider**: authority `${applicationId}.fileprovider`,
   пути ограничены `cache-path updates/`, APK качается в `cacheDir/updates/`.
6. **Скачивание APK** идёт вручную по редиректам GitHub → S3
   (`instanceFollowRedirects = false`, до 8) и не «скачивает» тело 3xx.
7. **Порог светлой темы** `luminance() > 0.5f` используется в палитре
   (`FainPalette.isLight`) и системных барах. Меняйте осознанно.
8. **Все три языка обязательны.** `I18nTest` проверяет, что у ru/en/zh
   заполнены все строки, темы, бакеты и подписи цветов. Новая строка
   добавляется во все три словаря.
9. **Формат release notes — контракт workflow ↔ приложение.** Workflow
   собирает шапку (логотип + VirusTotal-бейдж с SHA-256), ниже
   `## Что изменилось в <тег>` и секцию CHANGELOG.md между
   `<!-- changelog:start -->` и `<!-- changelog:end -->`. Приложение
   (`UpdateChecker.extractChangelog`) показывает в диалоге только эту
   секцию. Если API недоступен, notes берутся из atom-фида: там описание
   уже отрендерено в HTML (маркеры-комментарии вырезаны), поэтому извлечение
   ищет заголовок «Что изменилось» и берёт секцию до следующего `<h2>`.
   Не переименовывайте маркеры, заголовок или формат `## vX.Y.Z`
   в CHANGELOG.md без синхронной правки workflow и приложения.
10. **Формат news.json** (см. выше) сохраняется: поля, id, url, даты.
    Конвейер веб-репозитория не дублируется и не ломается.
11. **Контракт push-рассылки.** Реестр подписок — открытые issues с
    заголовком на `push-endpoint`; workflow извлекает из тела только
    `https://`-ссылки. Payload: `{"version":1,"id","title","body"}` —
    его читает `FainPushReceiver`; меняйте формат только синхронно
    в приложении и скрипте. Состояние — `push_state.json` на ветке
    `push-state` (main защищён). Первый запуск только помечает ленту,
    повторов неудачных доставок нет, окно свежести 3 дня защищает
    от спама при потере состояния.

## Релизный процесс

1. В ветке PR: `versionCode` (+1) и `versionName` в `app/build.gradle.kts`,
   секция `## vX.Y.Z — дата` в `CHANGELOG.md`, обновить AGENTS/MIGRATION
   при изменении архитектуры.
2. Закоммитить, открыть PR, дождаться зелёного CI, смержить.
3. После мержа: подтянуть `main`, поставить тег `vX.Y.Z` на коммит в `main`
   и запушить только тег.
4. CI-релиз (JDK 21) подписывает APK, публикует его в `lqsaf/fain-app`
   (его читает апдейтер) и в зеркало `lqsaf/fain`, отправляет APK на
   VirusTotal (если задан `VT_API_KEY`) и собирает release notes.
5. Проверить оба GitHub-релиза и что приложению приходит диалог обновления.

Секреты CI: `SIGNING_KEY`, `ALIAS`, `KEY_STORE_PASSWORD`, `KEY_PASSWORD`,
`VT_API_KEY` (опционально), `MAIN_REPO_TOKEN`. Никогда не коммитьте
keystore, `local.properties` и содержимое секретов.

## Известные ограничения и хрупкие места

- **UI-тесты** (`androidTest`) требуют эмулятора; CI их не запускает.
  Перед релизом с изменениями UI их стоит прогнать вручную.
- **WebView-кэша больше нет**: состояние ленты хранится в ViewModel и
  файле кэша; при пересоздании Activity лента не перезагружается заново.
- **Пользовательский CSS** заменён на редактор цветовых токенов: это
  осознанное нативное решение, а не заглушка (см. MIGRATION.md).
- **ASCII-волны** видны только на широких экранах (> 1120dp), как и в вебе;
  на узких переключатель настроек скрыт полностью.
- Проверка обновлений выполняется один раз при старте; «пропустить версию»
  не сохраняется.
- Лента обновляется автоопросом раз в 10 секунд, только пока экран в
  состоянии RESUMED (`repeatOnLifecycle`), без индикаторов и без ошибок
  в UI: неудачный опрос тихо игнорируется, показывается кэш.
- Индикатора pull-to-refresh больше нет (удалён в v1.1.0): не возвращайте
  его без явной задачи.
- Масштаб интерфейса (80–140%) реализован переопределением `LocalDensity`
  внутри `FainTheme`: масштабируются и dp-размеры, и текст. Это влияет на
  все экраны и диалоги; при проверке смотрите крайние значения.
- Локальные уведомления из опроса ленты работают только пока приложение
  открыто (опрос привязан к RESUMED) и только с разрешением
  POST_NOTIFICATIONS на Android 13+; не более 3 уведомлений за опрос.
- UnifiedPush-уведомления требуют установленного distributor'а (Sunup,
  ntfy …) и разрешения на уведомления. Endpoint публикуется в открытом
  issue: это capability-ссылка, любой знающий её может слать уведомления
  на устройство. Рассылка идёт раз в 10 минут, при недоступном endpoint
  повторов нет, отписка — закрытие issue.
- Шрифт: только системные generic-семейства (моно/системный/с засечками/
  рукописный), свои шрифты в APK не встроены. ASCII-волны и прогресс-бар
  загрузки намеренно остаются моноширинными (сетка символов), остальной UI
  использует `LocalFainFontFamily`.
- Пользовательские цвета: редактор показывает действующую палитру темы,
  override-ом считается только отличие от неё (`CustomColors.fromHexDelta`),
  поэтому любое изменённое поле = пользовательская тема. Выбор темы очищает
  overrides; кнопки «применить» нет, изменения применяются сразу.
- Масштаб интерфейса строго кратен 5% (80..140): значение привязывается
  к сетке в модели (`sanitizeUiScale`/`uiScalePercent`), подпись всегда
  точная. Не считайте процент как `scale * 100` напрямую.
- Блок ползунка масштаба намеренно рисуется в исходной плотности
  (`LocalUnscaledDensity`): иначе при перетаскивании он «уезжает» из-под
  пальца, потому что его ширина в px меняется вместе с масштабом.
  Не убирайте это переопределение.
- Кэш и read ids чистятся по TTL 30 дней при каждом чтении.
- Строки интерфейса по умолчанию не в `strings.xml` (там только
  `app_name`): i18n живёт в `ui/i18n/Strings.kt`, потому что словари
  общие для трёх языков.

## Чек-лист ручной проверки после правок UI/данных

- [ ] Лента грузится из сети при первой установке и показывает кэш при
      запуске без сети (авиарежим).
- [ ] Пустой news.json → «нет свежих новостей», а не бесконечная загрузка.
- [ ] Раскрытие ИИ-анализа по заголовку, клик по описанию скрывает карточку,
      пустая лента → «все новости прочитаны».
- [ ] Группы времени и относительное время обновления корректны.
- [ ] Переключение всех 4 тем, 4 шрифтов и 3 языков, сохранение после перезапуска.
- [ ] Редактор цветов: палитра (квадрат + ползунок оттенка + hex), применить,
      сбросить, сохранение после перезапуска.
- [ ] Ползунок масштаба интерфейса 80–140%: строго шаг 5% (80/85/…/140),
      применяется сразу, сохраняется, ничего не обрезается на крайних значениях.
- [ ] Уведомление о новой новости приходит (и запрашивается разрешение
      на Android 13+), тап по нему открывает приложение.
- [ ] Автообновление: новые новости появляются сами (опрос раз в 10 секунд,
      без индикаторов); в покое сверху ничего не висит.
- [ ] Скрытие верхней панели при прокрутке, без полосы затемнения над контентом.
- [ ] Настройки: секции не сворачиваются, комбобоксы, палитра цвета
      (квадрат, ползунок оттенка, hex), кнопка «назад» (системная и в панели).
- [ ] Диалог обновления: DETAILS → DOWNLOADING → PERMISSION_REQUIRED →
      READY_TO_INSTALL/ERROR; отмена останавливает загрузку.
- [ ] Release-сборка с ключом: интерфейс и обновление работают (R8 не съел ничего).
