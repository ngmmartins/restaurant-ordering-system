# 📋 REST API — curl Commands

Base URLs (local docker-compose):
- Menu service:     `http://localhost:8081`
- Ordering service: `http://localhost:8082`
- Kitchen service:  `http://localhost:8083`
- Waiter service:   `http://localhost:8084`

> **Note:** All commands use `-i` to show HTTP headers and body.
> Keep `| jq` out of `-i` commands because headers make the output non-JSON.

---

## 🥗 Menu Service

### List all available menu items for restaurant 1
```bash
curl -si http://localhost:8081/restaurant/1/menu
```

### Get a single menu item
```bash
curl -si http://localhost:8081/restaurant/1/menu/1
```

### Get a menu item that does not exist (404 example)
```bash
curl -si http://localhost:8081/restaurant/1/menu/999
```

### Health check
```bash
curl -si http://localhost:8081/actuator/health
```

---

## 🧾 Ordering Service

### Place an order at table 3
```bash
curl -si -X POST http://localhost:8082/restaurant/1/table/3/order \
  -H "Content-Type: application/json" \
  -d '{
    "items": [
      { "menuItemId": 1, "quantity": 1 },
      { "menuItemId": 3, "quantity": 2 }
    ]
  }'
```

### Place an order with no items (400 example)
```bash
curl -si -X POST http://localhost:8082/restaurant/1/table/3/order \
  -H "Content-Type: application/json" \
  -d '{"items":[]}'
```

### Get order status
```bash
curl -si http://localhost:8082/restaurant/1/order/1
```

### Get an order that does not exist (404 example)
```bash
curl -si http://localhost:8082/restaurant/1/order/999
```

### List all orders for a table
```bash
curl -si http://localhost:8082/restaurant/1/table/3/order
```

### Health check
```bash
curl -si http://localhost:8082/actuator/health
```

---

## 👨‍🍳 Kitchen Service

### List all open kitchen tickets
```bash
curl -si http://localhost:8083/restaurant/1/ticket
```

### Get a specific ticket
```bash
curl -si http://localhost:8083/restaurant/1/ticket/1
```

### Get a ticket that does not exist (404 example)
```bash
curl -si http://localhost:8083/restaurant/1/ticket/999
```

### Mark a dish as ready
```bash
curl -si -X PUT http://localhost:8083/restaurant/1/ticket/1/item/1/ready
```

### Health check
```bash
curl -si http://localhost:8083/actuator/health
```

---

## 🛎️ Waiter Service

### List all pending deliveries
```bash
curl -si http://localhost:8084/restaurant/1/delivery/pending
```

### Mark a dish as served
```bash
curl -si -X PUT http://localhost:8084/restaurant/1/delivery/1/serve
```

### Mark a delivery that does not exist (404 example)
```bash
curl -si -X PUT http://localhost:8084/restaurant/1/delivery/999/serve
```

### Health check
```bash
curl -si http://localhost:8084/actuator/health
```

---

## 🔄 Full Order-to-Table Cycle

```bash
# Step 1 — Place order at table 5
curl -si -X POST http://localhost:8082/restaurant/1/table/5/order \
  -H "Content-Type: application/json" \
  -d '{"items":[{"menuItemId":2,"quantity":1},{"menuItemId":5,"quantity":1}]}'

# Step 2 — Poll order status
curl -si http://localhost:8082/restaurant/1/order/1

# Step 3 — Check kitchen tickets
curl -si http://localhost:8083/restaurant/1/ticket

# Step 4 — Mark item ready
curl -si -X PUT http://localhost:8083/restaurant/1/ticket/1/item/1/ready

# Step 5 — Check waiter pending deliveries
curl -si http://localhost:8084/restaurant/1/delivery/pending

# Step 6 — Mark delivery served
curl -si -X PUT http://localhost:8084/restaurant/1/delivery/1/serve

# Step 7 — Poll order again
curl -si http://localhost:8082/restaurant/1/order/1
```

---

## 🐇 RabbitMQ Management

```bash
curl -si -u guest:guest http://localhost:15672/api/queues
curl -si -u guest:guest http://localhost:15672/api/queues/%2F/order.placed.dlq
curl -si -u guest:guest http://localhost:15672/api/queues/%2F/dish.ready.dlq
curl -si -u guest:guest http://localhost:15672/api/queues/%2F/dish.served.dlq
```

> RabbitMQ Management UI: `http://localhost:15672` (`guest`/`guest`).
