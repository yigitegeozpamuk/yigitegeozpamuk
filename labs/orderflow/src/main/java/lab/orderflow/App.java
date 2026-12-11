package lab.orderflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.UUID;

@SpringBootApplication
public class App {
    public static void main(String[] args) { SpringApplication.run(App.class, args); }
}

record OrderRequest(String sku, int quantity) {}
record Order(UUID id, String sku, int quantity) {}

@Service
class Orders {
    private final JdbcTemplate db;
    Orders(JdbcTemplate db) { this.db = db; }

    @Transactional
    public Order place(UUID id, OrderRequest request) {
        if (request == null || request.sku() == null ||
            !request.sku().matches("[A-Za-z0-9_-]{1,64}") || request.quantity() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid order");
        // Claim the idempotency key before touching inventory. PostgreSQL waits
        // for a competing insert to commit or roll back.
        int claimed = db.update("INSERT INTO orders(id,sku,quantity) VALUES (?,?,?) ON CONFLICT(id) DO NOTHING",
            id, request.sku(), request.quantity());
        if (claimed == 0) {
            Order existing = db.queryForObject("SELECT id,sku,quantity FROM orders WHERE id=?",
                (rs,n) -> new Order(rs.getObject("id", UUID.class),rs.getString("sku"),rs.getInt("quantity")), id);
            if (!existing.sku().equals(request.sku()) || existing.quantity() != request.quantity())
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key reused");
            return existing;
        }
        int changed = db.update("UPDATE inventory SET available=available-? WHERE sku=? AND available>=?",
            request.quantity(),request.sku(),request.quantity());
        if (changed != 1)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unavailable stock");
        return new Order(id,request.sku(),request.quantity());
    }
}

@RestController
@RequestMapping("/orders")
class OrderController {
    private final Orders orders;
    OrderController(Orders orders) { this.orders = orders; }
    @PutMapping("/{id}")
    Order place(@PathVariable UUID id, @RequestBody OrderRequest request) {
        return orders.place(id,request);
    }
}
