@ManawanMonthlyPerformanceTests
Feature: Manawan Monthly Performance Reports

  @Test
  Scenario: check values in the monthly report
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And the following manawan token is created
      | lowerCrefo | upperCrefo |
      | 340          | 350     |
    And an approver user is logged in
    And the manawan token is approved
    And an admin user is logged in
    And a scheduled upfront fee payment exists for the token
    And payment is confirmed
    And an originator user is logged in
    And the following BasisTokens are created
      | contractId | contractEndDate | crefoScore | purchasePrice | residualValue | contractTerms |
      | 0211        | 01.03.2024      | 341        | 2400.00       | 240.00        | 3 |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 0211        | 3           | 0            |
    And the date is advanced on node to "oneMonth"
    And wait for 10 seconds
    And an admin user logs in
    And execute monthly performance report
    And check monthly performance report
      | weightedCrefoScore | numberBasisTokens | notionalValue | leasingSum | couponAmount | monthsAdvanced | cashFlow |
      | 341.0               | 1                 | 0.0         | 0.0      | 0.0              | 0             | 140.0    |
    And a manawan asset originator approver user logs in
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 0211        | 100.0      | 0               |
    And wait for 30 seconds
    And a coupon payment exists for the token
    And an admin user logs in
    And a payment of type "COUPON_PAYMENT" is approved with status "success"
    Then the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 0211        | 2           | 1            |
    And wait for 30 seconds
    And execute monthly performance report
    And check monthly performance report
      | weightedCrefoScore | numberBasisTokens | notionalValue | leasingSum | couponAmount | monthsAdvanced | cashFlow |
      | 341.0               | 0                 | 277.6         | 100.0      | 100.0        | 1             | 240.0    |