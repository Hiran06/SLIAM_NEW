<p align="center">
  <img src="https://www.corda.net/wp-content/uploads/2016/11/fg005_corda_b.png" alt="Corda" width="500">
</p>

# NCR Project

Welcome to the NCR Corda Project. 
Purpose of this project is to reduce effort required by NCR (and customers) to engage with ATMs and to increase accuracy and reduce manual effort.

Key entity involved in the Project are: Customer, Asset, Contract, Service.

## Architecture



## API-Service
Builds the API service which depends on cordapp-client below. 

The API service runs as a SpringBoot application that exposes a REST API interface to manage data entity. 
It has it's own DB schema in which in manages off-ledger data such as Customer, Asset, Contract, Service, Site.

API service Developer Mode

In order to more easily support UI & API dev and test, the api-service SpringBoot app now supports a 'developer mode' where stubbed versions of cordapp-client services are used in-place of the real services.

This allows the api-service SpringBoot app to be run without a Corda environment to connect to.

How To Run the API Service
>  ./gradlew :api-service:bootRun --args='--spring.profiles.active=dev'

````
> ./gradlew clean build
