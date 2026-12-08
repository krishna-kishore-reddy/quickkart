# QuickKart — full-stack app

QuickKart is a Spring Boot + MySQL backend with a React/Vite frontend.

## Run everything with Docker (recommended)

Requirements: Docker Desktop (or Docker Engine) with the Compose plugin.

```bash
# From the project root (the folder containing docker-compose.yml)
docker compose up --build
```
```bash
Backend needs the folloing env variables

DB_HOST=localhost
DB_PORT=3306
DB_NAME=quickkart
DB_USER=root
DB_PASSWORD=your_mysql_password
```
Wait for the MySQL health check and backend startup. Then open:

- **Frontend:** http://localhost:3000
- **Backend API:** http://localhost:8080/api/products
- **Dashboard API:** http://localhost:8080/api/dashboard

The frontend is served by Nginx. It proxies `/api/*` requests to the backend container, so no local API URL or CORS setup is needed. MySQL data is persisted in the `mysql-data` Docker volume.

Useful commands:

```bash
docker compose ps                 # check containers
docker compose logs -f backend    # backend logs
docker compose logs -f frontend   # frontend logs
docker compose down               # stop containers, keep database data
docker compose down -v             # stop containers AND delete database data
```

Default local demo database settings are in `docker-compose.yml` (database `quickkart`, root password `root123`). Change these before using the app beyond local development.

## Run frontend locally (optional)

Keep MySQL and the backend running, then:

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. For local Vite development, set `server.proxy` in `vite.config.js` to proxy `/api` to `http://localhost:8080`, or use the Docker frontend at port 3000.

## Included UI

- Overview dashboard with revenue chart, order-status counts, recent orders and low-stock alerts
- Orders list with search/status filtering, order detail, and valid lifecycle updates
- Product catalogue with create-product and restock flows
- Create-order flow with stock-aware quantity controls and the backend's tiered discount calculation
- Live event stream connection to `/api/events` plus periodic refresh fallback

## API used

- `GET/POST /api/products`
- `POST /api/products/{id}/restock?qty=10`
- `GET/POST /api/orders`, `GET /api/orders/{id}`
- `PATCH /api/orders/{id}/status` with `{"status":"PACKED"}`
- `GET /api/dashboard`
- `GET /api/events` (Server-Sent Events)
# quickkart
