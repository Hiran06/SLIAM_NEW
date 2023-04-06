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


## NCR - SLiAM [ReactJS webapp + Spring Boot Api-service + Cordapp]
A spring boot API-Service layer is provided with the cordapp & ReactJS web-app(SLiAM), which exposes several REST endpoints as mentioned 
in PostMan Collection to interact with CorDapp and ReactJS web-app UI interface for user. 

The API service runs as a SpringBoot application that exposes a REST API interface to manage data entity. 
It has it's own DB schema in which in manages off-ledger data such as Customer, Asset, Contract, Service, Site.

How To Run the API Service
 `./gradlew :api-service:bootRun --args='--spring.profiles.active=dev'`

 `./gradlew clean build`

## PostMan API Collection 
API Collection available at {Project_Root}}/api-service/postman

## Keycloak Realm & User, group Settings
available at {Project_Root}}/api-service/keycloak

### Running the CorDapp

Open a terminal and go to the project root directory and type: (to deploy the nodes using bootstrapper)

`./gradlew clean deployNodes`

Then type: (to run the nodes)
`./build/nodes/runnodes`

run vaultQuery contractStateType: com.r3.ncr.cordapp.states.asset.AssetProposalState

### Flows
## Asset 
# Propose Asset Issuance Flow
` flow start com.r3.ncr.cordapp.flows.asset.ProposeAssetIssuanceFlow$Initiator assetData: {"productId":"PR-2142521","serialNbr":"SR-512985","softwareKeyId":"v2.2512","siteId":"4ab94601-f4c5-4f89-a950-fc8150f2b03f","customerId":"9c1e1f15-6534-46fa-ba70-a44a4ce6fca6","retired":false,"atDestination":true,"services": ["atm_reloc","repairs","atm_installation","cash_replenishment"]}
`
# Propose Asset Update Flow
` flow start com.r3.ncr.cordapp.flows.asset.ProposeAssetUpdateFlow$Initiator updateAssetData: {"assetId":"877858d1-681a-4338-902b-00c79ecdee60","serviceProviderId":null,"softwareKeyId":"v2.251","siteId":"4db94601-f4c5-4f89-a950-fc8150f2b03f","customerId":"9c1e1f15-6534-46fa-ba70-a44a4ce6fca6","retired":false, "atDestination":false, "services": ["atm_reloca","atm_repairs"]}
`
# Accept
` flow start com.r3.ncr.cordapp.flows.asset.AcceptAssetProposalFlow$Initiator proposalId: cd2dd6f7-3a14-4a64-98f5-c42626fe2f3c
`        
# Reject
` flow start com.r3.ncr.cordapp.flows.asset.RejectAssetProposalFlow$Initiator proposalId: e730c20c-05fc-4855-b53c-b2c1afc0c954, rejectionReason: "Rejected by Incorrect Serial No"
`

# Repropose Flow
` flow start com.r3.ncr.cordapp.flows.asset.ReProposeRejectedAssetProposalFlow$Initiator proposalId: e730c20c-05fc-4855-b53c-b2c1afc0c954e730c20c-05fc-4855-b53c-b2c1afc0c954, updateAssetData: {"assetId":"35-515-2142521","serviceProviderId":null, "softwareKeyId":"v2.251222.","siteId":"4db94601-f4c5-4f89-a950-fc8150f2b03f","customerId":"9c1e1f15-6534-46fa-ba70-a44a4ce6fca6","retired":false, "atDestination":false, "services": ["atm_reloca","atm_repairs"]}
`

# Retire Flow
` flow start com.r3.ncr.cordapp.flows.asset.ProposeAssetRetireFlow$Initiator assetId: 877858d1-681a-4338-902b-00c79ecdee60
`

# AutoUpdateFlow
```
 flow start com.r3.ncr.cordapp.flows.asset.AutomatedAssetUpdateFlow$Initiator assetId: 877858d1-681a-4338-902b-00c79ecdee60, assetData: {"productId":"PR-2142521","serialNbr":"SR-512985","softwareKeyId":"v2.2512","siteId":"4ab94601-f4c5-4f89-a950-fc8150f2b03f","customerId":"9c1e1f15-6534-46fa-ba70-a44a4ce6fca6","retired":false,"atDestination":true,"services": ["atm_reloc","repairs","atm_installation","cash_replenishment"]}
```

## Contract flows

# IssueContractFlow
` flow start com.r3.ncr.cordapp.flows.contract.IssueContractFlow$Initiator contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
`

# ProposeUpdate Flow
` flow start com.r3.ncr.cordapp.flows.contract.ContractUpdateProposalFlow$Initiator proposalId: b531c20b-19fd-2855-c33b-a2b1afc2c974, contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
`

# Accept
` flow start com.r3.ncr.cordapp.flows.contract.AcceptContractProposalFlow$Initiator proposalId: b531c20b-19fd-2855-c33b-a2b1afc2c974
`

# Reject
` flow start com.r3.ncr.cordapp.flows.contract.RejectContractProposalFlow$Initiator proposalId: b531c20b-19fd-2855-c33b-a2b1afc2c974, rejectionReason: "Rejected by Incorrect Serial No"
`

# Re-proposal FLow 
` flow start com.r3.ncr.cordapp.flows.contract.ReProposeRejectedContractProposalFlow$Initiator proposalId: b531c20b-19fd-2855-c33b-a2b1afc2c974, contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
`

# Propose Delete Flow
` flow start com.r3.ncr.cordapp.flows.contract.ProposeContractDeleteFlow$Initiator contractId: 413858d1-481b-7318-302c-00b72eddeb63
`

# Auto Update Flow
` flow start com.r3.ncr.cordapp.flows.contract.AutomatedContractUpdateFlow$Initiator contractId: 413858d1-481b-7318-302c-00b72eddeb63, contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
`
