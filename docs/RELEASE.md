# Выпуск — ORO Test Monitor (общая библиотека)

Публикует только владелец (§15). Автоматическая сборка не означает разрешения на публикацию (§20).

## Порядок (§12)

1. Резервная точка в Git.
2. Изменения в main, затем личный тест (test, APK, `X.XXXX test`).
3. После согласования: TK-сборка (google-play-test, AAB, `X.XXXX TK`).
4. Официальная сборка (google-play, AAB, `X.XXXX`); при необходимости aptoide (APK).
5. Проверка подписи, applicationId, versionName, versionCode и фактического состава сборки (§21).
6. Новая запись в CHANGELOG.md и docs/VERSIONS.md.

## Имена готовых файлов (§14)

`ORO Test Monitor (общая библиотека) vX.XXXX test.apk`, `ORO Test Monitor (общая библиотека) vX.XXXX TK.aab`, `ORO Test Monitor (общая библиотека) vX.XXXX Google Play.aab`, `ORO Test Monitor (общая библиотека) vX.XXXX Aptoide.apk`.
Если для приложения ранее утверждён другой формат, сохранять его.
