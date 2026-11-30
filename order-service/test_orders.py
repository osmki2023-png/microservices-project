from datetime import date, timedelta
from types import SimpleNamespace
from unittest.mock import AsyncMock

import pytest
import requests
from fastapi.testclient import TestClient

import main

URL = main.PRODUCT_SERVICE_URL


@pytest.fixture
def db(monkeypatch):
    # підміняємо базу, щоб тести не потребували MySQL
    rows = [
        SimpleNamespace(_mapping={"id": 1, "order_id": 1, "product_id": 1, "quantity": 1}),
        SimpleNamespace(_mapping={"id": 2, "order_id": 1, "product_id": 2, "quantity": 2}),
    ]
    monkeypatch.setattr(main.database, "execute", AsyncMock(return_value=1))
    monkeypatch.setattr(main.database, "execute_many", AsyncMock())
    monkeypatch.setattr(main.database, "fetch_all", AsyncMock(return_value=rows))
    return main.database


client = TestClient(main.app)


def test_create_order(db, requests_mock):
    requests_mock.get(f"{URL}/1", json={"id": 1, "price": 1500.99})
    requests_mock.get(f"{URL}/2", json={"id": 2, "price": 49.50})

    response = client.post("/orders", json=[
        {"product_id": 1, "quantity": 1},
        {"product_id": 2, "quantity": 2},
    ])

    assert response.status_code == 201
    body = response.json()
    assert body["total_amount"] == pytest.approx(1599.99)
    assert body["delivery_date"] == str(date.today() + timedelta(days=5))
    assert len(body["items"]) == 2


def test_product_not_found(db, requests_mock):
    requests_mock.get(f"{URL}/999", status_code=404)

    response = client.post("/orders", json=[{"product_id": 999, "quantity": 1}])

    assert response.status_code == 400
    db.execute.assert_not_awaited()


def test_product_service_down(db, requests_mock):
    requests_mock.get(f"{URL}/1", exc=requests.exceptions.ConnectionError)

    response = client.post("/orders", json=[{"product_id": 1, "quantity": 1}])

    assert response.status_code == 503
    db.execute.assert_not_awaited()


def test_empty_order(db):
    assert client.post("/orders", json=[]).status_code == 400
