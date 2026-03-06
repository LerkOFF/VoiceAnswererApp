# Развёртывание на VPS (Ubuntu, Docker, порт 7878)

Сервер: укажите IP или домен вашего VPS, порт **7878**. Без обновления системы и без перезагрузки. Полная версия документа — в **docs/deploy.md**.

---

## 1. Подключиться к серверу

```bash
ssh root@YOUR_VPS_IP
```

(подставьте IP или домен вашего сервера вместо `YOUR_VPS_IP`)

(ввести пароль при запросе)

---

## 2. Загрузить проект на сервер

**Вариант A — через git (если репозиторий уже на GitHub/GitLab):**

```bash
cd /opt
git clone <URL_ВАШЕГО_РЕПОЗИТОРИЯ> babushka-neyro
cd babushka-neyro/backend
```

**Вариант B — без git (скопировать папку вручную):**

На своём ПК упаковать папку `backend` и загрузить на сервер (например через SCP или WinSCP):

- На ПК в папке проекта:
  ```bash
  scp -r backend root@YOUR_VPS_IP:/opt/babushka-neyro/
  ```
- На сервере:
  ```bash
  cd /opt/babushka-neyro/backend
  ```

Убедиться, что на сервере есть файлы: `Dockerfile`, `docker-compose.yml`, `requirements.txt`, папка `src/` со всеми файлами.

---

## 3. Запустить через Docker

На сервере (в каталоге с `docker-compose.yml`):

```bash
cd /opt/babushka-neyro/backend
docker compose up -d --build
```

Проверка:

```bash
docker compose ps
curl -s http://127.0.0.1:7878/health
```

Должен вернуться: `{"status":"ok"}`.

---

## 4. Ответы на вопросы (опционально)

Чтобы помощник отвечал на любые вопросы, задайте на сервере ключ OpenAI (или совместимого API):

```bash
# В каталоге backend создайте файл .env (не коммитить!) или экспортируйте переменную:
export OPENAI_API_KEY=sk-...
docker compose up -d --build
```

Или в `docker-compose.yml` в секции `environment` добавьте/раскомментируйте:
`OPENAI_API_KEY: "sk-ваш-ключ"`.

Опционально: `OPENAI_BASE_URL` (другой API), `OPENAI_MODEL` (по умолчанию `gpt-4o-mini`). Без ключа сервер вернёт подсказку настроить его.

---

## 5. Адрес для приложения

В настройках приложения на телефоне указать:

**`http://YOUR_VPS_IP:7878/`** (подставьте IP или домен вашего сервера)

(со слэшем в конце или без — приложение само добавит)

---

## 6. Фаервол (если порт 7878 закрыт)

Если с телефона не подключается, на сервере открыть порт:

```bash
# для ufw
ufw allow 7878/tcp
ufw status

# не делаем ufw reload/restart если боитесь — просто allow и проверьте
```

Перезагрузка сервера не требуется.

---

## Обновление позже

Загрузить новые файлы в `/opt/babushka-neyro/backend`, затем:

```bash
cd /opt/babushka-neyro/backend
docker compose up -d --build
```

---

## Остановка

```bash
cd /opt/babushka-neyro/backend
docker compose down
```
