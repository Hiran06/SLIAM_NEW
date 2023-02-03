@OriginatorTests
Feature: Originator Onboarding
  Various originator tests

  Scenario: Originators can be created by onboarder users
    Given an onboarder user is logged in
    And a random originator name is selected
    When an originator is created
    Then the originator is present in the list of originators
    And the originator state is "NotApproved"

  Scenario: Originators with duplicate names cannot be created
    Given an onboarder user is logged in
    And a random originator name is selected
    When an originator is created
    Then an originator cannot be created

  Scenario: Originator cannot be approved by the creator
    Given an onboarder user is logged in
    And a random originator name is selected
    And an originator is created
    When the originator is approved
    Then the call is not successful
    And the originator state is "NotApproved"

  Scenario: Originator can be approved by an approver
    Given an onboarder user is logged in
    And a random originator name is selected
    And an originator is created
    When an approver user is logged in
    And the originator is approved
    Then the call is successful
    And the originator state is "Approved"

  Scenario: Originators cannot be created by other users
    Given an approver user is logged in
    When a random originator name is selected
    Then an originator cannot be created

  Scenario: Originator cannot be approved by other users
    Given an onboarder user is logged in
    And a random originator name is selected
    And an originator is created
    When a manawan token manager user is logged in
    And the originator is approved
    Then the call is not successful
    When an approver user is logged in
    Then the originator state is "NotApproved"