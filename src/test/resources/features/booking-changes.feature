@booking @changes
Feature: Changing and cancelling bookings
  Full updates, partial updates and deletes need the auth token; without it the API answers 403 Forbidden.

  Background:
    Given a booking exists with:
      | firstname   | Nisha          |
      | lastname    | Ghosh-{unique} |
      | totalprice  | 120            |
      | depositpaid | true           |
      | checkin     | 2027-09-05     |
      | checkout    | 2027-09-08     |

  Scenario: A full update with a token replaces the booking
    Given I have an authentication token
    When I update that booking with:
      | firstname       | Nisha        |
      | lastname        | Ghosh-Mitra  |
      | totalprice      | 240          |
      | depositpaid     | false        |
      | checkin         | 2027-09-06   |
      | checkout        | 2027-09-10   |
      | additionalneeds | Late checkout |
    Then the response status is 200
    And the response matches the schema "booking.json"
    And the returned booking matches what was sent

  Scenario: A partial update changes only the given fields
    Given I have an authentication token
    When I partially update that booking with:
      | firstname  | Nishita |
      | totalprice | 130     |
    Then the response status is 200
    And the response contains the fields:
      | firstname   | Nishita    |
      | totalprice  | 130        |
      | depositpaid | true       |

  Scenario: An update without a token is forbidden
    Given I have no authentication token
    When I partially update that booking with:
      | firstname | Intruder |
    Then the response status is 403

  Scenario: Deleting a booking with a token removes it
    Given I have an authentication token
    When I delete that booking
    Then the response status is 201
    And fetching that booking returns 404

  Scenario: Deleting a booking without a token is forbidden
    Given I have no authentication token
    When I delete that booking
    Then the response status is 403
    And fetching that booking returns 200
