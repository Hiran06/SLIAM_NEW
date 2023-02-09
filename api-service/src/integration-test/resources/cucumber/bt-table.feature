Feature: Basis Token Tables
  Various basis token creation tests

  Scenario: Create tokens from tabular data
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 001        | 01.01.2022         | 01.01.2024      | 100        | 1000.00       | 100.00        |
      | 002        | 01.01.2022         | 01.01.2024      | 200        | 2000.00       | 200.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 001        | 24           | 0            |
      | 002        | 24           | 0            |

  Scenario: Monthly token updates
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 1021        | 01.01.2022         | 01.01.2024      | 100        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 1021        | 24           | 0            |
    And the date is advanced on node to "2022-11-05"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 1021        | 100.0      | 0               |
    And wait for 10 seconds
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 1021        | 23           | 1            |
    And wait for 10 seconds
    And there should be 1 scheduled and 0 confirmed leasing payment states for the manawan token

  Scenario: onboarder user cannot upload monthly BT update report
    Given an originator exists with name "OriginatorA"
    And an onboarder user is logged in
    Then the following monthly monthly payments cannot be uploaded
      | contractId | amountPaid | paymentLateDays |
      | 102        | 100.0      | 0               |

  Scenario: AIFM user cannot upload monthly BT update report
    Given an originator exists with name "OriginatorA"
    And an AIFM user is logged in
    Then the following monthly monthly payments cannot be uploaded
      | contractId | amountPaid | paymentLateDays |
      | 102        | 100.0      | 0               |

  Scenario: an investor user cannot upload monthly BT update report
    Given an originator exists with name "OriginatorA"
    And an investor user is logged in
    Then the following monthly monthly payments cannot be uploaded
      | contractId | amountPaid | paymentLateDays |
      | 102        | 100.0      | 0               |

  Scenario: an approver user cannot upload monthly BT update report
    Given an originator exists with name "OriginatorA"
    And an approver user is logged in
    Then the following monthly monthly payments cannot be uploaded
      | contractId | amountPaid | paymentLateDays |
      | 102        | 100.0      | 0               |

  Scenario: an admin user cannot upload monthly BT update report
    Given an originator exists with name "OriginatorA"
    And an admin user is logged in
    Then the following monthly monthly payments cannot be uploaded
      | contractId | amountPaid | paymentLateDays |
      | 102        | 100.0      | 0               |

  Scenario: a manawan token-manager user cannot upload monthly BT update report
    Given an originator exists with name "OriginatorA"
    And a manawan token manager user is logged in
    Then the following monthly monthly payments cannot be uploaded
      | contractId | amountPaid | paymentLateDays |
      | 102        | 100.0      | 0               |


  Scenario: Monthly report cannot be updated for non existent basis token
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan asset originator approver user logs in
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 200        | 100.0      | 0               |
    And wait for 10 seconds
    Then the monthly report upload with below contractId fails
      | contractId |
      | 200        |

  Scenario: Early repayment of a basis token
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 400        | 01.01.2022         | 01.01.2024      | 100        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 400       | 24           | 0            |
    And the date is advanced on node to "2022-12-10"
    And the following early repayments are uploaded
      | contractId | amountPaid    | vorzeitig_beendet |
      | 400        | 100.0      | 1                 |
    And wait for 30 seconds
    Then the early repayment states should be as follows
      | contractId | numScheduled | amount |
      | 400        | 0           | 100.0   |


  Scenario: Default payment of a basis token
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 500        | 01.01.2022         | 01.01.2024      | 100        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 500        | 24           | 0            |
    And the date is advanced on node to "2023-01-10"
    And the following default payments are uploaded
      | contractId | amountPaid    | default |
      | 500        | 100.0      | 1       |
    And wait for 30 seconds
    Then the default states should be as follows
      | contractId | numScheduled | amount |
      | 500        | 0           | 100.0   |


  Scenario: Originators indicates where a late payment is allowed for BTs
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue | isVIP
      | 301        | 01.01.2022         | 01.01.2024      | 100        | 2400.00       | 240.00        | 0
      | 302        | 01.01.2022         | 01.01.2024      | 100        | 2400.00       | 240.00        | 1
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 302        | 24           | 0            |
    And the date is advanced on node to "2023-02-10"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 301        | 100.0      | 0               |
      | 302        | 0.0      | 30                |
    And wait for 10 seconds
    Then the payment status should be as below
      | contractId | paymentStateStatus |
      | 301        | GREEN |
      | 302        | GREEN |
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 301        | 23           | 1            |
      | 302        | 24           | 0            |
    And the date is advanced on node to "2023-03-10"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 302        | 100.0      | 0               |
    And wait for 10 seconds
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 302        | 23           | 1            |

  Scenario: Payment status is set to yellow
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And a manawan token is created with start date "2023-03-10"
    And an approver user is logged in
    And the manawan token is approved
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 1082        | 01.01.2023         | 01.01.2025      | 100        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 1082        | 24           | 0           |
    And the date is advanced on node to "2023-04-10"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 1082        | 100.0      | 30             |
    And wait for 10 seconds
    And the date is advanced on node to "2023-05-10"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 1082        | 100.0      | 30             |
    And wait for 10 seconds
    Then the payment status should be as below
      | contractId | paymentStateStatus |
      | 1082        | YELLOW |

  Scenario: Payment status is set to red
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the date is advanced on node to "2023-06-11"
    And a manawan token is created with start date "2023-06-10"
    And an approver user is logged in
    And the manawan token is approved
    And an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 1084        | 01.01.2023         | 01.01.2025      | 100        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 1084        | 24           | 0           |
    And the date is advanced on node to "2023-07-10"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 1084        | 100.0      | 30             |
    And wait for 10 seconds
    And the date is advanced on node to "2023-08-10"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 1084        | 100.0      | 30             |
    And wait for 10 seconds
    And the date is advanced on node to "2023-09-10"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 1084        | 100.0      | 30             |
    And wait for 10 seconds
    Then the payment status should be as below
      | contractId | paymentStateStatus |
      | 1084        | RED |
