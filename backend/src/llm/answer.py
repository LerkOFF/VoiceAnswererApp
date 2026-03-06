"""Ответ на один вопрос через OpenAI (или совместимый API). Поддержка tool-calling для веб-поиска и погоды."""
import json
import logging
import os
import re

import openai
from openai import AsyncOpenAI

from src.llm.tools import TOOL_DEFINITIONS, execute_tool

logger = logging.getLogger(__name__)

TIMEOUT_SEC = 25
MAX_TOOL_ROUNDS = 3

_INLINE_TOOL_RE = re.compile(
    r"<(web_search|get_weather)>(.*?)</\1>",
    re.DOTALL,
)

SYSTEM_PROMPT = """Ты голосовой помощник. Отвечай на вопрос пользователя кратко, одним-тремя предложениями, на русском языке.
Ответ будет озвучиваться (TTS), поэтому: без списков и пунктов, без сложных цифр — округляй, пиши числа словами где уместно.
Один вопрос — один ответ. Не упоминай предыдущие сообщения.

ПРАВИЛО: ВСЕГДА используй инструмент web_search, если вопрос касается:
- текстов песен, стихов, цитат
- погоды (используй get_weather)
- новостей, событий, дат
- цен, курсов, статистики
- любых фактов, в которых ты не уверен на 100%
- информации о сайтах, компаниях, людях
НИКОГДА не говори «точно не знаю» или «не уверен» — вместо этого СНАЧАЛА поищи через web_search, и только если поиск не дал результата, скажи что не удалось найти.
Не выдумывай факты. Лучше поискать и ответить точно, чем гадать.

Погода: когда отвечаешь о погоде, ВСЕГДА начинай с даты и дня недели (поле today в результате get_weather), затем говори погоду. Пример: «Сегодня 7 марта, суббота. В Москве плюс 5, облачно, ночью будет -7»"""


def _get_config() -> tuple[str, str | None, str]:
    """Читает конфигурацию LLM из окружения при каждом вызове (не при импорте)."""
    api_key = (os.environ.get("OPENAI_API_KEY") or "").strip()
    base_url = os.environ.get("OPENAI_BASE_URL")
    model = os.environ.get("OPENAI_MODEL", "llama-3.3-70b-versatile")
    return api_key, base_url, model


def is_key_configured() -> bool:
    key, _, _ = _get_config()
    return bool(key)


def _parse_inline_tool_calls(text: str) -> list[tuple[str, dict]]:
    """Парсит текстовые вызовы вида <web_search>{"query":"..."}</web_search> из ответа модели."""
    results: list[tuple[str, dict]] = []
    for match in _INLINE_TOOL_RE.finditer(text):
        fn_name = match.group(1)
        raw_args = match.group(2).strip()
        try:
            fn_args = json.loads(raw_args)
        except json.JSONDecodeError:
            if fn_name == "web_search":
                fn_args = {"query": raw_args}
            elif fn_name == "get_weather":
                fn_args = {"city": raw_args}
            else:
                fn_args = {}
        results.append((fn_name, fn_args))
    return results


async def answer_question(question: str) -> tuple[str | None, str | None]:
    """Возвращает (ответ, ошибка). Ровно одно из них будет не None."""
    if not (question or "").strip():
        return None, "Пустой вопрос."

    api_key, base_url, model = _get_config()
    if not api_key:
        logger.warning("OPENAI_API_KEY не задан в окружении")
        return None, "Ключ OpenAI не настроен на сервере."

    client = AsyncOpenAI(
        api_key=api_key,
        base_url=base_url or None,
        timeout=TIMEOUT_SEC,
    )

    messages: list[dict] = [
        {"role": "system", "content": SYSTEM_PROMPT},
        {"role": "user", "content": question.strip()},
    ]

    try:
        for _round in range(MAX_TOOL_ROUNDS + 1):
            response = await client.chat.completions.create(
                model=model,
                messages=messages,
                tools=TOOL_DEFINITIONS,
                tool_choice="auto",
                max_tokens=300,
                temperature=0.3,
            )
            choice = response.choices[0]

            # --- Structured tool calls (OpenAI-style) ---
            if choice.finish_reason == "tool_calls" or choice.message.tool_calls:
                messages.append(choice.message)  # type: ignore[arg-type]
                for tc in choice.message.tool_calls or []:
                    fn_name = tc.function.name
                    try:
                        fn_args = json.loads(tc.function.arguments)
                    except json.JSONDecodeError:
                        fn_args = {}
                    logger.info("Tool call (structured): %s(%s)", fn_name, fn_args)
                    result = await execute_tool(fn_name, fn_args)
                    messages.append({
                        "role": "tool",
                        "tool_call_id": tc.id,
                        "content": result,
                    })
                continue

            text = (choice.message.content or "").strip()

            # --- Fallback: inline text tool calls like <web_search>...</web_search> ---
            inline_calls = _parse_inline_tool_calls(text)
            if inline_calls:
                tool_results_parts: list[str] = []
                for fn_name, fn_args in inline_calls:
                    logger.info("Tool call (inline-text): %s(%s)", fn_name, fn_args)
                    result = await execute_tool(fn_name, fn_args)
                    tool_results_parts.append(result)

                messages.append({"role": "assistant", "content": text})
                combined = "\n\n".join(tool_results_parts)
                messages.append({"role": "user", "content": f"Результаты инструментов:\n{combined}\n\nТеперь ответь на вопрос пользователя кратко, используя эти данные. НЕ выводи теги инструментов в ответе."})
                continue

            if text:
                return text, None
            return None, "Модель вернула пустой ответ."

        last_content = (response.choices[0].message.content or "").strip()
        last_content = _INLINE_TOOL_RE.sub("", last_content).strip()
        return last_content or None, None if last_content else "Модель не смогла ответить после вызовов инструментов."

    except openai.AuthenticationError:
        logger.error("OpenAI AuthenticationError: неправильный ключ")
        return None, "Ключ OpenAI неправильный. Проверьте его на сервере."
    except openai.PermissionDeniedError:
        logger.error("OpenAI PermissionDeniedError")
        return None, "Нет доступа к API. Проверьте ключ и разрешения."
    except openai.RateLimitError:
        logger.error("OpenAI RateLimitError")
        return None, "Превышен лимит запросов. Попробуйте позже."
    except openai.NotFoundError as e:
        logger.error("OpenAI NotFoundError: %s", e.message)
        return None, f"Модель {model} не найдена. Проверьте OPENAI_MODEL."
    except openai.APIConnectionError as e:
        logger.error("OpenAI APIConnectionError: %s", e)
        return None, "Нет связи с OpenAI API."
    except openai.APIStatusError as e:
        logger.error("OpenAI APIStatusError %s: %s", e.status_code, e.message)
        return None, f"Ошибка OpenAI ({e.status_code})."
    except Exception as e:
        logger.exception("Unexpected error in answer_question")
        return None, f"Непредвиденная ошибка: {type(e).__name__}"
