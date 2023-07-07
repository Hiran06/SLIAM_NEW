#!/bin/bash

set -eEuo pipefail

function get_node_name_without_env() {
    echo $1 | cut -d'-' -f2
}

for node in $(kubectl get deploy -A -l role-env="${CORDA_ENV}-corda-worker" -o jsonpath="{.items[*].metadata.name}"); do
    node_name=$(get_node_name_without_env $node)
    node_db=${CORDA_ENV}_${CORDA_NODE_DB_PREFIX}_${node_name}

    echo "Terminate all connections and recreate database: $node_db"
    psql \
        -c "
            SELECT pg_terminate_backend(pg_stat_activity.pid)
            FROM pg_stat_activity
            WHERE datname = '$node_db'
                AND pid <> pg_backend_pid();
        "
    psql -c "DROP DATABASE IF EXISTS $node_db;"
    psql -c "CREATE DATABASE $node_db;"
done
