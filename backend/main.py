import os
import re
import sqlite3
from contextlib import contextmanager
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Iterator

import jwt
from fastapi import Depends, FastAPI, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pydantic import BaseModel, Field
from pwdlib import PasswordHash

APP_NAME = "YCAI API"
SECRET = os.environ.get("YCAI_JWT_SECRET", "")
if len(SECRET) < 32:
    raise RuntimeError("YCAI_JWT_SECRET must contain at least 32 characters")
DB_PATH = os.environ.get("YCAI_DB_PATH", "./data/ycai.db")
TOKEN_MINUTES = int(os.environ.get("YCAI_TOKEN_MINUTES", "10080"))
Path(DB_PATH).parent.mkdir(parents=True, exist_ok=True)
password_hash = PasswordHash.recommended()
bearer = HTTPBearer(auto_error=False)
app = FastAPI(title=APP_NAME, version="0.1.0")


@contextmanager
def db() -> Iterator[sqlite3.Connection]:
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    try:
        yield conn
        conn.commit()
    finally:
        conn.close()


with db() as conn:
    conn.execute("""
        CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            email TEXT NOT NULL UNIQUE,
            password_hash TEXT NOT NULL,
            created_at TEXT NOT NULL
        )
    """)


class Credentials(BaseModel):
    email: str = Field(min_length=5, max_length=254)
    password: str = Field(min_length=10, max_length=128)


class UserOut(BaseModel):
    id: int
    email: str
    created_at: str


class AuthOut(BaseModel):
    access_token: str
    token_type: str = "bearer"
    expires_in: int
    user: UserOut


def normalize_email(value: str) -> str:
    email = value.strip().lower()
    if not re.fullmatch(r"[^\s@]+@[^\s@]+\.[^\s@]+", email):
        raise HTTPException(status_code=422, detail="Введите корректный email")
    return email


def issue_token(user_id: int) -> str:
    now = datetime.now(timezone.utc)
    payload = {
        "sub": str(user_id),
        "iat": now,
        "exp": now + timedelta(minutes=TOKEN_MINUTES),
        "iss": "ycai-api",
    }
    return jwt.encode(payload, SECRET, algorithm="HS256")


def user_from_row(row: sqlite3.Row) -> UserOut:
    return UserOut(id=row["id"], email=row["email"], created_at=row["created_at"])


def auth_response(row: sqlite3.Row) -> AuthOut:
    return AuthOut(
        access_token=issue_token(row["id"]),
        expires_in=TOKEN_MINUTES * 60,
        user=user_from_row(row),
    )


def current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer),
) -> UserOut:
    if credentials is None:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Требуется вход")
    try:
        payload = jwt.decode(credentials.credentials, SECRET, algorithms=["HS256"], issuer="ycai-api")
        user_id = int(payload["sub"])
    except (jwt.InvalidTokenError, KeyError, ValueError):
        raise HTTPException(status_code=401, detail="Сессия недействительна или истекла")
    with db() as conn:
        row = conn.execute(
            "SELECT id, email, created_at FROM users WHERE id = ?", (user_id,)
        ).fetchone()
    if row is None:
        raise HTTPException(status_code=401, detail="Аккаунт не найден")
    return user_from_row(row)


@app.get("/health")
def health():
    return {"status": "ok", "service": "ycai-api"}


@app.post("/v1/auth/register", response_model=AuthOut, status_code=201)
def register(body: Credentials):
    email = normalize_email(body.email)
    hashed = password_hash.hash(body.password)
    created = datetime.now(timezone.utc).isoformat()
    try:
        with db() as conn:
            cur = conn.execute(
                "INSERT INTO users(email, password_hash, created_at) VALUES (?, ?, ?)",
                (email, hashed, created),
            )
            row = conn.execute(
                "SELECT id, email, created_at FROM users WHERE id = ?", (cur.lastrowid,)
            ).fetchone()
    except sqlite3.IntegrityError:
        raise HTTPException(status_code=409, detail="Аккаунт с таким email уже существует")
    return auth_response(row)


@app.post("/v1/auth/login", response_model=AuthOut)
def login(body: Credentials):
    email = normalize_email(body.email)
    with db() as conn:
        row = conn.execute("SELECT * FROM users WHERE email = ?", (email,)).fetchone()
    if row is None or not password_hash.verify(body.password, row["password_hash"]):
        raise HTTPException(status_code=401, detail="Неверный email или пароль")
    return auth_response(row)


@app.get("/v1/auth/me", response_model=UserOut)
def me(user: UserOut = Depends(current_user)):
    return user
