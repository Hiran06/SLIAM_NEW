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
>  ./gradlew :api-service:bootRun --args='--spring.profiles.active=dev'

````
> ./gradlew clean build

## PostMan API Collection 
API Collection available at {Project_Root}}/api-service/postman

## Keycloak Realm & User, group Settings
available at {Project_Root}}/api-service/keycloak

### Running the CorDapp

Open a terminal and go to the project root directory and type: (to deploy the nodes using bootstrapper)
```
./gradlew clean deployNodes
```
Then type: (to run the nodes)
```
./build/nodes/runnodes

### Flows
## Asset 
	1	IssueAssetFlow
		flow start com.r3.ncr.cordapp.flows.asset.IssueAssetFlow$Initiator assetData: {"productId":"PR-2142521","serialNbr":"SR-512985","serviceProviderId":"NCR","owner":"NCR","softwareKeyId":"v2.251222.","locationId":"3425","customerId":"1213","retired":false, "services": ["atm_reloca","atm_repairs"]}

	2	ProposeUpdateFlow
	    flow start com.r3.ncr.cordapp.flows.asset.AssetUpdateProposalFlow$Initiator updateAssetData: {"assetId":"35-515-2142521","serviceProviderId":"NCR","softwareKeyId":"v2.251222.","locationId":"3425","customerId":"1213","retired":false, "atDestination":false, "services": ["atm_reloca","atm_repairs"]}
	
	3	Accept
        flow start com.r3.ncr.cordapp.flows.asset.AssetProposalAcceptanceFlow$Initiator proposalId: 23535-515-2142521
        
	4	Reject
    	flow start com.r3.ncr.cordapp.flows.asset.AssetProposalRejectionFlow$Initiator proposalId: 23535-515-2142521, rejectionReason: "Rejected by Incorrect Serial No"
	
	5	ReproposeUpdateFlow
	    flow start com.r3.ncr.cordapp.flows.asset.AssetUpdateReproposalFlow$Initiator proposalId: 23535-515-2142521, updateAssetData: {"assetId":"35-515-2142521","serviceProviderId":"NCR","softwareKeyId":"v2.251222.","locationId":"3425","customerId":"1213","retired":false, "atDestination":false, "services": ["atm_reloca","atm_repairs"]}
	    
	6	Cancel Flow
    	flow start com.r3.ncr.cordapp.flows.asset.CancelAssetFlow$Initiator proposalId: 23535-515-2142521
	
	7	AutoUpdateFlow
		flow start com.r3.ncr.cordapp.flows.asset.AutomatedAssetUpdateFlow$Initiator assetId: 32535-153-512663, assetData: {"productId":"PR-2142521","serialNbr":"SR-512985","serviceProviderId":"NCR","owner":"NCR","softwareKeyId":"v2.251222.","locationId":"3425","customerId":"1213","retired":false, "services": ["atm_reloca","atm_repairs"]}

## Contract
	1	IssueContractFlow
		flow start com.r3.ncr.cordapp.flows.contract.IssueContractFlow$Initiator contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
	
	2	ProposeUpdate Flow
	    flow start com.r3.ncr.cordapp.flows.contract.ContractUpdateProposalFlow$Initiator proposalId: 23535-515-2142521, contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
	
	3	Accept
	    flow start com.r3.ncr.cordapp.flows.contract.ContractProposalAcceptanceFlow$Initiator proposalId: 23535-515-2142521
	
	4	Reject
        flow start com.r3.ncr.cordapp.flows.contract.ContractProposalRejectionFlow$Initiator proposalId: 23535-515-2142521, rejectionReason: "Rejected by Incorrect Serial No"
        	
	5	Reproposal
	    flow start com.r3.ncr.cordapp.flows.contract.ContractUpdateReproposalFlow$Initiator proposalId: 23535-515-2142521, contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}
	
	6	Cancel Flow
	    flow start com.r3.ncr.cordapp.flows.contract.CancelContractFlow$Initiator proposalId: 23535-515-2142521
	
	7	Auto Update Flow
        flow start com.r3.ncr.cordapp.flows.contract.AutomatedContractUpdateFlow$Initiator contractId: 32535-153-512663, contractData: {"contractNbr":"CR-522521","serialNbr":"SR-512985","serviceProviderId":"NCR", "assets":["355325","743235"],"services": ["atm_reloca","atm_repairs"]}