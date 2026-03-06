"""Точка входа backend: FastAPI приложение, CORS, маршрут /ask."""
from dotenv import load_dotenv

load_dotenv()  # загрузить .env до импорта модулей, читающих OPENAI_API_KEY

from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from src.models import AskRequest, AskResponse
from src.routes.ask import ask


@asynccontextmanager
async def lifespan(app: FastAPI):
    yield
    # cleanup if needed


app = FastAPI(
    title="Voice Answerer API",
    description="Один запрос — один ответ. Контекст (история диалога) не сохраняется.",
    version="1.0",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/health")
async def health():
    """Проверка доступности сервиса и наличия ключа."""
    from src.llm.answer import is_key_configured
    return {
        "status": "ok",
        "llm_key_configured": is_key_configured(),
    }


@app.post(
    "/ask",
    response_model=AskResponse,
    summary="Задать вопрос",
    description="Принимает один текст вопроса. Возвращает один ответ. История не хранится.",
)
async def ask_endpoint(request: AskRequest):
    """Один вопрос — один ответ. Контекст прошлых запросов не используется."""
    return await ask(request)
