"""
Unit-тести для ендпоінту create_order (Комплексне завдання №2).

- HTTP-виклики до Java-сервісу підмінені через requests-mock;
- база даних MySQL підмінена моками, тому тести працюють без БД (і в GitHub Actions).
"""
import os
import sys
from datetime import date, timedelta
from types import SimpleNamespace
from unittest.mock import AsyncMock

import pytest
import requests
from fastapi.testclient import TestClient

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), "..")))

import main  # noqa: E402

PRODUCTS_URL = main.PRODUCT_SERVICE_URL


def _row(**data):
    """Імітує рядок, який повертає бібліотека databases."""
    return SimpleNamespace(_mapping=data)


@pytest.fixture
def fake_db(monkeypatch):
    """Замінює методи бази даних на асинхронні моки."""
    db = main.database
    monkeypatch.setattr(db, "execute", AsyncMock(return_value=1))
    monkeypatch.setattr(db, "execute_many", AsyncMock(return_value=None))
    monkeypatch.setattr(db, "fetch_all", AsyncMock(return_value=[
        _row(id=1, order_id=1, product_id=1, quantity=1),
        _row(id=2, order_id=1, product_id=2, quantity=2),
    ]))
    return db


@pytest.fixture
def client():
    # Без "with": lifespan (підключення до MySQL) не запускається
    return TestClient(main.app)


def test_create_order_success(client, fake_db, requests_mock):
    requests_mock.get(f"{PRODUCTS_URL}/1", json={"id": 1, "name": "Laptop Pro", "price": 1500.99})
    requests_mock.get(f"{PRODUCTS_URL}/2", json={"id": 2, "name": "Wireless Mouse", "price": 49.50})

    response = client.post("/orders", json=[
        {"product_id": 1, "quantity": 1},
        {"product_id": 2, "quantity": 2},
    ])

    assert response.status_code == 201
    body = response.json()
    assert body["id"] == 1
    assert body["total_amount"] == pytest.approx(1599.99)
    assert body["delivery_date"] == (date.today() + timedelta(days=5)).isoformat()
    assert len(body["items"]) == 2
    fake_db.execute.assert_awaited_once()
    fake_db.execute_many.assert_awaited_once()


def test_create_order_product_not_found_returns_400(client, fake_db, requests_mock):
    requests_mock.get(f"{PRODUCTS_URL}/999", status_code=404)

    response = client.post("/orders", json=[{"product_id": 999, "quantity": 1}])

    assert response.status_code == 400
    assert "999" in response.json()["detail"]
    fake_db.execute.assert_not_awaited()


def test_create_order_product_service_unavailable_returns_503(client, fake_db, requests_mock):
    requests_mock.get(f"{PRODUCTS_URL}/1", exc=requests.exceptions.ConnectionError)

    response = client.post("/orders", json=[{"product_id": 1, "quantity": 1}])

    assert response.status_code == 503
    assert response.json()["detail"] == "Cannot connect to Product service."
    fake_db.execute.assert_not_awaited()


def test_create_order_empty_list_returns_400(client, fake_db):
    response = client.post("/orders", json=[])

    assert response.status_code == 400
