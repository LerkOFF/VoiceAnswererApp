"""Модели запроса/ответа API. Один запрос — один ответ, без полей history/messages (plan-button-only)."""
from pydantic import BaseModel


class DeviceContext(BaseModel):
    battery_percent: int | None = None
    is_charging: bool | None = None


class AskRequest(BaseModel):
    text: str
    lang: str = "ru"
    device_context: DeviceContext | None = None


class AskResponse(BaseModel):
    answer_text: str
    mode: str | None = None
    need_clarify: bool = False
