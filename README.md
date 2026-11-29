# YCAI Android — 0.1.0

Стартовый Android-проект универсального ИИ YCAI.

## Текущий статус
- Kotlin + Jetpack Compose
- Экран чата с демонстрационными ответами
- Разделы «Память», «Обучение», «Знания», «Настройки»
- Нейтральная концепция интерфейса
- Основа для дальнейшего подключения гибридного AI Engine

**Важно:** на этом этапе нет подключённой языковой модели, настоящего RAG, сохранения памяти или обучения весов модели. Это будет реализовано в следующих этапах.

## Сборка APK через GitHub Actions
1. Создай пустой репозиторий GitHub с именем `YCAI`.
2. Загрузи в него содержимое этого архива.
3. Открой вкладку Actions и запусти workflow `Build YCAI Android APK` (или дождись запуска после push).
4. Открой успешный запуск workflow.
5. В разделе Artifacts скачай `YCAI-debug-apk`.
6. Распакуй архив и установи `app-debug.apk` на Android.

## Сборка локально
Требуется JDK 17 и Android SDK Platform 35:
```bash
gradle assembleDebug
```
APK появится здесь:
`app/build/outputs/apk/debug/app-debug.apk`

## Следующий этап
Подключить AI Engine через интерфейс-провайдеров, не зашивая секретные API-ключи в APK.


## Email authentication API (FastAPI)

The Android app uses a custom FastAPI service for email/password registration and login.

### Run locally

```bash
cd backend
python -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
export YCAI_JWT_SECRET="$(python -c 'import secrets; print(secrets.token_urlsafe(48))')"
export YCAI_DB_PATH="./data/ycai.db"
uvicorn main:app --host 0.0.0.0 --port 8000
```

API routes:
- `GET /health`
- `POST /v1/auth/register`
- `POST /v1/auth/login`
- `GET /v1/auth/me` (Bearer token)

Passwords are hashed with Argon2; JWT signing secret is supplied through the environment and must never be committed. SQLite stores account records. Back up the database volume.

### Configure Android

Set the server's public HTTPS base URL in `gradle.properties` (do not add secrets here):

```properties
YCAI_API_BASE_URL=https://your-api-domain.example/
```

Then build with `gradle assembleDebug`. The default URL is a placeholder, so authentication will not connect until a real API URL is configured.

### Deployment / security status

This is an initial authentication implementation, not a fully hardened public identity service. Before opening registration to the public, add email verification and password reset through a mail provider, rate limiting / abuse protection, operational monitoring, database backups, and a managed HTTPS reverse proxy. Configure a long random `YCAI_JWT_SECRET` outside Git. Do not expose the API over plain HTTP on the public internet. The Android app currently keeps the bearer token in app-private preferences; use encrypted token storage before a production release.
