@BasisTokenTests
Feature: Basis Token Creation
  Various basis token creation tests

  Scenario: Originators can upload weekly BT creation report
    Given an originator exists with name "OriginatorA"
    And an approver user is logged in
    And the originator is approved
    When an originator user is logged in
    Then a weekly basis token creation report is uploaded

  Scenario: Other users cannot upload weekly BT creation report
    Given an originator exists with name "OriginatorA"
    And an onboarder user is logged in
    Then a weekly basis token creation report cannot be uploaded

  Scenario: Creator cannot approve BT creation report
    Given an originator exists with name "OriginatorA"
    And an originator user is logged in
    When a weekly basis token creation report is uploaded
    Then the basis token creation report cannot be approved
    And the basis token creation report state is "NotApproved"

  Scenario: Manawan Asset Originator Approver can approve BT creation report
    Given an originator exists with name "OriginatorA"
    And an originator user is logged in
    When a weekly basis token creation report is uploaded
    And a manawan asset originator approver user is logged in
    Then the basis token creation report is approved
    And the basis token creation report state is "Approved"

  Scenario: Basis Tokens are randomly linked to eligible Manawan Tokens
    Given an originator exists with name "OriginatorA"
    And an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And a weekly basis token creation report is uploaded
    And a manawan asset originator approver user is logged in
    When the basis token creation report is approved
    And wait for basis tokens to be processed
    Then the basis tokens are randomly linked to eligible manawan tokens

  Scenario: Basis Tokens that are not linked are not created
    Given an originator exists with name "OriginatorA"
    And an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And a weekly low-crefo score basis token creation report is uploaded
    And a manawan asset originator approver user is logged in
    When the basis token creation report is approved
    And wait for basis tokens to be processed
    Then the basis tokens are not created

  Scenario: Originator can download updated BT creation report
    Given an originator exists with name "OriginatorA"
    And an originator user is logged in
    When a weekly basis token creation report is uploaded
    Then file can be downloaded with amended columns

  Scenario: can not create basis token if there no sufficient funds in GT
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the following manawan token is created
      | lowerCrefo | upperCrefo |
      | 40          | 50     |
    And an approver user is logged in
    And the manawan token is approved
    And an admin user is logged in
    And a scheduled upfront fee payment exists for the token
    And payment is confirmed
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 0211        | 01.03.2024      | 41        | 240000.00       | 240.00        | 3 |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And check that there is at least one aborted basis token