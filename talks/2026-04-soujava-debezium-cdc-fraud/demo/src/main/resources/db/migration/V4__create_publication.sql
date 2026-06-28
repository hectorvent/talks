DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_publication WHERE pubname = 'dbz_pub'
  ) THEN
    CREATE PUBLICATION dbz_pub FOR TABLE transfers;
  END IF;
END
$$;
