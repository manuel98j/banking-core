-- Supports the daily execution: the authorized transfers whose execution date has come.

CREATE INDEX transfer_status_execution_date_idx ON transfer (status, execution_date);
