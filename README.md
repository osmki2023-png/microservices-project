# microservices-project

Два сервіси: каталог продуктів (Java, Spring Boot) і сервіс замовлень (Python, FastAPI).
Сервіс замовлень бере ціни з каталогу через REST. Дані зберігаються в MySQL.

## Запуск

1. Виконати `database/schema.sql` в MySQL Workbench.
2. Вписати свій пароль від MySQL в `product-catalog/src/main/resources/application.properties` і `order-service/database.py`.
3. Каталог (порт 8080):
   ```
   cd product-catalog
   mvn spring-boot:run
   ```
4. Замовлення (порт 8000):
   ```
   cd order-service
   pip install -r requirements.txt
   uvicorn main:app --reload
   ```

## Перевірка

```
curl -X POST -H "Content-Type: application/json" -d '{"name":"Laptop Pro","price":1500.99}' localhost:8080/products
curl -X POST -H "Content-Type: application/json" -d '{"name":"Wireless Mouse","price":49.50}' localhost:8080/products
curl -X POST -H "Content-Type: application/json" -d '[{"product_id":1,"quantity":1},{"product_id":2,"quantity":2}]' localhost:8000/orders
curl localhost:8000/orders
```

## Тести

```
cd product-catalog && mvn test
cd order-service && pytest
```

Тести запускаються автоматично в GitHub Actions при кожному push.
