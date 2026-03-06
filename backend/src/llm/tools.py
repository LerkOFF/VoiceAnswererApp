"""Инструменты для LLM: веб-поиск (DuckDuckGo HTML) и погода (wttr.in)."""
import json
import logging
import re
from datetime import datetime
from html import unescape
from typing import Any
from zoneinfo import ZoneInfo

# Вся дата в приложении — по Москве.
MOSCOW_TZ = ZoneInfo("Europe/Moscow")

WEEKDAYS_RU = ("понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье")
MONTHS_RU = (
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)

import httpx

logger = logging.getLogger(__name__)

_SEARCH_UA = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
)

TOOL_DEFINITIONS: list[dict[str, Any]] = [
    {
        "type": "function",
        "function": {
            "name": "web_search",
            "description": (
                "Поиск актуальной информации в интернете. "
                "Используй когда нужны свежие данные: новости, цены, события, факты, "
                "тексты песен, цитаты, сайты и т.д."
            ),
            "parameters": {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Поисковый запрос на любом языке",
                    },
                },
                "required": ["query"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "get_weather",
            "description": (
                "Получить текущую погоду и прогноз для указанного города. "
                "Используй когда пользователь спрашивает о погоде."
            ),
            "parameters": {
                "type": "object",
                "properties": {
                    "city": {
                        "type": "string",
                        "description": "Название города (на русском или английском)",
                    },
                },
                "required": ["city"],
            },
        },
    },
]


def _strip_tags(html: str) -> str:
    return unescape(re.sub(r"<[^>]+>", "", html)).strip()


async def execute_tool(name: str, arguments: dict[str, Any]) -> str:
    """Выполняет инструмент по имени и возвращает результат как строку."""
    try:
        if name == "web_search":
            return await _web_search(arguments.get("query", ""))
        if name == "get_weather":
            return await _get_weather(arguments.get("city", ""))
        return json.dumps({"error": f"Неизвестный инструмент: {name}"}, ensure_ascii=False)
    except Exception as e:
        logger.exception("Tool %s failed", name)
        return json.dumps({"error": str(e)}, ensure_ascii=False)


async def _web_search(query: str, max_results: int = 5) -> str:
    if not query.strip():
        return json.dumps({"error": "Пустой запрос"}, ensure_ascii=False)

    async with httpx.AsyncClient(timeout=15, follow_redirects=True) as client:
        resp = await client.get(
            "https://html.duckduckgo.com/html/",
            params={"q": query},
            headers={"User-Agent": _SEARCH_UA},
        )

    if resp.status_code != 200:
        return json.dumps({"error": f"DuckDuckGo HTTP {resp.status_code}"}, ensure_ascii=False)

    html = resp.text
    titles = re.findall(r'class="result__a"[^>]*>(.*?)</a>', html, re.DOTALL)
    snippets = re.findall(r'class="result__snippet"[^>]*>(.*?)</a>', html, re.DOTALL)
    urls = re.findall(r'class="result__url"[^>]*>(.*?)</a>', html, re.DOTALL)

    if not titles:
        return json.dumps({"results": [], "message": "Ничего не найдено"}, ensure_ascii=False)

    compact = []
    for i in range(min(max_results, len(titles))):
        compact.append({
            "title": _strip_tags(titles[i]),
            "snippet": _strip_tags(snippets[i]) if i < len(snippets) else "",
            "url": _strip_tags(urls[i]) if i < len(urls) else "",
        })
    return json.dumps(compact, ensure_ascii=False)


async def _get_weather(city: str) -> str:
    if not city.strip():
        return json.dumps({"error": "Не указан город"}, ensure_ascii=False)

    url = f"https://wttr.in/{city}?format=j1&lang=ru"
    async with httpx.AsyncClient(timeout=10) as client:
        resp = await client.get(url)
        resp.raise_for_status()
        data = resp.json()

    current = data.get("current_condition", [{}])[0]
    area = data.get("nearest_area", [{}])[0]

    area_name = city
    area_names = area.get("areaName", [])
    if area_names:
        area_name = area_names[0].get("value", city)

    weather_desc = ""
    desc_list = current.get("lang_ru", current.get("weatherDesc", []))
    if desc_list:
        weather_desc = desc_list[0].get("value", "")

    now = datetime.now(MOSCOW_TZ)
    day_num = now.day
    month_ru = MONTHS_RU[now.month - 1]
    weekday_ru = WEEKDAYS_RU[now.weekday()]
    date_phrase = f"{day_num} {month_ru}, {weekday_ru}"

    result = {
        "today": date_phrase,
        "city": area_name,
        "temp_c": current.get("temp_C", "?"),
        "feels_like_c": current.get("FeelsLikeC", "?"),
        "description": weather_desc,
        "humidity": current.get("humidity", "?"),
        "wind_kmph": current.get("windspeedKmph", "?"),
    }

    forecast_days = data.get("weather", [])[:3]
    forecast = []
    for day in forecast_days:
        forecast.append({
            "date": day.get("date", ""),
            "max_c": day.get("maxtempC", ""),
            "min_c": day.get("mintempC", ""),
        })
    result["forecast"] = forecast

    return json.dumps(result, ensure_ascii=False)
