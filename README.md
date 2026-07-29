# Bank REST API

Production-ready RESTful API сервис для банковских операций, безопасного управления картами и транзакций между счетами.

---

## Технологический стек

* **Language/Framework:** Java 21, Spring Boot 3
* **Security:** Spring Security, JWT (JSON Web Tokens)
* **Database & ORM:** PostgreSQL, Spring Data JPA / Hibernate
* **Migrations:** Liquibase
* **Cryptography:** AES-128/CBC/PKCS5Padding with dynamic IV (`SecureRandom`)
* **DevOps & Tools:** Docker, Docker Compose, Maven

## Основные API Endpoints

### Authentication (`/auth`)
* `POST /register` — Регистрация нового пользователя
* `POST /login` — Аутентификация и получение JWT

### Admin Cards (`/api/v1/admin/cards`)
* `POST /` — Выпуск новой карты
* `GET /` — Список всех карт
* `GET /{id}` — Получение информации о карте по UUID (только для владельца или ADMIN)
* `PATCH /{id}/block` — Блокировка карты по ID
* `PATCH /{id}/activate` — Активация заблокированной карты по ID
* `DELETE /{id}` — Закрытие карты (баланс должен быть ровно 0)

### Admin User (`/api/v1/admin/users`)
* `GET /` - Список всех пользователей
* `GET /{id}` - Получение пользователя по ID

### User Cards (`/api/v1/user/cards`)
* `GET /` - Получение своих карт
* `GET /{id}` - Получение карты по ID
* `POST /{id}/block` - Блокировка карты по ID

### Transfers (`/api/v1/transfers`)
* `POST /` — Перевод средств между картами

---

## Быстрый запуск

### Предварительные требования
* Docker и Docker Compose
* JDK 17+ (для локальной сборки)

### Запуск через Docker
```bash
# 1. Клонировать репозиторий
git clone [https://github.com/your-username/bank-rest-api.git](https://github.com/your-username/bank-rest-api.git)
cd bank-rest-api

# 2. Создать файл .env в корне проекта и заполнить:
DB_HOST=bank-db
DB_USERNAME=bank-admin
DB_PASSWORD=secretPassword123

ACCESS_SECURITY_KEY=ТвойДлинныйСекретныйКлючДляAccessТокена
REFRESH_SECURITY_KEY=ТвойДлинныйСекретныйКлючДляRefreshТокена
CRYPTO_KEY=12345678901234567890123456789012

# 3. Собрать и запустить контейнеры (App + PostgreSQL)
docker-compose up --build -d
```
### 🔑 Тестовые аккаунты и Роли

1. **Обычный пользователь (USER):**
    * Зарегистрируйтесь через эндпоинт `POST /api/v1/auth/register` (например, с почтой `user@bank.com`).

2. **Администратор (ADMIN):**
    * Зарегистрируйтесь через `POST /api/v1/auth/register` (например, с почтой `admin@bank.com`).
    * Выдайте роль `ADMIN` одной командой в терминале:

   ```bash
   docker exec -it <имя_контейнера_бд> psql -U bank_admin -d bank -c "UPDATE users SET role = 'ADMIN' WHERE email = 'admin@bank.com';"
