@LoginTests
Feature: Login
  Various login tests
  
  Scenario: Admin user logs in successfully
    Given no user is logged in
    When a ncr admin user logs in
    Then the call is successful
    And valid access and refresh tokens are returned

  Scenario: Admin user logs in with invalid credential
    Given no user is logged in
    When a ncr admin user logs in with a invalid credential
    Then the call is not successful

  Scenario: Refresh tokens can be used
    Given no user is logged in
    When a ncr admin user logs in
    Then valid access and refresh tokens are returned
    And the refresh token can be used to get another access token
    And valid access and refresh tokens are returned
