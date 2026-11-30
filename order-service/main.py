from contextlib import asynccontextmanager
from datetime import date, timedelta
from typing import List, Optional

import requests
from fastapi import FastAPI, HTTPException, status
from pydantic import BaseModel

from database import database, order_items, orders

PRODUCT_SERVICE_URL = "http://localhost:8080/products"
DELIVERY_DAYS = 5


# --- Моделі Pydantic (контракт API) ---
class OrderItemPayload(BaseModel):
    product_id: int
    quantity: int


class OrderItemResponse(OrderItemPayload):
    id: int
    order_id: int


class OrderResponse(BaseModel):
    id: int
    total_amount: float
    delivery_date: Optional[date] = None
    items: List[OrderItemResponse]


@asynccontextmanager
async def lifespan(app: FastAPI):
    await database.connect()
    yield
    await database.disconnect()


app = FastAPI(title="Сервіс замовлень", lifespan=lifespan)


def get_product_price(product_id: int) -> float:
    """Отримує ціну продукту з Java-сервісу «Каталог продуктів»."""
    try:
        response = requests.get(f"{PRODUCT_SERVICE_URL}/{product_id}", timeout=5)
    except requests.exceptions.RequestException:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Cannot connect to Product service.",
        )
    if response.status_code != 200:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"Product with id {product_id} not found.",
        )
    return float(response.json()["price"])


@app.post("/orders", response_model=OrderResponse, status_code=status.HTTP_201_CREATED)
async def create_order(order_items_payload: List[OrderItemPayload]):
    if not order_items_payload:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail="Order is empty.")

    # 1. Валідація продуктів і розрахунок суми через виклик Java-сервісу
    total_amount = 0.0
    for item in order_items_payload:
        total_amount += get_product_price(item.product_id) * item.quantity
    total_amount = round(total_amount, 2)

    delivery_date = date.today() + timedelta(days=DELIVERY_DAYS)

    # 2. Збереження замовлення в MySQL
    query = orders.insert().values(total_amount=total_amount, delivery_date=delivery_date)
    order_id = await database.execute(query)

    # 3. Збереження позицій замовлення
    items_to_insert = [
        {"order_id": order_id, "product_id": item.product_id, "quantity": item.quantity}
        for item in order_items_payload
    ]
    await database.execute_many(order_items.insert(), items_to_insert)

    created_items = await database.fetch_all(
        order_items.select().where(order_items.c.order_id == order_id)
    )

    return {
        "id": order_id,
        "total_amount": total_amount,
        "delivery_date": delivery_date,
        "items": [dict(row._mapping) for row in created_items],
    }


@app.get("/orders", response_model=List[OrderResponse])
async def get_all_orders():
    all_orders = await database.fetch_all(orders.select())

    results = []
    for order in all_orders:
        items = await database.fetch_all(
            order_items.select().where(order_items.c.order_id == order["id"])
        )
        results.append({
            "id": order["id"],
            "total_amount": float(order["total_amount"]),
            "delivery_date": order["delivery_date"],
            "items": [dict(row._mapping) for row in items],
        })
    return results
