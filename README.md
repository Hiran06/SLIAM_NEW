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