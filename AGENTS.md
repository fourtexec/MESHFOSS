# AGENTS.md — обязательные правила MESHFOSS

Этот файл — источник истины для агентов и контрибьюторов. Если привычный способ
кажется проще, но нарушает правила ниже — соблюдаем правила.

## 1. Сеть: только Retrofit + Gson

**Любой новый REST/JSON-запрос обязан идти через Retrofit + Gson.**

Канонический образец в проекте (общий слой, используется Android и Linux):

- `shared/src/main/kotlin/ru/mesh/foss/data/MeshClient.kt`
- `shared/src/main/kotlin/ru/mesh/foss/data/api/MeshApiService.kt`
- `shared/src/main/kotlin/ru/mesh/foss/data/model/AttendanceModels.kt`
- `shared/src/main/kotlin/ru/mesh/foss/data/update/ReleaseFeed.kt`

Правила:

1. Контракт API — отдельный Retrofit-интерфейс в `data/api` или рядом с фичей.
2. JSON-модели — Kotlin `data class` с `@SerializedName`.
3. Retrofit собирается с `GsonConverterFactory` и общим `GsonBuilder`.
4. Для новых запросов **запрещено** использовать:
   - `HttpURLConnection`;
   - `URL.openConnection()`;
   - ручной `OkHttpClient.newCall(Request.Builder()...)` для обычного JSON/REST;
   - `org.json.JSONObject` как сетевую модель нового API.
5. `OkHttp` напрямую допустим только там, где нужны протокольные возможности,
   которых нет в обычном Retrofit-вызове:
   - отключение redirects и ручной разбор `Location`;
   - OAuth/cookie-обмен;
   - streaming/Range, скачивание файлов, изображений и видео;
   - raw-тело не-JSON формата.
6. Если тело запроса — не JSON-объект (JSON Lines, бинарник, media), это всё равно
   Retrofit-вызов: передаём готовый `RequestBody` с явным `Content-Type`.
   Нельзя уходить из Retrofit в `HttpURLConnection` только из-за необычного тела.
7. Новые сетевые библиотеки не добавляем без отдельного решения.

### WebView: не транспорт для API

WebView нельзя использовать как замену Retrofit для JSON/REST, аналитики или
получения данных. Разрешён только **видимый пользователю** WebView для
интерактивного входа/страницы, которую нельзя получить обычным REST-запросом.

Запрещено:

- скрытый/фоновый WebView без окна и явного действия пользователя;
- `@JavascriptInterface`-мост для вытаскивания токенов/JSON из `fetch`/`XHR`;
- `loadUrl()`/`evaluateJavascript()` как способ выполнить API-запрос;
- новый WebView-экран «на всякий случай» вместо Retrofit-контракта.

Старые мёртвые `MeshLoginActivity` (скрытый WebView с JS-перехватом) и
`CdzActivity` (неиспользуемый WebView для ЦДЗ) удалены. Не возвращать их и не
добавлять аналоги. `SchoolLoginActivity` остаётся явным экспериментальным
окном входа, а не сетевым транспортом.

Если данные нужны приложению — это Retrofit + Gson. Если это сторонняя
HTML-страница для пользователя — это видимый WebView.

### Проверка перед PR

```bash
rg -n "HttpURLConnection|openConnection|Request\\.Builder|org\\.json" \
  app/src/main/java shared/src/main/kotlin linux/src/main/kotlin
```

Каждое новое совпадение должно быть объяснено как допустимое исключение из п. 5.
Если объяснения нет — код надо переписать на Retrofit + Gson.

## 2. Аудит существующего кода

В проекте есть исторические исключения. Их **нельзя копировать в новый код**.
При существенном изменении такого файла нужно по возможности переводить его на
Retrofit + Gson, не ломая поведение и тесты.

| Файл | Сейчас | Статус |
|---|---|---|
| `shared/.../data/MeshClient.kt`, `data/api/MeshApiService.kt` | Retrofit + Gson | канонический путь |
| `shared/.../data/update/ReleaseFeed.kt` | Retrofit + Gson | канонический путь (GitHub Releases) |
| `app/.../data/UpdateChecker.kt` | `HttpURLConnection` + `org.json` | legacy; допустимо только до переписывания |
| `shared/.../data/MoskvenokApi.kt` | `HttpURLConnection`, cookie, redirects | special; не копировать |
| `shared/.../data/CdzSessionBootstrap.kt` | `HttpURLConnection`, OAuth/cookie | special; не копировать |
| `shared/.../data/CdzNativeClient.kt` | `HttpURLConnection`, cookie, redirects | special; не копировать |
| `shared/.../data/CookieRefresh.kt` | `HttpURLConnection`, OAuth/cookie | special; не копировать |
| `shared/.../data/auth/QrLoginClient.kt` | `HttpURLConnection`, cookie, redirects | special; browser-вход, не копировать |
| `app/.../feature/cdz/CdzImage.kt` | `HttpURLConnection` для байтов изображения | special; streaming |
| `linux/.../RemoteImage.kt` | OkHttp для байтов изображения | special; streaming (п. 5) |
| `shared/.../core/MeshCore.kt`, `app/.../data/SessionStore.kt`, `widget/*` | `org.json` | legacy/хранение/UI-интероп; новые сетевые модели — Gson |

`org.json` допустим для уже существующего разбора, хранения и интеропа с UI.
Новый сетевой ответ, новый DTO и новая аналитика — только Gson.

## 3. Аналитика

Аналитика сделана по общим правилам сети:

- транспорт: `data/analytics/AnalyticsTransport.kt` — Retrofit;
- контракт: `data/analytics/AnalyticsApiService.kt`;
- события и состояние: Gson (`AnalyticsEvent`, `AnalyticsState`);
- endpoint: `https://analytics.4mes.dpdns.org/`;
- `Content-Type: application/stream+json`, JSON Lines;
- ключ: `BuildConfig.ANALYTICS_API_KEY`, только из GitHub secret
  `ANALYTICS_API_KEY`. Ключ нельзя коммитить, логировать или печатать в CI.

Правила аналитики:

1. UUID установки — случайный, хранится в `noBackupFilesDir`:
   переживает обновление, не переживает переустановку, не уходит в backup.
2. События: `app_install`, `app_update`, `app_active`, `error`.
3. `app_install`, `app_update` и `error` ставятся в очередь при каждом событии
   и не подавляются 24-часовым окном. `app_active` — отдельный heartbeat
   «client alive»: отправляется дополнительно при запуске UI, если прошло
   больше 24 часов с предыдущего heartbeat.
4. Ошибки отправляются после `Sensitive.scrub` + `AnalyticsSanitizer`.
5. В аналитику не попадают токены, cookie, ФИО, email, телефоны, UUID материалов,
   `student_id`, `person_id`, `markId`, `context`, `activity_url`, длинные
   числовые id и прочие минимально приватные данные.
6. Лимиты: не более 5 запросов в минуту, тело — до 64 КБ (клиент режет на 60 КБ).
7. Ответы endpoint'а не логируем и не читаем в журнал.
8. Новые поля аналитики добавлять только после проверки, что они не ПИИ.

## 3.1. Linux-клиент

Linux-клиент — полноценный GUI на Compose Multiplatform, не «второй сорт».

Модули:

- `:shared` — чистый Kotlin/JVM: `core`, `data`, `api`, `model`, `analytics`.
  Здесь живёт всё, что не зависит от Android SDK.
- `:app` — Android UI и Android-only адаптеры.
- `:linux` — Compose Desktop UI, XDG-хранилище, трей, системный плеер.

Правила:

1. Новая общая логика (парсинг, модели, сеть) идёт в `:shared`, а не
   дублируется в `:app` и `:linux`.
2. Android-специфичные вещи (Context, WebView, `android.util`) в `:shared`
   не попадают: для них делается адаптер в `:app`.
3. Вход на Linux — видимый браузер: кнопка открывает страницу mos.ru,
   пользователь подтверждает вход, токен/cookie возвращаются в приложение.
   Скрытых WebView и JS-мостов нет (см. раздел про WebView).
4. Мультиаккаунт: у каждого аккаунта свой файл сессии, свои токены и cookie.
5. Трей/мини-окно — замена Android-виджетов; данные те же, что в приложении.
6. Обновления Linux-клиента — `ReleaseFeed` (Retrofit + Gson) и установка
   системным менеджером пакетов; авто-скачивания APK-логики здесь нет.

### CDZ на Linux: явное исключение

Историческое правило «CDZ только read-only» относилось к Android-клиенту.
Для Linux-клиента владелец проекта явно разрешил полноценный сценарий:
создание попытки, отправка ответов и завершение попытки через
`CdzNativeClient`. Это **единственное** разрешённое исключение:

- код сосредоточен в `linux/.../CdzScreen.kt` и `shared/.../data/CdzNativeClient.kt`;
- Android-код по-прежнему не должен вызывать запись без отдельного решения;
- в журнал и аналитику не попадают ответы, UUID материалов и попыток.

## 4. Безопасность и приватность

- Не коммитить и не цитировать `log.txt`, `refresh_mos.py`, cookie/token-файлы
  и другие локальные артефакты с секретами.
- Не писать в журнал/аналитику токены, cookie, имена, телефоны, email, адреса,
  номера учеников, материалы, попытки.
- Все новые строки журнала должны проходить через `Sensitive.scrub`.
- Секреты — только через GitHub Actions secrets.

## 5. Архитектура и UI

- Сохранять модульность: сеть — `data`, чистая логика — `core`, экраны — `feature`.
- Сохранять Material 3 Expressive: motion, shape/color morphing, gestures,
  Liquid Glass, shapes, lens, shader.
- Не масштабировать иконки при нажатии/перетаскивании.
- QR-вход — единственный видимый способ входа.
- CDZ: только read-only `GET`/`POST` для чтения. Никогда не вызывать
  `start-attempt`, отправку ответа или `complete_attempt` из новых изменений
  Android-клиента. Исключение — Linux-клиент, см. раздел 3.1.
- Статус CDZ брать из серверных attempts/results; не показывать сырой JSON,
  UUID и ответы `"null"`.
- Мультиаккаунт: у каждого аккаунта отдельные токены, cookie и кэши.

## 6. Сборка, тесты, релизы

- Локально Android SDK/NDK/Gradle не запускать: сборка и тесты Android — только
  GitHub Actions.
- Локальная сборка `:shared` и `:linux` (`./gradlew :shared:test
  :linux:compileKotlin`) допустима — это чистый JVM без Android SDK.
- JVM-тесты обязательны для чистой логики и фильтров.
- Стабильный релиз: только `main` + тег `v*` (например, `v2.5.2`), не pre-release.
- Non-main ветки — только `Android pre-release`.
- Linux-пакеты (deb, AppImage) собирает workflow `Linux`; по тегу `v*` оба
  пакета прикладываются к тому же релизу, что и APK. По push в `linux`
  обновляется пререлиз `linux-nightly` (канал обновлений «Ветка linux»).
- При push stable-тега ночная сборка не должна публиковаться параллельно.
- Перед push: рабочее дерево чистое, секретов нет, CI-конфиг обновлён.

## 7. Definition of Done

- Нет новых `HttpURLConnection`/`URL.openConnection`/ручных JSON-запросов.
- Новые DTO — Gson + `@SerializedName`.
- Тесты добавлены/обновлены.
- CI зелёный.
- Секреты и ПИИ не попали в git, логи, аналитику или релизные заметки.
- Документация обновлена, если изменился контракт или поведение.
