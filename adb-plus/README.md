# Aoooa ADB+

Конфигурация отладочной сборки для форка [saksonovdev/aoooa-adb-android](https://github.com/saksonovdev/aoooa-adb-android/tree/build/adb-plus).
Она задаёт название **Aoooa ADB+** под иконкой и идентификатор `com.github.saksonovdev.aoooa.adb`.
Приложение можно установить рядом с оригинальным `com.aoooa.adb`.

## Сборка

В ветке `build/adb-plus` из корня проекта выполните:

```sh
./gradlew -I adb-plus/plus.gradle :app:assembleDebug
```

Универсальный APK для ARM64 и ARM32: `app/build/adb-plus/outputs/apk/debug/*universal.apk`.
Для обновления поверх RU Test нужен тот же ключ подписи. Gradle использует локальный отладочный ключ, который не хранится в репозитории.

Обычная команда `./gradlew :app:assembleDebug` сохраняет исходные название и идентификатор.
Изменения приложения переносите из `feature/russian-localization` в `build/adb-plus`. Конфигурацию из этой папки оставляйте в ветке форка.

## Версии и обновления

Пример версии форка: **`v2026.12.28(v2.10.1)`**. Дата берётся по UTC, версия в скобках — из `app/build.gradle.kts`.
Экран «О приложении» сам добавляет начальную `v`, поэтому `versionName` в APK равен `2026.12.28(v2.10.1)`.
Исходная версия приложения не меняется.

Код версии Android состоит из даты `ГГГГММДД` и номера выпуска за день (от 1 до 9).
У первого выпуска за 28 декабря 2026 года код `202612281`.
Для второго выпуска в тот же день укажите `-PplusRevision=2`: версия станет `v2026.12.28.2(v2.10.1)`, код — `202612282`.
Чтобы повторить сборку позднее, явно укажите дату:

```sh
./gradlew -I adb-plus/plus.gradle -PplusDate=2026-12-28 -PplusRevision=2 :app:testDebugUnitTest :app:assembleDebug
```

Штатная проверка обращается к серверам оригинала, но `UpdatePolicy` пропускает версии с суффиксом в скобках.
Поэтому она не предлагает установить несовместимый APK даже при разных SHA-256.
Перед публикацией запускайте тесты с `-I adb-plus/plus.gradle`: `PlusVersionTest` проверяет это поведение после обновления исходного кода.
Сборки ADB+ обновляются вручную из [релизов форка](https://github.com/saksonovdev/aoooa-adb-android/releases).
