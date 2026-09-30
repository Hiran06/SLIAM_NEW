#!/bin/sh
{{ if eq .Values.bashDebug true }}
set -x
pwd
cat -n etc/notary.conf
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
# we start CENM services up almost in parallel so wait until idman port is open
#
server=$(echo {{ .Values.networkServices.doormanURL }} | sed 's/\(.*\):\(.*\)/\1/' )
port=$(echo {{ .Values.networkServices.doormanURL }} | sed 's/\(.*\):\(.*\)/\2/' )
printf "Identity Manager server:%s\n" "${server}"
printf "  Identity Manager port:%s\n" "${port}"
timeout 10m bash -c 'until printf "" 2>>/dev/null >>/dev/tcp/$0/$1; do echo "Waiting for Identity Manager to be accessible ..."; sleep 5; done' ${server} ${port}

# two main reason for endless loop:
#   - repeat in case IdMan is temporarily not available (real life experience ...)
#   - kubernetes monitoring: pod stuck in initContainer stage - helps with monitoring
while true
do
    if [ ! -f certificates/nodekeystore.jks ] || [ ! -f certificates/sslkeystore.jks ] || [ ! -f certificates/truststore.jks ]
    then
        sleep 15 # guards against "Failed to find the request with id: ... in approved or done requests. This might happen when the Identity Manager was restarted during the approval process."

        {{ if .Values.notary.isPrimary }}

        echo "Waiting for {{ .Values.jarPath }}/corda-tools-ha-utilities-4.12.jar ..."
        until [ -f {{ .Values.jarPath }}/corda-tools-ha-utilities-4.12.jar ]
        do
            cp dependencies/corda-tools-ha-utilities-4.12.jar bin/corda-tools-ha-utilities-4.12.jar
            sleep 5
        done
        echo "Waiting for {{ .Values.jarPath }}/corda-tools-ha-utilities-4.12.jar ... done."

        echo "Notary: running notary distributed key registration ..."
        java -Dcapsule.jvm.args='-Xmx{{ .Values.cordaJarMx }}G' -jar  {{ .Values.jarPath }}/corda-tools-ha-utilities-4.12.jar \
          notary-registration \
        --base-directory={{ .Values.configPath }} \
        --config-file={{ .Values.configPath }}/notary.conf \
        --output-keystore=./certificates/notaryidentitykeystore.jks \
        --network-root-truststore ${NETWORK_ROOT_TRUSTSTORE} \
        --network-root-truststore-password {{ .Values.pkiPassword | quote }} \
        --log-to-console


        echo "Waiting for certificates/notaryidentitykeystore.jks ..."
        until [ -f certificates/notaryidentitykeystore.jks ]
        do
            sleep 10
        done
        echo "Waiting for certificates/notaryidentitykeystore.jks ... done."

        echo "Copying Notary Distributed Key to notary-shared-key/notaryidentitykeystore.jks ..."
        cp certificates/notaryidentitykeystore.jks notary-shared-key/notaryidentitykeystore.jks
        echo "Copying Notary Distributed Key to notary-shared-key/notaryidentitykeystore.jks ... done."

        {{ else }}

        until [ -f notary-shared-key/notaryidentitykeystore.jks ]
        do
            echo "Waiting for Notary Distributed Key to be available ..."
            sleep 10
        done
        echo "Waiting for Notary Distributed Key to be available ... done."

        {{ end }}

        echo "Copy Notary Distributed Key to certificates/nodekeystore.jks ..."
        cp notary-shared-key/notaryidentitykeystore.jks certificates/nodekeystore.jks
        echo "Copy Notary Distributed Key to certificates/nodekeystore.jks ... done."

        echo
        echo "Notary: running initial registration ..."
        echo
        java -Dcapsule.jvm.args='-Xmx{{ .Values.cordaJarMx }}G' -jar {{ .Values.jarPath }}/corda.jar \
          initial-registration \
        --config-file={{ .Values.configPath }}/notary.conf \
        --log-to-console \
        --network-root-truststore ${NETWORK_ROOT_TRUSTSTORE}  \
        --network-root-truststore-password {{ .Values.pkiPassword | quote }}
        EXIT_CODE=${?}
        echo
        echo "Initial registration exit code: ${EXIT_CODE}"
        echo
    else
        echo
        echo "Notary: already registered to Identity Manager - skipping initial registration."
        echo
        EXIT_CODE="0"
        break
    fi
done

if [ "${EXIT_CODE}" -ne "0" ]
then
    echo
    echo "Notary initial registration failed - exit code: ${EXIT_CODE} (error)"
    echo
    echo "Going to sleep for the requested {{ .Values.sleepTimeAfterError }} seconds to let you log in and investigate."
    echo
    sleep {{ .Values.sleepTimeAfterError }}
fi
echo
