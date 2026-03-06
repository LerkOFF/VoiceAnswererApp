"""Эндпоинт /ask: один вопрос -> один ответ. Stateless: контекст не храним (plan-button-only)."""
from src.models import AskRequest, AskResponse
from src.llm.answer import answer_question


async def ask(request: AskRequest) -> AskResponse:
    raw = (request.text or "").strip()
    if not raw:
        return AskResponse(
            answer_text="Не расслышала вопрос. Повторите, пожалуйста.",
            mode="error",
            need_clarify=False,
        )
    answer_text, error_text = await answer_question(raw)
    if answer_text:
        return AskResponse(
            answer_text=answer_text,
            mode="llm",
            need_clarify=False,
        )
    return AskResponse(
        answer_text=error_text or "Не удалось получить ответ.",
        mode="error",
        need_clarify=False,
    )
