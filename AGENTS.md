# AGENTS.md — Fain (Android)

Инструкции для ИИ-агентов и разработчиков, поддерживающих этот продукт.
Этот файл — единственный источник правды для агентов. Не плодите копии
(`CLAUDE.md`, `.github/muse-instructions.md` и т.п.) — они разойдутся с этим.

## TL;DR

Fain — нативное Android-приложение-оболочка (single-activity, Kotlin +
Jetpack Compose) над веб-версией fain по адресу
`https://free-autonomy-harness.github.io/fain/`. Почти вся логика — в вебе; нативное
приложение даёт для него WebView, pull-to-refresh, edge-to-edge тему
и встроенное обновление APK с GitHub Releases. Собственного офлайн-
контента и бэкенда у приложения нет: без сети и без живого сайта
приложение пустое.

## Порядок работы: только ветки и pull request (ОБЯЗАТЕЛЬНО)

Жёсткое правило для всех агентов и разработчиков, без исключений:

1. **Никогда не коммитить и не пушить напрямую в `main`.** Единственное
   исключение — прямое явное указание владельца в конкретной задаче.
2. Перед любыми изменениями: `git checkout main && git pull --ff-only`,
   затем новая ветка `type/short-slug` — например `fix/update-download`,
   `feat/changelog-in-dialog`, `refactor/split-updater`, `docs/agents-policy`.
3. Все коммиты задачи (код, тесты, CHANGELOG.md, workflow) — только
   в своей ветке, логическими коммитами в принятом стиле репозитория
   (короткий английский imperative, один коммит = одна мысль).
4. Перед созданием pull request обязательна локальная проверка:
   минимум `:app:testDebugUnitTest` + `:app:assembleDebug`, а для релизных
   изменений также `:app:lintDebug` и `:app:assembleRelease`. Дополнительно
   на каждом PR автоматически гоняется CI (`.github/workflows/ci.yml`:
   тесты, lint, debug и release-сборка) — мерж только с зелёным CI.
   Что именно прогнано и результат — в описание PR.
5. Pull request создаётся в `main`: заголовок — суть изменения,
   в описании — что сделано, как проверено, влияет ли изменение
   на версию/релиз. Бамп версии делается в ветке PR, но **тег до мержа
   не ставится и не пушится**.
6. Релиз — только после мержа PR: тег `vX.Y.Z` ставится на коммит
   уже в `main` после мержа и пушится тег (см. «Релизный процесс»).
7. После мержа ветку удалить (локально и на remote), `main` подтянуть.

## Репозитории и внешние связи

| Что | Где | Зачем |
|---|---|---|
| Этот репозиторий (приложение) | `github.com/lqsaf/fain-app` | Android APK, релизы, проверка обновлений |
| Веб-версия fain | `github.com/free-autonomy-harness/fain` → GitHub Pages `free-autonomy-harness.github.io/fain/` | Контент, который показывает WebView; оттуда же в релизных нотах берётся `logo.svg`. Старый `lqsaf/fain` ещё существует и пока остаётся целью зеркала релизов |

Единственный контракт между нативной оболочкой и вебом:

1. URL страницы — захардкожен в `app/src/main/java/cc/liqs/fain/MainActivity.kt:273`.
2. JS-интерфейс `AndroidTheme.onThemeChanged(rawBg, rawText)` —
   `MainActivity.kt:191-207`. Веб передаёт значения CSS-переменных
   `--bg` и `--text-main` со страницы.
3. Наблюдение за темой — JS-сниппет `THEME_OBSERVER_JS` (`MainActivity.kt:280`),
   инжектится в `onPageFinished`: `MutationObserver` на `class/style/data-theme`
   у `documentElement` и `body`, слушатель `prefers-color-scheme`, плюс
   инъекция блюр-полосы у нижнего края и запрета выделения текста (кроме input).

⚠️ Переименование CSS-переменных, JS-интерфейса или URL ломает синхронизацию
темы. Изменение любой из трёх сторон контракта требует правки в обоих
репозиториях одновременно.

## Карта кода

Один модуль `:app`, один пакет `cc.liqs.fain`:

| Файл | Что внутри |
|---|---|
| `app/src/main/java/cc/liqs/fain/MainActivity.kt` (318 строк) | Единственная Activity. `FainWeb` — WebView + кастомный pull-to-refresh + JS-бридж темы + `BackHandler`. Системные бары красятся по яркости фона (`luminance() > 0.5f`). |
| `app/src/main/java/cc/liqs/fain/ui/UpdateChecker.kt` (310 строк) | Объект `UpdateChecker`: проверка обновлений, скачивание APK, установка + `UpdateInfo`. Публичный API: `checkForUpdates / extractChangelog / isNewerVersion / getAppVersion / downloadApk / canInstallPackages / installApk`. Сетевой код — только здесь. |
| `app/src/main/java/cc/liqs/fain/ui/UpdateDialog.kt` (707 строк) | Только UI: `UpdateDialog`, его layout, `TermButton`, превью и форматирующие хелперы (`internal fun formatFileSize/formatProgressBar/cleanReleaseNotes` — покрыты `UpdateFormattingTest`). |
| `CHANGELOG.md` | Список изменений по версиям (русский). Workflow подставляет секцию текущего тега в описание GitHub-релиза, приложение показывает её в диалоге обновления (см. инвариант 8). |
| `app/src/main/java/cc/liqs/fain/ui/theme/Theme.kt` | `FainTheme`: только `background`/`surface` перекрашиваются в цвет от веба. |
| `…/ui/theme/Type.kt` | Задан только `bodyLarge`. |
| `app/src/main/AndroidManifest.xml` | Разрешения `INTERNET`, `REQUEST_INSTALL_PACKAGES`; `FileProvider` с authority `${applicationId}.fileprovider`. |
| `app/src/main/keepRules/rules.keep` | R8-правила (см. «Критичные инварианты»). |
| `app/src/main/res/xml/file_paths.xml` | Пути FileProvider; APK обновления лежит в `cacheDir/updates/`. |
| `gradle/libs.versions.toml` | Каталог версий — единственный источник версий зависимостей. Не хардкодьте версии в `build.gradle.kts`. |
| `.github/workflows/release.yml` | Сборка и публикация релиза по тегу `v*` (см. «Релиз»). |
| `.github/workflows/ci.yml` | Проверки на каждом PR и push в `main`: unit-тесты, lint, debug и release (R8) сборка. |

Тесты: только unit-тесты в `app/src/test/java/cc/liqs/fain/`
(`UpdateCheckerTest` — про `isNewerVersion`; `UpdateFormattingTest` —
про форматирующие хелперы диалога; `ExampleUnitTest` — шаблонный
2+2). Инструментированные тесты — шаблонные. CI на PR и push в `main`
настроен, но локальная проверка перед пушем всё равно обязательна:
не гоняйте лишние циклы CI на заведомо сломанном коде.

## Стек

- Kotlin 2.2.10, AGP 9.5.3, Gradle 9.6.0 (wrapper), Java 11 (source/target),
  CI — JDK 21, локально проверено и на JDK 25.
- Compose BOM 2026.02.01, Material3, без Navigation/DI/ViewModel/Room:
  состояние — `remember`/`mutableStateOf` прямо в композables.
  Не вводите тяжёлую архитектуру без явной задачи.
- `minSdk = 24`, `targetSdk/compileSdk = 37`
  (`app/build.gradle.kts:8-17`). Текущая версия: `versionName "0.6"`, `versionCode 8`.
- `kotlin.code.style=official` (`gradle.properties`), линтера/ktlint в проекте нет.

## Сборка, тесты, запуск

```bash
./gradlew :app:testDebugUnitTest   # unit-тесты (проверено: проходят)
./gradlew :app:assembleDebug       # debug APK (проверено)
./gradlew :app:lintDebug           # lint (проверено)
./gradlew :app:installDebug        # установка на подключённое устройство/эмулятор
./gradlew :app:assembleRelease     # ⚠️ см. про подпись ниже
```

- `local.properties` (путь к SDK) не коммитится — в CI не нужен.
- Подпись релиза — **только** из окружения: `KEYSTORE_FILE`,
  `KEY_STORE_PASSWORD`, `ALIAS`, `KEY_PASSWORD` (`app/build.gradle.kts:22-32`).
  Если `KEYSTORE_FILE` пуст, release-APK соберётся **без подписи молча** —
  проверяйте это перед ручным релизом.
- После любого изменения: минимум `:app:testDebugUnitTest` +
  `:app:assembleDebug`. Если тронуты WebView/тема/pull-to-refresh —
  обязательна ручная проверка на устройстве (см. чек-лист в конце).

## Критичные инварианты (не ломать)

1. **Версионная связка в четырёх местах.** Тег git `v0.6` ↔ `versionName "0.6"`
   ↔ `versionCode` (растёт на каждый релиз) ↔ имя APK `fain-<тег>.apk`,
   которое генерирует CI (`.github/workflows/release.yml:39`).
   В приложении fallback-URL собирается по той же схеме —
   `UpdateChecker.kt:71` и `:105`. Переименуете APK в workflow —
   сломаете внутриприложенное обновление для всех пользователей.
   Тег без `v` или `versionName`, не совпадающий с тегом, = обновление не найдётся
   (`isNewerVersion` отрезает префикс `v`, `UpdateChecker.kt:147-162`).
2. **Проверка обновлений — только репозиторий `lqsaf/fain-app`.**
   Основной путь — GitHub API `repos/lqsaf/fain-app/releases/latest`
   (`UpdateChecker.kt:28`), fallback — редирект с `…/releases/latest`
   (`UpdateChecker.kt:91-118`, нужен из-за рейтлимита анонимного API).
   Не удаляйте fallback.
3. **R8 keep-правила обязательны** (`app/src/main/keepRules/rules.keep`):
   методы `@JavascriptInterface` и `androidx.startup.**`. Без них релизная
   сборка убьёт JS-бридж темы, а debug будет работать — баг виден только в релизе.
4. **FileProvider**: authority `${applicationId}.fileprovider` в манифесте,
   `installApk` (`UpdateChecker.kt:293-310`) и `res/xml/file_paths.xml`
   должны оставаться согласованными; пути ограничены `cacheDir/updates/`,
   куда и качается APK (`UpdateDialog.kt:78`).
5. **Скачивание APK идёт вручную через редиректы** (`instanceFollowRedirects=false`,
   до 8 редиректов GitHub → S3, запись в `.tmp` и переименование,
   `UpdateChecker.kt:176-275`). Если за 8 редиректов не пришёл HTTP 200 —
   это ошибка, а не «скачанный» файл. Не «упрощайте» до одного запроса.
6. **Порог светлой темы `luminance() > 0.5f`** используется в трёх местах
   (`MainActivity.kt:79`, дефолт в `Theme.kt:21`, `UpdateDialog.kt:199`).
   Меняйте синхронно во всех.
7. **WebView**: JavaScript и DOM storage включены намеренно
   (`MainActivity.kt:231-232`, `@SuppressLint` на функции). Нет
   `shouldOverrideUrlLoading` — все ссылки остаются внутри WebView,
   это текущее поведение, а не баг.
8. **Формат release notes — контракт workflow ↔ приложение.** Workflow
   собирает шапку (логотип fain + VirusTotal-бейдж с SHA-256), ниже —
   `## Что изменилось в <тег>` и секцию `CHANGELOG.md` для этого тега
   между маркерами `<!-- changelog:start -->` / `<!-- changelog:end -->`.
   Приложение (`UpdateChecker.extractChangelog`, `UpdateChecker.kt:130-145`)
   достаёт только эту секцию и показывает в диалоге; шапка с бейджами
   в диалог не попадает. Не переименовывайте маркеры, заголовок секции
   или формат заголовков `## vX.Y.Z` в CHANGELOG.md без синхронной правки
   приложения и workflow. Нет секции для тега — в релиз попадёт заглушка,
   а диалог обновления честно покажет версию без списка изменений.

## Релизный процесс

1. Бампнуть `versionCode` (+1) и `versionName` в `app/build.gradle.kts:16-17`
   и добавить секцию `## vX.Y.Z — дата` со списком изменений в `CHANGELOG.md`
   (без неё в релиз и диалог обновления попадёт только заглушка).
2. Закоммитить («Bump app version to X.Y» — принятый стиль коммитов:
   короткий английский imperative, один коммит = одна мысль).
3. После мержа pull request подтянуть `main`, поставить тег `vX.Y`
   на коммит в `main` (точно равный `versionName` с префиксом `v`)
   и запушить только тег.
4. CI (`.github/workflows/release.yml`) на JDK 21: декодирует keystore из
   секрета `SIGNING_KEY`, собирает `assembleRelease`, переименовывает в
   `fain-<тег>.apk`, публикует релиз **в два репозитория**: `lqsaf/fain-app`
   (его читает апдейтер) и зеркало в `lqsaf/fain` (секрет `MAIN_REPO_TOKEN`).
   Если задан секрет `VT_API_KEY` — APK уходит на VirusTotal, в нотах
   генерируется бейдж с SHA-256.
5. Проверить оба GitHub-релиза и что приложению приходит диалог обновления.

Секреты CI: `SIGNING_KEY`, `ALIAS`, `KEY_STORE_PASSWORD`, `KEY_PASSWORD`,
`VT_API_KEY` (опционально), `MAIN_REPO_TOKEN`. Никогда не коммитьте keystore,
`local.properties` и содержимое секретов. `app/src/styles.css` в `.gitignore` —
локальный артефакт, в сборку не входит, не полагайтесь на него.

## Известные проблемы и хрупкие места

- **Кастомный pull-to-refresh** (`MainActivity.kt:234-270`): `setOnTouchListener`
  перехватывает касания и дёргает `PullToRefreshBox.state` (`snapTo`/`animateToHidden`).
  В истории это чинили несколько раз (сброс при тяге вверх, `scrollY > 0`).
  Любая правка — руками на устройстве: тяга вниз на середине страницы,
  внизу, вверх посреди тяги, повторный жест во время refresh.
- **WebView не сохраняет состояние при пересоздании**: `onRelease` уничтожает
  WebView (нет утечки), но `rememberSaveable`/saveState нет — при повороте
  и пересоздании Activity страница перезагружается с нуля. Известное ограничение.
- **Строки UI захардкожены на русском** прямо в `UpdateDialog.kt`
  (в `strings.xml` только `app_name`). Стиль диалога — терминальный:
  моноширинный шрифт, `// доступно обновление`, кнопки `[обновиться]`.
  Сохраняйте стиль при правках.
- Обновление проверяется один раз при старте (`MainActivity.kt:72-77`),
  без повторов и без сохранения «пропустить эту версию».
- `file_paths.xml` сознательно ограничен `cache-path` `updates/` — это всё,
  что нужно `installApk`. Не расширяйте доступ FileProvider без причины.
- Версии Gradle/Kotlin/Compose BOM отстают от актуальных (lint предупреждает):
  patch-версии AGP/lifecycle подняты, мажорные апгрейды отложены сознательно —
  требуют отдельной проверки на устройстве, а не попутного бампа.

## Чек-лист ручной проверки после правок WebView/темы

- [ ] Тёмная и светлая тема веба: фон WebView, системные бары и диалог
      обновления перекрашиваются без вспышки «чужим» цветом.
- [ ] Смена темы на самой странице (MutationObserver) подхватывается на лету.
- [ ] Pull-to-refresh: индикатор с логотипом fain крутится, страница перезагружается;
      жест вверх отменяет тягу; на прокрученной странице refresh не срабатывает.
- [ ] Системная кнопка «назад» ходит по истории WebView, а не закрывает приложение.
- [ ] Нижняя блюр-полоса и градиент над навигационной панелью на месте.
- [ ] Диалог обновления: поток DETAILS → DOWNLOADING → PERMISSION_REQUIRED
      (если нет разрешения на установку) → READY_TO_INSTALL/ERROR;
      кнопка «назад»/тап по фону отменяет загрузку.
- [ ] Release-сборка (`assembleRelease` с ключом) — тема веба живая (R8 не съел бридж).
