Feature: Basis Token Tables
  Various basis token creation tests

  # TODO Get rid of large sleep value. Possibly by increasing threadpool size of server?
  Scenario: SC01: Burning of basis tokens when they reach maturity
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the following manawan token is created
      | startDate  | lowerCrefo | upperCrefo |
      | 2024-01-01 | 1200          | 1300     |
    And the date is advanced on node to "2024-01-02"
    And an approver user is logged in
    And the manawan token is approved
    And an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 14         | 01.01.2024        | 01.03.2024      | 1250        | 2400.00       | 240.00        | 3             |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the pending payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 14         | 3            | 0            |
    And the date is advanced on node to "2023-11-10"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 14         | 100.0      | 0               |
      | 14         | 100.0      | 0               |
      | 14         | 100.0      | 0               |
    And wait for 150 seconds
    Then the pending payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 14         | 0            | 3            |
    Then the below basis tokens are burned
      | contractId | reason    |
      | 14         | EndOfLife |

  Scenario: SC01: Burning of basis tokens due to premature termination
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And a manawan token is created with start date "2023-11-10"
    And the date is advanced on node to "2023-11-15"
    And an approver user is logged in
    And the manawan token is approved
    And an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 15         | 01.01.2023        | 01.01.2024      | 100        | 2400.00       | 240.00        | 12            |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the pending payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 15         | 12           | 0            |
    And the date is advanced on node to "2023-12-10"
    And the following early repayments are uploaded
      | contractId | amountPaid | vorzeitig_beendet |
      | 15         | 100.0      | 1                 |
    And wait for 30 seconds
    Then the early repayment states should be as follows
      | contractId | numScheduled | amount |
      | 15         | 0            | 100.0  |
    Then the below basis tokens are burned
      | contractId | reason         |
      | 15         | EarlyRepayment |
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 15         | 0            | 0            |

  Scenario: SC02: Burning of basis tokens due to default
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the date is advanced on node to "2023-11-15"
    And a manawan token is created with start date "2023-11-10"
    And an approver user is logged in
    And the manawan token is approved
    And an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 5         | 01.01.2023        | 01.01.2024      | 100        | 2400.00       | 240.00        | 12            |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the pending payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 5         | 12           | 0            |
    And the date is advanced on node to "2024-01-10"
    And the following default payments are uploaded
      | contractId | amountPaid | default |
      | 5         | 100.0      | 1       |
    And wait for 30 seconds
    Then the default states should be as follows
      | contractId | numScheduled | amount |
      | 5         | 0            | 100.0  |
    Then the below basis tokens are burned
      | contractId | reason  |
      | 5         | Default |
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 5         | 0            | 0            |

  Scenario: SC03: Default payment of a basis token post burning of basis token
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the date is advanced on node to "2023-11-15"
    And a manawan token is created with start date "2023-11-10"
    And an approver user is logged in
    And the manawan token is approved
    And an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 51         | 01.01.2023        | 01.01.2024      | 100        | 2400.00       | 240.00        | 12            |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the pending payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 51         | 12           | 0            |
    And the date is advanced on node to "2024-01-10"
    And the following default payments are uploaded
      | contractId | amountPaid | default |
      | 51         | 0.0      | 1       |
    And wait for 30 seconds
    Then the below basis tokens are burned
      | contractId | reason  |
      | 51         | Default |
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 51         | 0            | 0            |
    And the date is advanced on node to "2024-02-10"
    And the following default payments are uploaded
      | contractId | amountPaid | default |
      | 51         | 100.0      | 1       |
    And wait for 30 seconds
    Then the default states should be as follows
      | contractId | numScheduled | amount |
      | 51         | 0            | 100.0  |