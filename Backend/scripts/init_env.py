"""Create local-only credentials without printing or overwriting secrets."""
from pathlib import Path
import os
import secrets

destination = Path(__file__).resolve().parent.parent / ".env"
values = {
    "DB_PASSWORD": secrets.token_hex(24),
    "MYSQL_ROOT_PASSWORD": secrets.token_hex(24),
    "REDIS_PASSWORD": secrets.token_hex(24),
    "S3_ACCESS_KEY": secrets.token_hex(12),
    "S3_SECRET_KEY": secrets.token_hex(24),
    "FRONTEND_URL": "http://127.0.0.1:3000",
    "BACKEND_PORT": "8081",
    "MYSQL_PORT": "3308",
    "REDIS_PORT": "6380",
    "MAIL_SMTP_PORT": "1026",
    "MAIL_UI_PORT": "8026",
    "S3_PORT": "9002",
    "S3_CONSOLE_PORT": "9003",
}

try:
    descriptor = os.open(destination, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600)
except FileExistsError:
    print("Existing .env preserved; credentials were not changed.")
else:
    with os.fdopen(descriptor, "w") as output:
        output.write("".join(f"{key}={value}\n" for key, value in values.items()))
    print("Created local .env with generated credentials. Values were not printed.")
