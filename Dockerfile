# Purpose : Cordapps Image
FROM corda/corda-enterprise:4.12.8-zulu-openjdk-alpine

ARG CON_JAR_FILE=cordapp-contracts/build/libs/ncr-cordapp-contracts-0.1.1.jar
ARG WRKFLOW_JAR_FILE=cordapp-workflows/build/libs/ncr-cordapp-workflows-0.1.1.jar

COPY ${CON_JAR_FILE} /opt/corda/cordapps/ncr-cordapp-contracts-0.1.1.jar
COPY ${WRKFLOW_JAR_FILE} /opt/corda/cordapps/ncr-cordapp-workflows-0.1.1.jar

WORKDIR /opt/corda

 