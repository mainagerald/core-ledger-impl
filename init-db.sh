#!/bin/bash
set -e


echo "Creating database and user..."

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    -- Grant all privileges on database
    GRANT ALL PRIVILEGES ON DATABASE ledger TO ledger_user;
    
    -- Grant schema privileges
    GRANT ALL ON SCHEMA public TO ledger_user;
    
    -- Grant default privileges for future tables
    ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO ledger_user;
    ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON SEQUENCES TO ledger_user;
    
    -- Create extension if needed (for UUID support, etc.)
    -- CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
EOSQL

echo "Database setup successful!"
