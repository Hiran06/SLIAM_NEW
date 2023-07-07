#!/bin/bash

set -eEuo pipefail

# Switch to required database schema
psql -d $PGDATABASE \
    -c "SET search_path TO $DB_SCHEMA_NAME;"

# Prepare a list with SQL commands to drop all tables inside a schema
psql -d $PGDATABASE --tuples-only --no-align \
    -c "
        SELECT
        'DROP TABLE IF EXISTS \"' || tablename || '\" CASCADE;'
        FROM
          pg_tables WHERE schemaname = '$DB_SCHEMA_NAME';
    " > $OUTPUT_SQL_FILE_NAME

# Drop all tables
psql -d $PGDATABASE -f $OUTPUT_SQL_FILE_NAME 2> /dev/null

# Remove temporary file with SQL commands
rm -rf $OUTPUT_SQL_FILE_NAME
