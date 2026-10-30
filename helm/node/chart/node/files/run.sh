#!/bin/sh
{{ if eq .Values.bashDebug true }}
set -x
{{ end }}

# Download versioned cordapp from artifact repo, add version number to values.yaml

# Download psql driver if it doesn't exist

if [ ! -f ~/drivers/postgresql-42.2.12.jar ]
then
    wget https://jdbc.postgresql.org/download/postgresql-42.2.12.jar -P ~/drivers
fi

#
# main run
#
if [ -f {{ .Values.jarPath }}/corda.jar ]
then
{{ if eq .Values.bashDebug true }}
    sha256sum {{ .Values.jarPath }}/corda.jar 
{{ end }}
    echo
    echo "NODE: Run database migration ..."
    echo
    java -jar {{ .Values.jarPath }}/corda.jar run-migration-scripts --core-schemas --app-schemas -f {{ .Values.configPath }}/node.conf
    EXIT_CODE=${?}
    echo
    echo "NODE: Starting Corda node ..."
    echo
    java -jar {{ .Values.jarPath }}/corda.jar -f {{ .Values.configPath }}/node.conf
    EXIT_CODE=${?}
else
    echo "Missing Corda jar file in {{ .Values.jarPath }} directory:"
    ls -al {{ .Values.jarPath }}
    EXIT_CODE=110
fi

if [ "${EXIT_CODE}" -ne "0" ]
then
    HOW_LONG={{ .Values.sleepTimeAfterError }}
    echo
    echo "Node failed - exit code: ${EXIT_CODE} (error)"
    echo
    echo "Going to sleep for requested ${HOW_LONG} seconds to let you login and investigate."
    echo
    sleep ${HOW_LONG}
fi

echo
