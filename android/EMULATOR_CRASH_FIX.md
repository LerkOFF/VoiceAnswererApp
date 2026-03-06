# Исправление краша эмулятора (vulkan-1.dll + RTSS)

## Что происходит

Краш **EXCEPTION_ACCESS_VIOLATION_READ** в **vulkan-1.dll** при запуске эмулятора обычно вызван конфликтом Vulkan с программами, которые внедряют свой слой в Vulkan:

- **RivaTuner Statistics Server (RTSS)**
- **MSI Afterburner**
- Другие оверлеи/мониторинг GPU

В стеке краша видны **RTSSHooks64.dll** и **RTSSVkLayer64.dll** — это как раз инъекции RivaTuner в Vulkan.

## Решение 1: Отключить Vulkan у эмулятора (рекомендуется)

### Автоматически (PowerShell)

В папке `android` выполните:

```powershell
powershell -ExecutionPolicy Bypass -File fix-emulator-vulkan.ps1
```

Скрипт создаёт/обновляет `%USERPROFILE%\.android\advancedFeatures.ini` с `Vulkan = off`. После этого перезапустите эмулятор (полностью закройте и запустите снова).

### Вручную

1. Откройте папку `C:\Users\<ВашПользователь>\.android\`
2. Создайте или отредактируйте файл **advancedFeatures.ini**.
3. Добавьте или убедитесь, что есть строки:

   ```ini
   Vulkan = off
   GLDirectMem = on
   ```

4. Сохраните файл и перезапустите эмулятор.

## Решение 2: Не запускать эмулятор при включённом RTSS/Afterburner

Перед запуском эмулятора закройте:

- RivaTuner Statistics Server
- MSI Afterburner (если использует RTSS)

После этого можно снова запускать эмулятор. Vulkan при этом остаётся включённым.

## Решение 3: Графика эмулятора через Software

Если нужна максимальная совместимость:

1. **Device Manager** в Android Studio → выберите ваш AVD → **Edit** (иконка карандаша).
2. **Show Advanced Settings**.
3. В разделе **Emulated Performance** → **Graphics** выберите **Software - GLES 2.0** вместо **Automatic** или **Hardware**.
4. Сохраните и перезапустите AVD.

Эмулятор будет работать без Vulkan и без конфликта с RTSS.
