@CustomerTests
Feature: Manage Customer
  Various customer tests

  Scenario: SC01 - Customers should be created by ncr admin users
    Given a ncr admin user is logged in
    And a random customer nbr is selected
    When a customer is created
    Then the customer is present in the system

  Scenario: SC02 - Customers with duplicate nbr cannot be created
    Given a ncr admin user is logged in
    And a random customer nbr is selected
    When a customer is created
    Then a customer cannot be created

  Scenario: SC03 - Customers can be updated
    Given a ncr admin user is logged in
    And a random customer nbr is selected
    And a customer is created
    When a customer name is updated to "Test Update Bank"
    Then the call is successful
    And the customer name is "Test Update Bank"

