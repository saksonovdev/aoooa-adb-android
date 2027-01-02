# Aoooa ADB+

Неофициальный форк [aoooa-adb](https://github.com/aoooa101/aoooa-adb-android) © 2026 [aoooa](https://orcid.org/0009-0006-1511-466X).
Изменения © 2026 saksonovdev от 28.12.2026: русский перевод, адаптация интерфейса, отдельный пакет, иконка и ручное обновление.
Программу можно изменять и распространять на условиях [GNU GPL версии 3 или любой более поздней версии](../LICENSE). Гарантии не предоставляются.
См. также [уведомления о сторонних компонентах](../THIRD_PARTY_NOTICES) и [правила для агентов](AGENTS.md).

Конфигурация сборки форка [saksonovdev/aoooa-adbplus](https://github.com/saksonovdev/aoooa-adbplus/tree/adbplus).
Она задаёт название **Aoooa ADB+** под иконкой и идентификатор `com.github.saksonovdev.aoooa.adb`.
Приложение можно установить рядом с оригинальным `com.aoooa.adb`.

## Сборка

В ветке `adbplus` из корня проекта выполните:

```sh
pair=$(python3 adbplus/version.py) || exit 1
./gradlew -I adbplus/adbplus.gradle -PplusDate="${pair% *}" -PplusRevision="${pair#* }" :app:assembleDebug
```

Универсальный APK для ARM64 и ARM32: `app/build/adbplus/outputs/apk/debug/aoooa-adbplus-*universal.apk`.
Для обновления поверх RU Test нужен тот же ключ подписи. Gradle использует локальный отладочный ключ, который не хранится в репозитории.

Обычная команда `./gradlew :app:assembleDebug` сохраняет исходные название, иконку и идентификатор.

### Иконка

<img src="icon/adbplus.svg" width="128" height="128" alt="Робот Android с терминалом и шестерёнкой">

На Android 13+ лаунчеры с тематическими значками могут использовать
[монохромный вектор](adbplus-res/drawable/plus_monochrome.xml). Этот XML — исходник маски.
Адаптация робота Android © 2026 saksonovdev, автор оригинала Google,
[Creative Commons Attribution 3.0](https://creativecommons.org/licenses/by/3.0/).

После правки [SVG](icon/adbplus.svg) выполните `sh adbplus/icon/render.sh` из корня проекта.
Скрипт использует `rsvg-convert` и `cwebp`. Готовые WebP хранятся в `adbplus-res`, а [PNG для MCP](icon/mcp.png)
размером 256 × 256 — в `icon`. Для сборки APK эти инструменты не нужны. В Android 8 и новее форму
иконки задаёт лаунчер. `adbplus.gradle` встраивает PNG в описания сервера и инструментов MCP.
Без `-I` используется исходный значок aoooa-adb.

The Android robot is reproduced or modified from work created and shared by Google and used according to terms described in the [Creative Commons](https://creativecommons.org/licenses/by/3.0/) 3.0 Attribution License.

## Ветки

- `adbplus` — основная ветка форка. Здесь находятся настройки сборки, атрибуция и изменения интерфейса ADB+.
- `main` — копия `aoooa101/aoooa-adb-android:main`. [Синхронизация](../.github/workflows/sync-upstream.yml)
  запускается ежедневно в 04:17 UTC и вручную через GitHub Actions. При расхождении истории она останавливается.
- Для PR в оригинальный проект создавайте отдельные ветки от актуального `main`. Изменения ADB+ в них не включайте.
  Перебазируйте `adbplus` на актуальный `main` отдельно, проверяя, какие изменения уже приняты в оригинал.

### Настройка клона

В примерах `fork` указывает на репозиторий saksonovdev, `upstream` — на оригинал. Для нового клона:

```sh
git clone -o fork https://github.com/saksonovdev/aoooa-adbplus.git
cd aoooa-adbplus
git remote add upstream https://github.com/aoooa101/aoooa-adb-android.git
```

Для существующего клона проверьте `git remote -v` и подставьте соответствующие имена.
Если `origin` указывает на оригинал, используйте `origin` вместо `upstream`.

### PR в оригинальный проект

```sh
git fetch upstream main
git fetch fork
git rev-list --left-right --count upstream/main...fork/main
```

Ожидаемый результат — `0 0`. Если форк отстаёт, запустите [Sync main with upstream](https://github.com/saksonovdev/aoooa-adbplus/actions/workflows/sync-upstream.yml)
через **Run workflow** из `adbplus`, затем повторите проверку. Если в `fork/main` есть собственные коммиты,
сначала разберите расхождение через `git log --left-right --oneline upstream/main...fork/main`.

Создайте ветку для одного исправления. Например:

```sh
git switch -c fix/example fork/main --no-track
# Внесите изменения, проверьте и закоммитьте их.
git diff --check upstream/main...HEAD
git diff --stat upstream/main...HEAD
git push -u fork fix/example
gh pr create --repo aoooa101/aoooa-adb-android --base main --head saksonovdev:fix/example
```

Если исправление уже сделано в `adbplus`, перенесите в новую ветку только относящиеся к upstream коммиты через `git cherry-pick`.
Если в одном коммите смешаны изменения, отделите общую часть перед отправкой. Ветки открытых PR обновляйте независимо от `adbplus`.

### Исправления и тестовые сборки

После отправки исправления в upstream включите его и в `adbplus`. Ждать принятия PR не нужно.
Проверьте, что при слиянии попадут только нужные изменения:

```sh
git switch adbplus
git log --oneline HEAD..fix/example
git diff --stat HEAD...fix/example
git merge --no-ff fix/example
```

Если ветка содержит посторонние коммиты, перенесите только проверенные исправления через `git cherry-pick`.
После каждого завершённого исправления, включая изменения только для форка, проверьте `adbplus`,
отправьте её в форк и [опубликуйте тестовую сборку](#публикация) с пометкой **Pre-release**.
Учитывайте также номера уже переданных пользователям локальных APK, чтобы их можно было обновить.

### Обновление adbplus

После синхронизации `main` убедитесь, что рабочее дерево чистое, а выпущенные версии закреплены тегами.
Перед rebase сохраните исходный коммит и проверьте, что локальная ветка совпадает с опубликованной:

```sh
git fetch fork
git switch adbplus
git status -sb
git rev-list --left-right --count HEAD...fork/adbplus
before=$(git rev-parse fork/adbplus)
base=$(git merge-base "$before" fork/main)
git branch "backup/adbplus-$(git rev-parse --short HEAD)" HEAD
```

Продолжайте при результате `0 0`. Если upstream принял PR одним общим коммитом (squash),
перед rebase сверьте изменения и исключите уже принятые патчи через `git rebase -i fork/main`.
В остальных случаях:

```sh
git rebase fork/main
git range-diff "$base..$before" fork/main..HEAD
./gradlew -I adbplus/adbplus.gradle :app:test :app:lint :app:assembleDebug :app:assembleDebugAndroidTest
```

При конфликте разрешите его и выполните `git rebase --continue` или отмените операцию через `git rebase --abort`.
После проверки истории, сборки и интерфейса опубликуйте обновлённую ветку в той же сессии терминала:

```sh
git push --force-with-lease="refs/heads/adbplus:$before" fork HEAD:refs/heads/adbplus
```

Если кто-то обновил ветку за время проверки, Git отклонит отправку. Сначала изучите новые коммиты.

## Версии и обновления

Версия APK — **`2026.12.28-1(v2.10.1)`**. Перед дефисом стоит дата выпуска по UTC, после него — номер
выпуска за день. В скобках указана версия оригинала из `app/build.gradle.kts`.
Тег GitHub и версия на экране «О приложении» совпадают с `versionName` в APK. Буква `v` стоит только в скобках.

| Тег GitHub | `plusRevision` | `versionCode` Android |
|---|---:|---:|
| `2026.12.28-1(v2.10.1)` | 1 | `2026122801` |
| `2026.12.28-2(v2.10.1)` | 2 | `2026122802` |
| `2026.12.29-1(v2.10.1)` | 1 | `2026122901` |

`versionCode` = `ГГГГММДД × 100 + номер выпуска`. На каждый день доступно 99 номеров.
`android-build debug`, `android-ci debug` и Actions используют `adbplus/version.py` (Python 3, gh).
Берётся максимум среди релизов, pre-release и уже созданных тегов с датой UTC + 1, с нового дня — 1.
Черновики без тега и сборки CI не занимают номер. При ошибке API или исчерпании 99 номеров сборка остановится.
Для пересборки укажите ревизию и дату: `android-build debug 5 2026-12-28` или `android-ci debug 5 2026-12-28`.
Это фиксирует номер, не переключает коммит. Перед публикацией повторно проверьте номер: резервирования нет.
Прямой вызов Gradle без параметров не обращается к сети за номером и использует 1.
Для повторной сборки используйте ту же дату и номер. Например, для второго выпуска за 28 декабря:

```sh
./gradlew -I adbplus/adbplus.gradle -PplusDate=2026-12-28 -PplusRevision=2 :app:testDebugUnitTest :app:assembleDebug
```

В ADB+ при запуске отключены проверка обновлений оригинала и возобновление установки старого APK.
Дополнительно `UpdatePolicy` пропускает версии с суффиксом в скобках даже при разных SHA-256.
Перед публикацией запускайте тесты с `-I adbplus/adbplus.gradle`: `PlusVersionTest` проверяет это поведение после обновления исходного кода.

### Обновление через Obtainium

Обычные варианты Debug и Release ADB+ исключают `REQUEST_INSTALL_PACKAGES` из манифеста.
Установку обновления на телефоне запускает внешний установщик или Obtainium. При выборе локального APK
ADB+ читает файл через системное окно выбора и передаёт его через ADB: потоковая установка открывает
сеанс на целевом устройстве, обычная копирует файл и вызывает `pm install` там же. Это относится
и к подключению к собственному телефону по Wi-Fi. У оригинала остаётся встроенный установщик.

Для импорта откройте **Настройки → О приложении → Обновления через Obtainium**.
Проверьте адрес и при необходимости включите тестовые выпуски. Нажмите **Открыть**,
подтвердите импорт в Obtainium и обновите список. До первой проверки версия может
отображаться как **Unknown**. Повторный импорт заменит параметры ADB+ в Obtainium.
Используется [формат `obtainium://app/` версии 1.7.6](https://github.com/ImranR98/Obtainium/blob/v1.7.6/lib/pages/home.dart#L209-L264).
Если установлены обе редакции Obtainium, ADB+ сначала открывает обычную, затем при её
недоступности пробует F-Droid. Для версии задано выражение `^.+$` с группой `0`,
чтобы общий фильтр Obtainium не обрезал тег до даты.

Для ручной настройки:

1. Добавьте GitHub-репозиторий `https://github.com/saksonovdev/aoooa-adbplus`.
2. Включите предварительные релизы (**Include prereleases**), чтобы видеть тестовые выпуски ADB+.
3. Используйте тег релиза как источник версии и сортировку по дате публикации.
   Сохраняйте номер после дефиса: если извлечь только дату, выпуски одного дня будут неразличимы.

Также можно установить APK из [релизов форка](https://github.com/saksonovdev/aoooa-adbplus/releases) поверх текущей версии.

### Обновление через ObtainX

В [ObtainX 2.36.0](https://github.com/bikram-agarwal/ObtainX/releases/tag/v2.36.0) добавьте форк
[вручную по инструкции](../README.md#obtainx). Кнопка импорта в ADB+ открывает Obtainium.
ObtainX читает `com.aoooa.adb` из `app/build.gradle.kts`. При сборке форка `adbplus/adbplus.gradle`
задаёт другой ID: `com.github.saksonovdev.aoooa.adb`. Укажите его в поле **ID приложения - Индивидуальный**,
чтобы отслеживать обновления обоих приложений отдельно.

## Публикация

Перед выпуском пройдите [чек-лист ручного тестирования](TESTING.md).

В **Build ADB Plus** обычный push выполняет тесты и Lint, артефакт `adbplus-debug-ci-only` предназначен
для разработки. В PR, `device-tests` и Release на эмуляторе API 35 запускаются проверки без ключа подписи релиза.
Каждый Kotlin-файл `adbplus/androidTest/` должен содержать тест и иметь уникальное имя среди Android-тестов.
После `./gradlew -I adbplus/adbplus.gradle :app:compileDebugAndroidTestKotlin` команда `python3 adbplus/device_tests.py`
выводит список классов вместе с выбранными тестами из `app/src/androidTest`.
Для `CommandEditorTest` нужна экранная клавиатура. Если к тестовому эмулятору подключена физическая клавиатура,
включите показ экранной: `adb -s "$ANDROID_SERIAL" shell settings put secure show_ime_with_hard_keyboard 1`.
В `ANDROID_SERIAL` укажите идентификатор тестового эмулятора из `adb devices`. В CI этот шаг выполняется автоматически.
После `:app:connectedDebugAndroidTest` скрипт с аргументом `app/build/adbplus/outputs/androidTest-results/connected`
читает аннотации JUnit из скомпилированных классов через `javap` (JDK 17) и сверяет методы с XML.
Пропуск или ошибка блокируют сборку. CI публикует `connected-test-report`.
Для подписания `release` нужны секреты `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
По умолчанию публикация отключена. Для выпуска выберите `release`, `revision=auto`, оставьте дату пустой,
укажите изменения и канал `prerelease` или (по отдельному решению) `stable`. Запуски Release сериализованы.
Проверяются JVM, Lint, Android-тесты, сертификат, манифест, SHA коммита, лицензии, ZIP и все ELF ARM64
на совместимость со страницами 16 КБ. ARM32 рассчитан на устройства с 4 КБ.
Перед публикацией повторяются проверки APK и версии, создаётся новый тег на вершине `adbplus`.
Если загрузка после резервирования прервётся, проверьте тег и черновик вручную. Не перемещайте тег;
для другого коммита нужен новый номер. Пересборка с датой и номером не публикуется.

**Локальная разработка.** Используйте Debug для отладки и тестов. Артефакты Debug из Actions подписаны
временным сертификатом runner и не подходят для обновления установленных выпусков.

**Тестовый выпуск.** Соберите Release, проверьте его и опубликуйте как Pre-release.
**Стабильный выпуск.** Только по отдельному решению опубликуйте проверенную Release-сборку.
Для обоих каналов нужен прежний сертификат ADB+, включая переход с `2026.12.29-2(v2.10.1)`.
Храните резервную копию ключа в защищённом месте. Замена ключа на новый нарушит совместимость обновлений.

Задайте `ANDROID_HOME` и передайте Gradle `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`
через защищённое окружение. Из корня чистого клона выполните:

```sh
pair=$(python3 -B adbplus/version.py) || exit 1
./gradlew -I adbplus/adbplus.gradle -PplusDate="${pair% *}" -PplusRevision="${pair#* }" :app:assembleRelease || exit 1
python3 -B adbplus/verify_release.py app/build/adbplus/outputs/apk/release/*.apk || exit 1
```

Для проверки нужны `gh`, Android Build Tools 35.0.0 и доступ к GitHub. Проверка отклонит отладочный APK,
неверный пакет, чужой сертификат и повторный или меньший номер версии. Явная пересборка старой версии
предназначена для воспроизведения. Перед публикацией новой версии установите универсальный APK поверх
предыдущего на тестовом устройстве и проверьте сохранность настроек и пользовательских команд.

Собирайте APK из чистой рабочей копии опубликованного коммита. Перед публикацией проверьте, что `versionCode`
строго больше предыдущего и тег, равный `versionName`, свободен. Закрепите коммит тегом выпуска до следующего rebase.
Сборка включает `LICENSE`, `THIRD_PARTY_NOTICES`
и хеш текущего коммита для ссылок на исходники в разделе «О приложении».
При сборке из архива без `.git` укажите `-PplusSourceRef=<полный хеш коммита>`.
Рядом с APK опубликуйте ссылку на архив соответствующего коммита вместе со скриптами сборки,
дату, номер выпуска за день и условия лицензии.
