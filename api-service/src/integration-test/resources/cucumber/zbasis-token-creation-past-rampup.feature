Feature: Basis Token Creation Past rampup end
   Basis token creation tests with expired rampup

Scenario: Basis Tokens that are not linked are not created due to expired ramp-up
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
And the date is advanced on node to "2030-09-19"
And an originator user is logged in
And a weekly basis token creation report is uploaded
And a manawan asset originator approver user is logged in
When the basis token creation report is approved
And wait for basis tokens to be processed
Then the basis tokens are not created