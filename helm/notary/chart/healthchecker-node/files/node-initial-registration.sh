#!/bin/sh
{{ if eq .Values.bashDebug true }}
set -x
pwd
cat -n etc/node.conf
{{ end }}

NETWORK_ROOT_TRUSTSTORE=/opt/corda/certificates/network-root-truststore.jks

# Download psql driver if it doesn't exist

if [ ! -f ~/drivers/postgresql-42.2.12.jar ]
then
    wget https://jdbc.postgresql.org/download/postgresql-42.2.12.jar -P ~/drivers
fi

#
# either download network-root-truststore.jks from specified URL ...
#
{{ if .Values.jksSource }}
curl {{ .Values.jksSource }} -o ${NETWORK_ROOT_TRUSTSTORE}
{{ end }}

#
# ... or wait for network-root-truststore.jks to be available
#
while true
do
    if [ ! -f ${NETWORK_ROOT_TRUSTSTORE} ]
    then
        sleep 10
    else
        echo
        echo "md5/sha256 of ${NETWORK_ROOT_TRUSTSTORE}: "
        md5sum ${NETWORK_ROOT_TRUSTSTORE}    | awk '{print $1}' | xargs printf "   md5sum: %65s\n"
        sha256sum ${NETWORK_ROOT_TRUSTSTORE} | awk '{print $1}' | xargs printf "sha256sum: %65s\n"
        echo
        echo
        break
    fi
done

#
# Check Identity Manager endpoint URL
#
server=$(echo {{ .Values.networkServices.doormanURL }} | sed 's/\(.*\):\(.*\)/\1/' )
port=$(echo {{ .Values.networkServices.doormanURL }} | sed 's/\(.*\):\(.*\)/\2/' )
printf "Identity Manager server:%s\n" "${server}"
printf "  Identity Manager port:%s\n" "${port}"
timeout 10m bash -c 'until printf "" 2>>/dev/null >>/dev/tcp/$0/$1; do echo "Waiting for Identity Manager to be accessible ..."; sleep 5; done' ${server} ${port}


while true
do
    if [ ! -f certificates/nodekeystore.jks ] || [ ! -f certificates/sslkeystore.jks ] || [ ! -f certificates/truststore.jks ]
    then
        sleep 15 # guards against "Failed to find the request with id: ... in approved or done requests. This might happen when the Identity Manager was restarted during the approval process." 
        echo
        echo "Node: running initial registration ..."
        echo
        java -Dcapsule.jvm.args='-Xmx{{ .Values.cordaJarMx }}G' -jar {{ .Values.jarPath }}/corda.jar \
          initial-registration \
        --config-file={{ .Values.configPath }}/node.conf \
        --log-to-console \
        --network-root-truststore ${NETWORK_ROOT_TRUSTSTORE} \
        --network-root-truststore-password {{ .Values.pkiPassword | quote }}
        EXIT_CODE=${?}
        echo
        echo "Initial registration exit code: ${EXIT_CODE}"
        echo
    else
        echo
        echo "Node: already registered to Identity Manager - skipping initial registration."
        echo
        EXIT_CODE="0"
        break
    fi
done

if [ "${EXIT_CODE}" -ne "0" ]
then
    echo
    echo "Node initial registration failed - exit code: ${EXIT_CODE} (error)"
    echo
    echo "Going to sleep for the requested {{ .Values.sleepTimeAfterError }} seconds to let you log in and investigate."
    echo
    sleep {{ .Values.sleepTimeAfterError }}
fi
echo
