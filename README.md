# Мікросервіси: Каталог продуктів (Java) + Сервіс замовлень (Python)

Репозиторій містить виконання трьох комплексних завдань з дисципліни «Технологія програмування КС»:

| Завдання | Що зроблено |
|---|---|
| **№1 REST, практичне використання** | REST API для продуктів (Java, Spring Boot) і замовлень (Python, FastAPI). Додано `dueDate` до Product і `deliveryDate` до Order (поточна дата + 5 днів). Скріншоти — у папці `screenshots/`. |
| **№2 Unit-тести + CI/CD** | Тести Java (JUnit 5, Mockito, MockMvc) для всіх CRUD-операцій — успішні й неуспішні сценарії. Тести Python (pytest, TestClient, requests-mock) для `create_order`: успіх, 400, 503. GitHub Actions: `maven.yml`, `python.yml`. |
| **№3 Збереження даних в БД** | Обидва сервіси працюють з MySQL (`microservices_db`). Java — Spring Data JPA, Python — SQLAlchemy + databases. |

## Структура

```
microservices-project/
├── .github/workflows/
│   ├── maven.yml            # CI для Java-сервісу
│   └── python.yml           # CI для Python-сервісу
├── database/schema.sql      # SQL-скрипт створення БД і таблиць
├── product-catalog/         # Java Spring Boot, порт 8080
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/example/productcatalog/
│       │   ├── Product.java
│       │   ├── ProductRepository.java
│       │   ├── ProductService.java
│       │   ├── ProductController.java
│       │   └── ProductCatalogApplication.java
│       ├── main/resources/application.properties
│       └── test/java/com/example/productcatalog/
│           ├── ProductServiceTest.java
│           └── ProductControllerTest.java
├── order-service/           # Python FastAPI, порт 8000
│   ├── requirements.txt
│   ├── database.py
│   ├── main.py
│   └── tests/test_orders.py
└── screenshots/             # скріншоти виконаних команд
```

## Запуск

1. **MySQL.** Запустіть MySQL Server, у MySQL Workbench виконайте `database/schema.sql`.
2. **Пароль.** Вкажіть свій пароль root у `product-catalog/src/main/resources/application.properties` та `order-service/database.py`.
3. **Java-сервіс** (порт 8080):
   ```bash
   cd product-catalog
   mvn spring-boot:run
   ```
4. **Python-сервіс** (порт 8000), у новому терміналі:
   ```bash
   cd order-service
   python -m venv venv
   venv\Scripts\activate        # Windows  (Linux/macOS: source venv/bin/activate)
   pip install -r requirements.txt
   uvicorn main:app --reload
   ```

## Перевірка (curl)

```bash
# Створити продукти
curl -X POST -H "Content-Type: application/json" -d "{\"name\":\"Laptop Pro\",\"price\":1500.99}" http://localhost:8080/products
curl -X POST -H "Content-Type: application/json" -d "{\"name\":\"Wireless Mouse\",\"price\":49.50}" http://localhost:8080/products

# Усі продукти (видно dueDate = сьогодні + 5 днів)
curl http://localhost:8080/products

# Створити замовлення (сума = 1500.99 + 2 * 49.50 = 1599.99)
curl -X POST -H "Content-Type: application/json" -d "[{\"product_id\":1,\"quantity\":1},{\"product_id\":2,\"quantity\":2}]" http://localhost:8000/orders

# Усі замовлення (видно delivery_date = сьогодні + 5 днів)
curl http://localhost:8000/orders
```

Перевірка в MySQL Workbench:
```sql
SELECT * FROM products;
SELECT * FROM orders;
SELECT * FROM order_items;
```

## Тести

```bash
cd product-catalog && mvn test
cd order-service && pytest -v
```

Тести не потребують MySQL: репозиторій і база даних замінені моками, тому вони проходять і в GitHub Actions.
