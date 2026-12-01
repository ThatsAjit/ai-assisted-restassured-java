@auth
Feature: Authentication
  Updating or deleting a booking needs a token issued by POST /auth.

  Scenario: Valid credentials return a token
    When I request a token with the demo credentials
    Then the response status is 200
    And the response content type is JSON
    And the response contains a non-empty token

  Scenario: Wrong credentials are rejected with a reason
    When I request a token with username "admin" and password "wrong-password"
    Then the response status is 200
    And the response contains the fields:
      | reason | Bad credentials |
