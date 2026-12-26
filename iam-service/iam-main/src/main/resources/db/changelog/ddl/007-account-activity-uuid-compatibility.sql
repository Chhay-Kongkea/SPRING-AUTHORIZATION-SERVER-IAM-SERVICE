DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'account_activity'
          AND column_name = 'id'
          AND data_type = 'bigint'
    ) THEN
        ALTER TABLE account_activity ALTER COLUMN id DROP IDENTITY IF EXISTS;
        ALTER TABLE account_activity ALTER COLUMN id TYPE UUID USING gen_random_uuid();
    END IF;
END $$;
