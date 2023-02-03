@InvestorTests
Feature: Investor Onboarding
  Various investor tests

  Scenario: SC01 - Investors can be created by onboarder users
    Given an onboarder user is logged in
    And a random investor name is selected
    When an investor is created
    Then the investor is present in the list of investors
    And the investor state is "NotApproved"

  Scenario: SC02 - Investors with duplicate names cannot be created
    Given an onboarder user is logged in
    And a random investor name is selected
    When an investor is created
    Then an investor cannot be created

  Scenario: SC03 - Investor cannot be approved by the creator
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    When the investor is approved
    Then the call is not successful
    And the investor state is "NotApproved"

  Scenario: SC04 - Investor can be approved by an approver
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    When an approver user is logged in
    And the investor is approved
    Then the call is successful
    And the investor state is "Approved"

  Scenario: SC05 - Investors cannot be created by other users
    Given an originator user is logged in
    When a random investor name is selected
    Then an investor cannot be created

  Scenario: SC06 - Investor cannot be approved by other users
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    When an originator user is logged in
    And the investor is approved
    Then the call is not successful
