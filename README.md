<p align="center">
  <img src="https://www.corda.net/wp-content/uploads/2016/11/fg005_corda_b.png" alt="Corda" width="500">
</p>

# NCR Project

Welcome to the NCR Corda Project.
Purpose of this project is to reduce effort required by NCR (and customers) to engage with ATMs and to increase accuracy and reduce manual effort.

Key entity involved in the Project are: Customer, Asset, Contract, Service.

Actors involved are NCR & Customer.
On-ledger States for Asset & Contract would be maintained.
Operations performed on Asset & Contract are ADD/UPDATE/CANCEL/MOVE/CHANGE

## Architecture

## NCR Atleos Intelligent Asset Manager [ReactJS UI webapp + Spring Boot CorDapp Client + Cordapp]

## /Cordapp Client - Spring boot api-service

A spring boot API-Service layer is provided with the cordapp & ReactJS web-app(NCR Atleos Intelligent Asset Manager), which exposes several REST endpoints as mentioned
in PostMan Collection to interact with CorDapp and ReactJS web-app UI interface for user.

The API service runs as a SpringBoot application that exposes a REST API interface to manage data entity.
It has it's own DB schema in which in manages off-ledger data such as Customer, Asset, Contract, Service, Site.

Maintain the Artifactory access credential in global gradle.properties file present in Home Directory (<Home-Dir>/.gradle/)
cordaArtifactoryUser=<Your Email id>
cordaArtifactoryPassword=<Generated API Key>

How To Run the API Service on local machine
```
./gradlew :api-service:bootRun --args='--spring.profiles.active=local'`
```
or with Corda profile:
```
./gradlew :api-service:bootRun --args='--spring.profiles.active=local,corda'
```

### PostMan API Collection
API Collection available at {Project_Root}}/api-service/postman
#### NCR Atleos Intelligent Asset Manager applications operations API
This includes CRUD, bulk import, download file & other related operations on entities such as
1. Customer
2. Site
3. ServiceProvider
4. Asset
5. Contract
6. Service/Entitlement

#### Google Map - Address Validation API
This API to validate Customer Site Address with the help of Address Validation API provided by GoogleMaps Platform

### Keycloak Realm & User, group Settings
available at {Project_Root}}/api-service/keycloak

## /CorDapp
Builds the NCR CorDapp: the states, contracts and flows that make up the CorDapp

### Running the CorDapp in Local Dockerized Container environment

````
 ./gradlew clean build
 ./gradlew prepareDockerNodes
 docker-compose -f ./docker-compose/full-network.yml up
````

In order to make an RPC connection to a node, you will need the local port that
docker has mapped to the standard Corda RPC port on the Docker container. To identify this
run:
```
`docker ps`
````

CONTAINER ID   IMAGE                                   COMMAND                  CREATED      STATUS              PORTS                                                                                      NAMES
06a0568e2f52   corda/corda-zulu-java1.8-4.8.5:latest   "sh -c 'java -jar /o…"   2 days ago   Up 12 seconds       0.0.0.0:2222->2222/tcp, 10200-10202/tcp, 0.0.0.0:6000->10003/tcp                           docker-compose-notary-1
ed04004ff59b   corda/corda-zulu-java1.8-4.8.5:latest   "sh -c 'java -jar /o…"   2 days ago   Up 10 seconds       0.0.0.0:2224->2224/tcp, 0.0.0.0:8008->8008/tcp, 10200-10202/tcp, 0.0.0.0:6002->10003/tcp   docker-compose-client-1
346fb50ada6c   corda/corda-zulu-java1.8-4.8.5:latest   "sh -c 'java -jar /o…"   2 days ago   Up 8 seconds        0.0.0.0:2223->2223/tcp, 0.0.0.0:7007->7007/tcp, 10200-10202/tcp, 0.0.0.0:6001->10003/tcp   docker-compose-ncr-1

In this example, to make an RPC connection to the Corda App running on node 'nodes_client_1'
you would need to open localhost:65461

#### To connect CorDapp Dockerized Node Shell through Open ssh port and credentials
```
sudo ssh -o "StrictHostKeyChecking no" corda@localhost -p <node_sshd_port>
```

#### TO bring down docker cluster
```
docker-compose -f ./docker-compose/full-network.yml down
```

### Running the nodes(Non-Dockerized Setup):
Before running the nodes, ensure you have set up the required database schemas as defined in `docker-compose/postgres-initdb/corda_schemas.sql`. This file contains the necessary database users, schemas, and permissions for the Corda nodes.

Open a terminal and navigate to the project root directory and execute below commands: (to deploy the nodes using bootstrapper)
```
./gradlew clean deployNodes
```
Then execute: (to run the nodes)
```
./build/nodes/runnodes
```

We will interact with this CorDapp via the nodes' [CRaSH](https://docs.corda.net/docs/corda-os/shell.html) shells.

## Logging method execution time with annotation "@LogExecutionTime"

The custom annotation @LogExecutionTime can be added on public methods in a public class to print the execution time of that method. The annotation is processed by an Aspect implementation which uses an Around AOP advice to log the execution time.

The annotation can be used only for following conditions:

1. Public methods in public class
2. Public methods that are called by an external class. Methods that are called only within the same class will not work.
3. Interface methods (e.g. Repository interfaces) will not work with this annotation

Examples of methods that can be annotated are -

1. AssetAuditServiceImpl public methods after making it an open class
2. CustomerSiteDataBulkImporter.processImportFile which is a public method
3. ImportExportServiceImpl.performImport method - public method and called from outside the class
4. KeycloakManagementServiceImpl -> public methods. The method "createCustomerSubGroup" is already annotated for demonstration.


