# API, развёртывание и эмулятор

## API бэкенда

Базовый URL: `http://your-server:7878`. Формат: **один запрос — один ответ**, контекст не сохраняется. Swagger: `http://your-server:7878/docs`.

### GET /health

Проверка доступности. Ответ `200 OK`: `{"status": "ok"}`.

### POST /ask

**Тело запроса:** `text` (обязательно), `lang` (по умолчанию `"ru"`), `device_context` с опционально `battery_percent`, `is_charging`.

**Ответ:** `answer_text`, `mode` (например `"facts:wikidata"`, `"placeholder"`, `"error"`), `need_clarify`. Коды: 200 — успех, 422 — валидация, 500 — ошибка сервера.

---

## Развёртывание на VPS

Сервер: IP или домен, порт **7878**. Подключение: `ssh root@YOUR_VPS_IP`.

**Загрузка проекта:** через git — `git clone <URL> babushka-neyro` в `/opt`, затем `cd babushka-neyro/backend`. Без git: `scp -r backend root@YOUR_VPS_IP:/opt/babushka-neyro/`. На сервере должны быть Dockerfile, docker-compose.yml, requirements.txt, папка src/.

**Запуск:** на сервере в каталоге backend:
```bash
docker compose up -d --build
```
Проверка: `curl -s http://127.0.0.1:7878/health` → `{"status":"ok"}`.

**OpenAI:** в backend создать `.env` (не коммитить) или в docker-compose: `OPENAI_API_KEY=sk-...`. Опционально `OPENAI_BASE_URL`, `OPENAI_MODEL`. Без ключа сервер вернёт подсказку.

**Адрес для приложения:** в настройках указать `http://YOUR_VPS_IP:7878/` (подставить свой IP или домен).

**Фаервол:** при необходимости `ufw allow 7878/tcp`.

**Обновление:** загрузить новые файлы в `/opt/babushka-neyro/backend`, затем `docker compose up -d --build`. **Остановка:** `docker compose down`.

---

## Эмулятор: краш Vulkan + RTSS

Краш **EXCEPTION_ACCESS_VIOLATION_READ** в **vulkan-1.dll** часто из‑за RivaTuner (RTSS) / MSI Afterburner, внедряющих слой в Vulkan.

**Решение 1 (рекомендуется):** отключить Vulkan у эмулятора. В папке `android`: `powershell -ExecutionPolicy Bypass -File fix-emulator-vulkan.ps1`, затем перезапустить эмулятор. Вручную: в `%USERPROFILE%\.android\advancedFeatures.ini` добавить `Vulkan = off` и `GLDirectMem = on`.

**Решение 2:** перед запуском эмулятора закрыть RTSS и MSI Afterburner.

**Решение 3:** в Android Studio → Device Manager → Edit AVD → Show Advanced Settings → Graphics: **Software - GLES 2.0**.
