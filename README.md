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


### Running the nodes:
Open a terminal and go to the project root directory and type: (to deploy the nodes using bootstrapper)
```
./gradlew clean deployNodes
```
Then type: (to run the nodes)
```
./build/nodes/runnodes
```

We will interact with this CorDapp via the nodes' [CRaSH](https://docs.corda.net/docs/corda-os/shell.html) shells.


## NCR - SLiAM [ReactJS UI webapp + Spring Boot CorDapp Client + Cordapp]

## /Cordapp Client - Spring boot api-service  
A spring boot API-Service layer is provided with the cordapp & ReactJS web-app(SLiAM), which exposes several REST endpoints as mentioned 
in PostMan Collection to interact with CorDapp and ReactJS web-app UI interface for user. 

The API service runs as a SpringBoot application that exposes a REST API interface to manage data entity. 
It has it's own DB schema in which in manages off-ledger data such as Customer, Asset, Contract, Service, Site.

How To Run the API Service
 `./gradlew :api-service:bootRun --args='--spring.profiles.active=dev'`

### PostMan API Collection
API Collection available at {Project_Root}}/api-service/postman

### Keycloak Realm & User, group Settings
available at {Project_Root}}/api-service/keycloak

## /CorDapp
Builds the NCR CorDapp: the states, contracts and flows that make up the CorDapp

### Running the CorDapp with Docker:

````
 ./gradlew clean build

 ./gradlew prepareDockerNodes

./docker-compose -f cordapp/build/nodes/docker-compose.yml up
OR
./docker-compose -f docker-compose/full-network.yml up
````

In order to make an RPC connection to a node, you will need the local port that
docker has mapped to the standard Corda RPC port on the Docker container. To identify this
run:

`> docker ps`

````
CONTAINER ID   IMAGE                                   COMMAND                  CREATED      STATUS              PORTS                                                                                      NAMES
06a0568e2f52   corda/corda-zulu-java1.8-4.8.5:latest   "sh -c 'java -jar /o…"   2 days ago   Up 12 seconds       0.0.0.0:2222->2222/tcp, 10200-10202/tcp, 0.0.0.0:6000->10003/tcp                           docker-compose-notary-1
ed04004ff59b   corda/corda-zulu-java1.8-4.8.5:latest   "sh -c 'java -jar /o…"   2 days ago   Up 10 seconds       0.0.0.0:2224->2224/tcp, 0.0.0.0:8008->8008/tcp, 10200-10202/tcp, 0.0.0.0:6002->10003/tcp   docker-compose-client-1
346fb50ada6c   corda/corda-zulu-java1.8-4.8.5:latest   "sh -c 'java -jar /o…"   2 days ago   Up 8 seconds        0.0.0.0:2223->2223/tcp, 0.0.0.0:7007->7007/tcp, 10200-10202/tcp, 0.0.0.0:6001->10003/tcp   docker-compose-ncr-1
````
In this example, to make an RPC connection to the Corda App running on node 'nodes_client_1'
you would need to open localhost:65461

## /cordapp-client
Builds a client-jar for the above CorDapp, allowing clients to invoke CorDapp flows via RPC

### Asset Flows
#### 1. Propose Asset Issuance Flow
` flow start com.r3.ncr.cordapp.flows.asset.ProposeAssetIssuanceFlow$Initiator assetData: {"productId":"PR-2142521","serialNbr":"SR-512985","softwareKeyId":"v2.2512","siteId":"4ab94601-f4c5-4f89-a950-fc8150f2b03f","customerId":"9c1e1f15-6534-46fa-ba70-a44a4ce6fca6","retired":false,"atDestination":true,"services": ["atm_reloc","repairs","atm_installation","cash_replenishment"]}
`
#### 2. Propose Asset Update Flow
` flow start com.r3.ncr.cordapp.flows.asset.ProposeAssetUpdateFlow$Initiator updateAssetData: {"assetId":"877858d1-681a-4338-902b-00c79ecdee60","serviceProviderId":null,"softwareKeyId":"v2.251","siteId":"4db94601-f4c5-4f89-a950-fc8150f2b03f","customerId":"9c1e1f15-6534-46fa-ba70-a44a4ce6fca6","retired":false, "atDestination":false, "services": ["atm_reloca","atm_repairs"]}
`
#### 3. Accept
` flow start com.r3.ncr.cordapp.flows.asset.AcceptAssetProposalFlow$Initiator proposalId: cd2dd6f7-3a14-4a64-98f5-c42626fe2f3c
`        
#### 4. Reject
` flow start com.r3.ncr.cordapp.flows.asset.RejectAssetProposalFlow$Initiator proposalId: e730c20c-05fc-4855-b53c-b2c1afc0c954, rejectionReason: "Rejected by Incorrect Serial No"
`

#### 5. Retire Flow
` flow start com.r3.ncr.cordapp.flows.asset.ProposeAssetRetireFlow$Initiator assetId: 877858d1-681a-4338-902b-00c79ecdee60
`

#### 6. Auto Update Flow
```
 flow start com.r3.ncr.cordapp.flows.asset.AutomatedAssetIssueUpdateFlow$Initiator assetId: 877858d1-681a-4338-902b-00c79ecdee60, assetData: {"productId":"PR-2142521","serialNbr":"SR-512985","softwareKeyId":"v2.2512","siteId":"4ab94601-f4c5-4f89-a950-fc8150f2b03f","customerId":"9c1e1f15-6534-46fa-ba70-a44a4ce6fca6","retired":false,"atDestination":true,"services": ["atm_reloc","repairs","atm_installation","cash_replenishment"]}
```

### Contract flows

#### 1. Propose Contract Issue Flow
` flow start com.r3.ncr.cordapp.flows.contract.ProposeContractIssuanceFlow$Initiator contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
`

#### 2. ProposeUpdate Flow
` flow start com.r3.ncr.cordapp.flows.contract.ProposeContractUpdateFlow$Initiator proposalId: b531c20b-19fd-2855-c33b-a2b1afc2c974, contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
`

#### 3. Propose Delete Flow
` flow start com.r3.ncr.cordapp.flows.contract.ProposeContractDeleteFlow$Initiator contractId: 413858d1-481b-7318-302c-00b72eddeb63
`

#### 4. Accept
` flow start com.r3.ncr.cordapp.flows.contract.AcceptContractProposalFlow$Initiator proposalId: b531c20b-19fd-2855-c33b-a2b1afc2c974
`

#### 5. Reject
` flow start com.r3.ncr.cordapp.flows.contract.RejectContractProposalFlow$Initiator proposalId: b531c20b-19fd-2855-c33b-a2b1afc2c974, rejectionReason: "Rejected by Incorrect Serial No"
`

#### 6. Auto Update Flow
` flow start com.r3.ncr.cordapp.flows.contract.AutomatedContractIssueUpdateFlow$Initiator contractId: 413858d1-481b-7318-302c-00b72eddeb63, contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
`
