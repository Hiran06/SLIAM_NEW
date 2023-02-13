@NotionalValueTests
Feature: Notional Value
  Various notional value tests

  Scenario: SC01: Notional value calculation test with BT reaching maturity
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the following manawan token is created
      | startDate  | lowerCrefo | upperCrefo |
      | 2025-04-05 | 540          | 550     |
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 0211        | 01.01.2024         | 01.03.2024      | 541        | 2400.00       | 240.00        | 3 |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 0211        | 3           | 0            |
    And the date is advanced on node to "2025-05-05"
    And wait for 10 seconds
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 0211        | 100.0      | 0               |
    And wait for 10 seconds
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 0211        | 2           | 1            |
    And wait for 30 seconds
    And a manawan token manager user logs in
    Then the notional value for "1st" month should be "277.6"

    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 0212        | 01.01.2024         | 01.03.2024      | 543        | 2400.00       | 240.00        | 3 |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 0212        | 3           | 0            |
    And the date is advanced on node to "2025-07-05"
    And wait for 10 seconds
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 0212        | 100.0      | 0               |
      | 0211        | 100.0      | 0               |
      | 0211        | 100.0      | 0               |
    And wait for 120 seconds
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 0211        | 0           | 3            |
      | 0212        | 2           | 1            |
    And wait for 40 seconds
    And a manawan token manager user logs in
    Then the notional value for "2nd" month should be "277.6"
   # at this point amortisation payment should be used in calculation
    And an originator user is logged in
    And the date is advanced on node to "2025-08-05"
    And wait for 10 seconds
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 0212        | 100.0      | 0               |
      | 0212        | 100.0      | 0               |
    And wait for 60 seconds
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 0211        | 0           | 3            |
      | 0212        | 0           | 3            |
    And wait for 30 seconds
    And a manawan token manager user logs in
    Then the notional value for "3rd" month should be "0.0"

  Scenario: SC02: Notional value calculation test with default
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the following manawan token is created
      | startDate  | lowerCrefo | upperCrefo |
      | 2025-07-05 | 420          | 425          |
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 2021        | 01.01.2024         | 01.01.2026      | 422        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 2021        | 24           | 0            |
    And the date is advanced on node to "2025-08-05"
    And wait for 10 seconds
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 2021        | 100.0      | 0               |
    And wait for 10 seconds
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 2021        | 23           | 1            |
    And wait for 30 seconds
    And a manawan token manager user logs in
    Then the notional value for "1st" month should be "672.4"

    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 2031        | 01.01.2024         | 01.01.2026      | 423        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 2031        | 24           | 0            |
    And the date is advanced on node to "2025-09-05"
    And wait for 10 seconds
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 2021        | 100.0      | 0               |
      | 2031        | 100.0      | 0               |
    And wait for 60 seconds
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 2021        | 22           | 2            |
      | 2031        | 23           | 1            |
    And wait for 30 seconds
    And a manawan token manager user logs in
    Then the notional value for "2nd" month should be "1326.0"
    And an originator user is logged in
    And the date is advanced on node to "2025-10-05"
    And wait for 10 seconds
    And the following default payments are uploaded
      | contractId | amountPaid    | default |
      | 2021        | 100.0      | 1       |
    And wait for 60 seconds
    And a manawan token manager user logs in
    Then the notional value for "3rd" month should be "572.4"

  Scenario: SC02: Notional value calculation test with early repayment
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the following manawan token is created
      | startDate  | lowerCrefo | upperCrefo |
      | 2025-10-05 | 330          | 340          |
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 3021        | 01.01.2024         | 01.01.2026      | 335        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 3021        | 24           | 0            |
    And the date is advanced on node to "2025-11-05"
    And wait for 10 seconds
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 3021        | 100.0      | 0               |
    And wait for 10 seconds
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 3021        | 23           | 1            |
    And wait for 30 seconds
    And a manawan token manager user logs in
    Then the notional value for "1st" month should be "672.4"
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 3031        | 01.01.2024         | 01.01.2026      | 337        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 3031        | 24           | 0            |
    And the date is advanced on node to "2025-12-05"
    And wait for 10 seconds
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 3021        | 100.0      | 0               |
      | 3031        | 100.0      | 0               |
    And wait for 60 seconds
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 3021        | 22           | 2            |
      | 3031        | 23           | 1            |
    And wait for 30 seconds
    And a manawan token manager user logs in
    Then the notional value for "2nd" month should be "1326.0"
    And an originator user is logged in
    And the date is advanced on node to "2026-01-05"
    And wait for 10 seconds
    And the following early repayments are uploaded
      | contractId | amountPaid    | vorzeitig_beendet |
      | 3021        | 100.0      | 1       |
    And wait for 60 seconds
    And a manawan token manager user logs in
    Then the notional value for "3rd" month should be "572.4"