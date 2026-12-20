package lab.orderflow;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Local transactional consumer: projection and acknowledgement commit together. */
@Service
class OutboxConsumer {
    private final JdbcTemplate db;
    OutboxConsumer(JdbcTemplate db) { this.db = db; }

    @Transactional
    public int drain(int limit) {
        if (limit < 1 || limit > 100) throw new IllegalArgumentException("limit must be 1..100");
        var events = db.query("""
            SELECT event_id, order_id, status FROM order_outbox
            WHERE processed_at IS NULL ORDER BY event_id LIMIT ? FOR UPDATE SKIP LOCKED
            """, (rs, n) -> new Event(rs.getLong(1), rs.getObject(2, UUID.class), rs.getString(3)), limit);
        for (var event : events) {
            db.update("""
                INSERT INTO order_projection(order_id,status,last_event_id) VALUES (?,?,?)
                ON CONFLICT(order_id) DO UPDATE SET status=EXCLUDED.status,
                    last_event_id=EXCLUDED.last_event_id
                WHERE order_projection.last_event_id < EXCLUDED.last_event_id
                """, event.orderId(), event.status(), event.id());
            db.update("UPDATE order_outbox SET processed_at=now() WHERE event_id=?", event.id());
        }
        return events.size();
    }

    private record Event(long id, UUID orderId, String status) {}
}
