-- The shift of a delivery was kept only in memory and was lost on restart
ALTER TABLE deliveries.deliveries ADD COLUMN shift_id integer CHECK (shift_id BETWEEN 0 AND 13);
