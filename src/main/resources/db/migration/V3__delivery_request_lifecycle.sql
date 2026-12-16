-- Lifecycle of a delivery request:
--   WAIT      the order waits to be placed on a delivery
--   ASSIGNED  the order is on a delivery that has not left yet
--   SENT      the truck has left with the order
--   ARRIVED   the order has reached the branch and can be received
ALTER TABLE deliveries.delivery_requests DROP CONSTRAINT delivery_requests_status_check;
ALTER TABLE deliveries.delivery_requests
    ALTER COLUMN status SET NOT NULL,
    ADD CONSTRAINT delivery_requests_status_check CHECK (status IN ('WAIT', 'ASSIGNED', 'SENT', 'ARRIVED'));
