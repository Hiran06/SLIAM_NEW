Feature: Manawan Token Burning
  Various tests for burning of manawan tokens

  Scenario: SC01: Burning of manawan tokens with expired ramp up period and no basis tokens or basis tokens reached end of life
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the following manawan token is created
      | startDate  | lowerCrefo | upperCrefo |
      | 2024-02-10 | 750          | 760     |
    And an approver user is logged in
    And the manawan token is approved

    And a manawan token manager user logs in
    And the following manawan token is created
      | startDate  | lowerCrefo | upperCrefo |
      | 2024-02-10 | 750         | 760     |
    And an approver user is logged in
    And the manawan token is approved

    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 24         | 01.01.2024        | 01.06.2025      | 751        | 2400.00       | 240.00        | 3             |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the pending payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 24         | 3            | 0            |

    And the date is advanced on node to "2024-06-10"

    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 24         | 100.0      | 0               |
      | 24         | 100.0      | 0               |
      | 24         | 100.0      | 0               |
    And wait for 50 seconds
    Then the pending payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 24         | 0            | 3            |
    Then the below basis tokens are burned
      | contractId | reason    |
      | 24         | EndOfLife |
    And a manawan token manager user logs in
    Then created manawan tokens with lowerCrefo score 751 are burned


  Scenario: SC02: Burning of manawan token with expired ramp up and basis tokens early terminated
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the following manawan token is created
      | startDate  | lowerCrefo | upperCrefo |
      | 2024-06-10 | 770         | 780     |
    And an approver user is logged in
    And the manawan token is approved

    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 25         | 01.01.2024        | 01.01.2025      | 771        | 2400.00       | 240.00        | 12            |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the pending payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 25         | 12           | 0            |
    And the date is advanced on node to "2024-09-11"
    And the following early repayments are uploaded
      | contractId | amountPaid | vorzeitig_beendet |
      | 25         | 100.0      | 1                 |
    And wait for 10 seconds
    Then the early repayment states should be as follows
      | contractId | numScheduled | amount |
      | 25         | 1            | 100.0  |
    Then the below basis tokens are burned
      | contractId | reason         |
      | 25         | EarlyRepayment |
    And a manawan token manager user logs in
    Then created manawan tokens with lowerCrefo score 771 are burned