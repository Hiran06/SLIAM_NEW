@SiteTests
Feature: Manage Site
  Various manage site tests

  Scenario: SC01 - Sites should be created by ncr admin users
    Given a ncr admin user is logged in
    And a random ncrsite_id is selected
    And a random customer nbr is selected
    When a customer is created
    And a site is created
    Then the site is present in the system

  Scenario: SC02 - Sites with duplicate nbr cannot be created
    Given a ncr admin user is logged in
    And a random ncrsite_id is selected
    When a site is created
    Then a site cannot be created

  Scenario: SC03 - Sites can be updated
    Given a ncr admin user is logged in
    And a random ncrsite_id is selected
    And a random customer nbr is selected
    When a customer is created
    And a site is created
    When a site name is updated to "Test Update Site"
    Then the call is successful
    And the site name is "Test Update Site"
