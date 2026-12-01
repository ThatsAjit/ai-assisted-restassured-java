@health
Feature: API health
  The booking API exposes a ping endpoint that answers 201 Created when the service is up.

  Scenario: The health endpoint reports the service is up
    When I check the API health endpoint
    Then the response status is 201
    And the response body is "Created"
    And the response arrives within 10 seconds
