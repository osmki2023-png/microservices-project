from contextlib import asynccontextmanager
from datetime import date, timedelta
from typing import List, Optional

import requests
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel

from database import database, orders, order_items

PRODUCT_SERVICE_URL = "http://localhost:8080/products"


class OrderItemIn(BaseModel):
    product_id: int
    quantity: int


class OrderItemOut(OrderItemIn):
    id: int
    order_id: int


class OrderOut(BaseModel):
    id: int
    total_amount: float
    delivery_date: Optional[date] = None
    items: List[OrderItemOut]


@asynccontextmanager
async def lifespan(app):
    await database.connect()
    yield
    await database.disconnect()


app = FastAPI(lifespan=lifespan)


def get_price(product_id: int) -> float:
    try:
        response = requests.get(f"{PRODUCT_SERVICE_URL}/{product_id}", timeout=5)
    except requests.exceptions.RequestException:
        raise HTTPException(status_code=503, detail="Cannot connect to Product service.")

    if response.status_code != 200:
        raise HTTPException(status_code=400, detail=f"Product with id {product_id} not found.")
    return response.json()["price"]


async def get_items(order_id: int):
    rows = await database.fetch_all(order_items.select().where(order_items.c.order_id == order_id))
    return [dict(row._mapping) for row in rows]


@app.post("/orders", response_model=OrderOut, status_code=201)
async def create_order(items: List[OrderItemIn]):
    if not items:
        raise HTTPException(status_code=400, detail="Order is empty.")

    total = round(sum(get_price(item.product_id) * item.quantity for item in items), 2)
    delivery_date = date.today() + timedelta(days=5)

    order_id = await database.execute(
        orders.insert().values(total_amount=total, delivery_date=delivery_date)
    )
    await database.execute_many(
        order_items.insert(),
        [{"order_id": order_id, "product_id": i.product_id, "quantity": i.quantity} for i in items],
    )

    return {
        "id": order_id,
        "total_amount": total,
        "delivery_date": delivery_date,
        "items": await get_items(order_id),
    }


@app.get("/orders", response_model=List[OrderOut])
async def get_orders():
    result = []
    for order in await database.fetch_all(orders.select()):
        result.append({
            "id": order["id"],
            "total_amount": float(order["total_amount"]),
            "delivery_date": order["delivery_date"],
            "items": await get_items(order["id"]),
        })
    return result
