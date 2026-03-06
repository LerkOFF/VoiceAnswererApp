#!/usr/bin/env python3
"""
Скрипт развёртывания backend на VPS по SSH.
Использование: задать переменные окружения и запустить из папки backend.
  set DEPLOY_HOST=your-vps-ip-or-domain
  set DEPLOY_USER=root
  set DEPLOY_PASSWORD=your_password
  python deploy_to_server.py
"""
import os
import sys

def main():
    host = os.environ.get("DEPLOY_HOST", "")
    user = os.environ.get("DEPLOY_USER", "root")
    password = os.environ.get("DEPLOY_PASSWORD", "")
    if not host:
        print("Задайте DEPLOY_HOST в окружении (IP или домен сервера)", file=sys.stderr)
        sys.exit(1)
    if not password:
        print("Задайте DEPLOY_PASSWORD в окружении", file=sys.stderr)
        sys.exit(1)

    try:
        import paramiko
    except ImportError:
        print("Установите paramiko: pip install paramiko", file=sys.stderr)
        sys.exit(1)

    backend_dir = os.path.dirname(os.path.abspath(__file__))
    remote_base = "/opt/babushka-neyro/backend"

    files_to_upload = [
        ("Dockerfile", "Dockerfile"),
        ("docker-compose.yml", "docker-compose.yml"),
        ("requirements.txt", "requirements.txt"),
        ("src/__init__.py", "src/__init__.py"),
        ("src/main.py", "src/main.py"),
        ("src/models.py", "src/models.py"),
        ("src/routes/__init__.py", "src/routes/__init__.py"),
        ("src/routes/ask.py", "src/routes/ask.py"),
        ("src/llm/__init__.py", "src/llm/__init__.py"),
        ("src/llm/answer.py", "src/llm/answer.py"),
        ("src/llm/tools.py", "src/llm/tools.py"),
    ]
    openai_key = (os.environ.get("DEPLOY_OPENAI_API_KEY") or "").strip()

    ssh = paramiko.SSHClient()
    ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    print(f"Подключение к {user}@{host}...")
    ssh.connect(host, username=user, password=password, timeout=30)

    try:
        sftp = ssh.open_sftp()
        # Создать каталоги
        for cmd in [
            f"mkdir -p {remote_base}",
            f"mkdir -p {remote_base}/src",
            f"mkdir -p {remote_base}/src/routes",
            f"mkdir -p {remote_base}/src/llm",
        ]:
            ssh.exec_command(cmd)

        for local_path, remote_path in files_to_upload:
            local = os.path.join(backend_dir, local_path.replace("/", os.sep))
            remote = f"{remote_base}/{remote_path}"
            if os.path.isfile(local):
                print(f"  Загрузка {local_path} -> {remote}")
                sftp.put(local, remote)
            else:
                print(f"  Пропуск (нет файла): {local}")

        openai_base_url = (os.environ.get("DEPLOY_OPENAI_BASE_URL") or "").strip()
        openai_model = (os.environ.get("DEPLOY_OPENAI_MODEL") or "").strip()
        if openai_key or openai_base_url or openai_model:
            print("Запись .env на сервере...")
            lines = []
            if openai_key:
                lines.append(f"OPENAI_API_KEY={openai_key}")
            if openai_base_url:
                lines.append(f"OPENAI_BASE_URL={openai_base_url}")
            if openai_model:
                lines.append(f"OPENAI_MODEL={openai_model}")
            env_content = "\n".join(lines) + "\n"
            with sftp.open(f"{remote_base}/.env", "w") as f:
                f.write(env_content)

        sftp.close()

        print("Запуск docker compose...")
        stdin, stdout, stderr = ssh.exec_command(
            f"cd {remote_base} && docker compose up -d --build",
            get_pty=False,
            timeout=120,
        )
        out = stdout.read().decode(errors="replace")
        err = stderr.read().decode(errors="replace")
        if out:
            safe_out = out.encode(sys.stdout.encoding or "utf-8", errors="replace").decode(sys.stdout.encoding or "utf-8", errors="replace")
            print(safe_out)
        if err and "warning" not in err.lower():
            safe_err = err.encode(sys.stdout.encoding or "utf-8", errors="replace").decode(sys.stdout.encoding or "utf-8", errors="replace")
            print("stderr:", safe_err, file=sys.stderr)
        code = stdout.channel.recv_exit_status()
        if code != 0:
            print(f"Команда завершилась с кодом {code}", file=sys.stderr)
            sys.exit(code)

        print("Проверка /health...")
        stdin, stdout, stderr = ssh.exec_command(
            "curl -s http://127.0.0.1:7878/health",
            timeout=10,
        )
        health = stdout.read().decode().strip()
        print("Ответ:", health)
        if "ok" not in health:
            print("Сервис может быть ещё не готов. Подождите 10 сек и проверьте вручную.", file=sys.stderr)

        print(f"Готово. Адрес для приложения: http://{host}:7878/")
    finally:
        ssh.close()

if __name__ == "__main__":
    main()
