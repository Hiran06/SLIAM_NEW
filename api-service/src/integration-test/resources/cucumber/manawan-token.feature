@ManawanTokenTests
Feature: Manawan Token Creation
  Various Manawan Token tests

  @Test
  Scenario: Manawan Token can be created by token manager users
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    When create a manawan token
    Then the manawan token is present in the list of manawan tokens
    And the manawan token state is "UNAPPROVED"

  @Test
  Scenario: Manawan Token cannot be approved by the creator
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And an admin user is logged in
    When a manawan token is created
    Then the manawan token cannot be approved
    And the manawan token state is "UNAPPROVED"

  @Test
  Scenario: Manawan Token can be approved by an approver
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    When an approver user is logged in
    And the manawan token is approved
    Then an admin user is logged in
    And the manawan token state is "APPROVED"

  @Test
  Scenario: Token manager cannot create Manawan Token for nonexistent investor
    Given a manawan token manager user is logged in
    When create a manawan token with nonexistent investor
    Then the call is not successful

  @Test
  Scenario: Token manager can amend Manawan Token rating post GT creation
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And the call is successful
    And an admin user is logged in
    And the manawan token state is "APPROVED"
    And a manawan token manager user is logged in
    When the manawan token credit rating has been changed
    Then the call is successful
    And the manawan token state is "APPROVED"

  @Test
  Scenario: Non-token managers should not be able to amend Manawan Token rating
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And the call is successful
    And an admin user is logged in
    And the manawan token state is "APPROVED"
    And an approver user is logged in
    When the manawan token credit rating has been changed
    Then the call is not successful
    And an admin user is logged in
    And the manawan token state is "APPROVED"
