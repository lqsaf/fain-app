# fain for Android

Нативное Android-приложение FAIN — лента AI-новостей в терминальном стиле
fain. Kotlin + Jetpack Compose, без WebView и веб-обёртки.

Лента читается из `data/news.json` сайта
[https://free-autonomy-harness.github.io/fain/](https://free-autonomy-harness.github.io/fain/).
Серверный конвейер (RSS → NVIDIA-перевод и ИИ-анализ → Telegram) живёт
в веб-репозитории
[free-autonomy-harness/fain](https://github.com/free-autonomy-harness/fain)
и клиентом не дублируется.

## Сборка

```bash
./gradlew :app:testDebugUnitTest   # unit-тесты
./gradlew :app:assembleDebug       # debug APK
./gradlew :app:lintDebug           # lint
./gradlew :app:assembleRelease     # release APK (нужна подпись из env)
```

Release подписывается через переменные окружения `KEYSTORE_FILE`,
`KEY_STORE_PASSWORD`, `ALIAS`, `KEY_PASSWORD`; без них собирается
неподписанный APK.

## Документация

- [AGENTS.md](AGENTS.md) — архитектура, инварианты, порядок работы и релиза.
- [docs/migration/AUDIT.md](docs/migration/AUDIT.md) — аудит веб-версии и план миграции.
- [docs/migration/MIGRATION.md](docs/migration/MIGRATION.md) — соответствие веб-функций нативным.
- [CHANGELOG.md](CHANGELOG.md) — список изменений по версиям.
