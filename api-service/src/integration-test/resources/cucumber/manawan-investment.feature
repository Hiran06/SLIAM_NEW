@InvestmentTests
Feature: Manawan Token Investment
  Various number of BDD scenarios to test GT Investment

  Scenario: SC01: AIFM can view all GT investment payments
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user logs in
    And the manawan token is approved
    And an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And a investment release payment is created
    And a payment of type "INVESTMENT_RELEASE" is approved with status "success"
    And a coupon payment is created
    And a payment of type "COUPON_PAYMENT" is approved with status "success"
    When an AIFM user is logged in
    Then 1 payments of type "PLATFORM_FEE_UPFRONT" exist for the token
    And 1 payments of type "INVESTMENT_PAYMENT" exist for the token
    And 1 payments of type "INVESTMENT_RELEASE" exist for the token
    And 1 payments of type "COUPON_PAYMENT" exist for the token

  Scenario: SC02: Manawan Administrator can view all GT investment payments
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user logs in
    And the manawan token is approved
    And an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And a investment release payment is created
    And a payment of type "INVESTMENT_RELEASE" is approved with status "success"
    And a coupon payment is created
    And a payment of type "COUPON_PAYMENT" is approved with status "success"
    Then 1 payments of type "PLATFORM_FEE_UPFRONT" exist for the token
    And 1 payments of type "INVESTMENT_PAYMENT" exist for the token
    And 1 payments of type "INVESTMENT_RELEASE" exist for the token
    And 1 payments of type "COUPON_PAYMENT" exist for the token

  Scenario: SC03: Investors can view only their GT investment payments
    # investor 1
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    # token 1
    And a manawan token manager user is logged in
    And a manawan token is created
    And an investment schedule is created
    And an approver user logs in
    And the manawan token is approved
    And a manawan token manager user is logged in
    # investor 1
    And an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    # token 2
    And a manawan token manager user is logged in
    And a manawan token is created
    And an investment schedule is created
    And an approver user logs in
    And the manawan token is approved
    # Check payments
    When an investor user is logged in
    Then 1 payments of type "INVESTMENT_PAYMENT" are visible for the investor

  Scenario: SC04: AIFM can confirm GT Investment payments
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an investment schedule is created
    And an approver user logs in
    And the manawan token is approved
    When an AIFM user is logged in
    Then 1 payments of type "INVESTMENT_PAYMENT" and state "SCHEDULED" exist for the token
    And payments can be confirmed
    And 1 payments of type "INVESTMENT_PAYMENT" and state "CONFIRMED" exist for the token

  Scenario: SC05: Other users cannot confirm investment payments
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an investment schedule is created
    And an approver user logs in
    And the manawan token is approved
    When an investor user is logged in
    Then 1 payments of type "INVESTMENT_PAYMENT" and state "SCHEDULED" exist for the token
    And payment confirmation is not allowed

  Scenario: SC06: GT manager can create Investment payment schedule for a given GT
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    When a manawan token is created
    And an investment schedule is created
    Then 1 payments of type "INVESTMENT_PAYMENT" and state "SCHEDULED" exist for the token

  Scenario: SC07: Other users cannot create Investment payment schedule for a given GT
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    When a manawan token is created
    And an investor user is logged in
    And an investment schedule cannot be created

  Scenario: SC08: Other users cannot see all payments on the platform
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user logs in
    And the manawan token is approved
    When an admin user logs in
    And an investment schedule is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And a coupon payment is created
    And a payment of type "COUPON_PAYMENT" is approved with status "success"
    Given an onboarder user is logged in
    Then no payments are listed

  Scenario: SC09: The investor can view payments pertaining to their own Manawan Token(s)
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user logs in
    And the manawan token is approved
    When an admin user logs in
    And a investment release payment is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And an investment schedule is created
    And a payment of type "INVESTMENT_RELEASE" is approved with status "success"
    And a coupon payment is created
    And a payment of type "COUPON_PAYMENT" is approved with status "success"
    When an investor user is logged in
    Then 1 payments of type "INVESTMENT_PAYMENT" exist for the token
    And 1 payments of type "PLATFORM_FEE_UPFRONT" exist for the token
    And 1 payments of type "COUPON_PAYMENT" exist for the token
    And 1 payments of type "INVESTMENT_RELEASE" exist for the token

  Scenario: SC010: The Originator can view payments pertaining to their own Manawan Tokens
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user logs in
    And the manawan token is approved
    When an admin user logs in
    And a investment release payment is created
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    And an investment schedule is created
    And a payment of type "INVESTMENT_RELEASE" is approved with status "success"
    And a coupon payment is created
    And a payment of type "COUPON_PAYMENT" is approved with status "success"
    When an originator user is logged in
    Then 1 payments of type "INVESTMENT_PAYMENT" exist for the token
    And 1 payments of type "INVESTMENT_RELEASE" exist for the token

  Scenario: SC011: The AIFM can confirm payments submitted to the Originator
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user logs in
    And the manawan token is approved
    When an admin user logs in
    And a coupon payment is created
    When an AIFM user is logged in
    And a payment of type "COUPON_PAYMENT" is approved with status "success"

  Scenario: SC012: The AIFM can confirm payments submitted to the Investor
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user logs in
    And the manawan token is approved
    When an admin user logs in
    And a investment release payment is created
    When an AIFM user is logged in
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "success"
    When an admin user logs in
    And an investment schedule is created
    When an AIFM user is logged in
    And a payment of type "INVESTMENT_RELEASE" is approved with status "success"

  Scenario: SC013: Other users cannot confirm payments submitted to the Originator and/or the Investor
    Given an onboarder user is logged in
    And a random investor name is selected
    And an investor is created
    And an approver user is logged in
    And the investor is approved
    And a manawan token manager user is logged in
    And a manawan token is created
    And an approver user logs in
    And the manawan token is approved
    When an admin user logs in
    And a investment release payment is created
    When an originator user is logged in
    And a payment of type "INVESTMENT_PAYMENT" is approved with status "failed"
    When an admin user logs in
    And an investment schedule is created
    When an originator user is logged in
    And a payment of type "INVESTMENT_RELEASE" is approved with status "failed"
    When an admin user logs in
    And a coupon payment is created
    When an originator user is logged in
    And a payment of type "COUPON_PAYMENT" is approved with status "failed"

  Scenario: SC014: The Manawan platform can calculate the upfront fee to be paid by an investor
    Given an investor is created and approved
    And an originator exists with name "OriginatorA"
    And a manawan token manager user logs in
    And a manawan token is created
    And an approver user is logged in
    And the manawan token is approved
    When an AIFM user is logged in
    And 1 payments of type "PLATFORM_FEE_UPFRONT" exist for the token
    And upfront fee is expected to be 0.2
    When an originator user logs in
    And the following BasisTokens are created
      | contractId | contractStartDate  | contractEndDate | crefoScore | purchasePrice | residualValue |
      | 102        | 01.01.2022         | 01.01.2024      | 100        | 2400.00       | 240.00        |
    And a manawan asset originator approver user logs in
    And the basis token creation report is approved
    And wait for basis tokens to be processed
    And the leasing payment states should be as follows
      | contractId | numScheduled | numConfirmed |
      | 102        | 24           | 0            |
    And the date is advanced on node to "2022-11-05"
    And the following monthly payments are uploaded
      | contractId | amountPaid | paymentLateDays |
      | 102        | 100.0      | 0               |
    When an AIFM user is logged in
    And 1 payments of type "PLATFORM_MONTHLY_RUNNING_FEE" exist for the token
    And monthly fee is expected to be 0.13448