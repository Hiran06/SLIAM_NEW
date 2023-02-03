Feature: Manawan Token Value
  Various Manawan Token Value tests

  Scenario: SC01: The Manawan platform can calculate the residual value of a Manawan Token
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the date is advanced on node to "2025-01-05"
    And a manawan token is created with start date "2025-01-01"
    And an approver user is logged in
    And the manawan token is approved
    And an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 1184        | 01.01.2024         | 01.01.2026      | 100        | 2400.00       | 240.00        |
      | 1185        | 01.01.2024         | 01.01.2026      | 100        | 3600.00       | 360.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the date is advanced on node to "2025-04-05"
    And a manawan token manager user logs in
    Then the manawan token residual value is
      | residualValue |
      | 600.00        |