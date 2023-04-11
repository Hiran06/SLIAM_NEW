@ServiceProviderTests
Feature: Manage ServiceProvider
  Various provider tests

  Scenario: SC01 - ServiceProviders should be created by ncr admin users
    Given a ncr admin user is logged in
    And a random provider nbr is selected
    When a provider is created
    Then the provider is present in the system

  Scenario: SC02 - ServiceProviders with duplicate providerNbr cannot be created
    Given a ncr admin user is logged in
    And a random provider nbr is selected
    When a provider is created
    Then a provider cannot be created

  Scenario: SC03 - ServiceProviders can be updated
    Given a ncr admin user is logged in
    And a random provider nbr is selected
    And a provider is created
    When a provider name is updated to "Test Update ServiceProvider"
    Then the call is successful
    And the provider name is "Test Update ServiceProvider"

