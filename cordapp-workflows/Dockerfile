FROM corda/community:4.9-zulu-openjdk8
COPY monitoring/applicationinsights-agent-3.3.1.jar /opt/corda/bin
COPY monitoring/applicationinsights.json /opt/corda/bin
COPY monitoring/run-corda-with-monitoring.sh /opt/corda/bin/run-corda
ENV APPLICATIONINSIGHTS_ROLE_NAME=$NODE_NAME
ENTRYPOINT ["bash", "/opt/corda/bin/run-corda"]
