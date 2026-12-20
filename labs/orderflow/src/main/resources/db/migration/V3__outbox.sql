CREATE TABLE order_outbox (
 event_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 order_id uuid NOT NULL,
 status varchar(16) NOT NULL CHECK (status IN ('PLACED','CANCELLED')),
 created_at timestamptz NOT NULL DEFAULT now(),
 processed_at timestamptz
);
CREATE INDEX order_outbox_pending ON order_outbox(event_id) WHERE processed_at IS NULL;
CREATE TABLE order_projection (
 order_id uuid PRIMARY KEY,
 status varchar(16) NOT NULL,
 last_event_id bigint NOT NULL
);
CREATE FUNCTION capture_order_event() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
 IF TG_OP = 'INSERT' THEN
   INSERT INTO order_outbox(order_id,status) VALUES (NEW.id,NEW.status);
 ELSIF OLD.status IS DISTINCT FROM NEW.status THEN
   INSERT INTO order_outbox(order_id,status) VALUES (NEW.id,NEW.status);
 END IF;
 RETURN NEW;
END;
$$;
CREATE TRIGGER order_events AFTER INSERT OR UPDATE OF status ON orders
 FOR EACH ROW EXECUTE FUNCTION capture_order_event();
