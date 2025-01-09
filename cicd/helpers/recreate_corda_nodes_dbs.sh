#!/bin/bash
# recreate_corda_nodes_dbs.sh
set -eEuo pipefail

function get_node_name_without_env() {
    echo "$1" | cut -d'-' -f2
}

for node in $(kubectl get deploy -A -l role-env="${CORDA_ENV}-corda-worker" -o jsonpath="{.items[*].metadata.name}"); do
    node_name=$(get_node_name_without_env "$node")
    node_db="${CORDA_ENV}_${CORDA_NODE_DB_PREFIX}_${node_name}"

    # Maximum number of attempts to terminate sessions
    max_attempts=10
    attempt=0

    # Loop to terminate all sessions until none are left or max attempts are reached
    # echo "Terminate all connections and recreate database: $node_db"
    while true; do
        active_sessions=$(psql -t -c "
            SELECT COUNT(*)
            FROM pg_stat_activity
            WHERE datname = '${node_db}'
                AND pid <> pg_backend_pid()
                AND usename = '${PGUSER}';
        ")

        if [ "$active_sessions" -eq 0 ]; then
            break
        fi

        if [ "$attempt" -ge "$max_attempts" ]; then
            echo "Failed to terminate all sessions after $max_attempts attempts. Exiting."
            exit 1
        fi

        echo "Attempt $((attempt + 1)): There are $active_sessions active sessions of DB: $node_db. Terminating them..."

        psql -c "
            SELECT pg_terminate_backend(pg_stat_activity.pid)
            FROM pg_stat_activity
            WHERE datname = '${node_db}'
                AND pid <> pg_backend_pid()
                AND usename = '${PGUSER}';
        "
        sleep 5
        attempt=$((attempt + 1))
    done

    # Attempt to drop the database with a retry mechanism
    for attempt in {1..5}; do
        psql -c "DROP DATABASE IF EXISTS ${node_db};" && break
        echo "Attempt $attempt failed. Retrying..."
        sleep 2
    done

    psql -c "CREATE DATABASE ${node_db};"
done