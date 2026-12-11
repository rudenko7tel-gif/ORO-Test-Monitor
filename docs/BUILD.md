# Сборка — ORO Test Monitor (общая библиотека)

## Как собирается сейчас (по коду, 11.12.2026)

- applicationId: `нет (библиотека)`
- versionName: `не найдено в репозитории`, versionCode: `не найдено в репозитории`
- minSdk: `не найдено в репозитории`, targetSdk: `не найдено в репозитории`
- Файл сборки: `нет`
- Ветки в репозитории: main
- Workflow GitHub Actions: `android.yml`
- Product Flavors: нет
- R8 (minify): не задан явно

Команды сборки в workflow:
- `gradle --no-daemon :monitor:testDebugUnitTest :monitor:lintDebug :monitor:assembleDebug :demo:assembleDebug`

## Варианты по стандарту ORO Apps (§2–§7)

| Ветка | Формат | Монитор | Оплата | Состояние |
|---|---|---|---|---|
| test | APK | да | локальная тестовая | нет ветки |
| google-play-test | AAB | да | Google Play Billing | нет ветки |
| google-play | AAB | нет | Google Play Billing | нет ветки |
| aptoide | APK | нет | Aptoide Billing | нет ветки |

Ключи подписи и пароли не описываются в этом файле (§15).
