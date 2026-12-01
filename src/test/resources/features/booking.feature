@booking
Feature: Booking lifecycle
  Guests create bookings without a token; reading is public; changing or deleting needs the token cookie.
  The demo API is shared, so each scenario creates its own booking with a unique last name and deletes it afterwards.

  Scenario: Creating a booking returns an id and echoes the booking
    When I create a booking with:
      | firstname       | Priya          |
      | lastname        | Sen-{unique}   |
      | totalprice      | 180            |
      | depositpaid     | true           |
      | checkin         | 2027-03-10     |
      | checkout        | 2027-03-14     |
      | additionalneeds | Breakfast      |
    Then the response status is 200
    And the response matches the schema "created-booking.json"
    And the response contains a booking id
    And the returned booking matches what was sent

  Scenario: A created booking can be fetched by id
    Given a booking exists with:
      | firstname   | Rahul          |
      | lastname    | Das-{unique}   |
      | totalprice  | 95             |
      | depositpaid | false          |
      | checkin     | 2027-05-01     |
      | checkout    | 2027-05-03     |
    When I fetch that booking
    Then the response status is 200
    And the response matches the schema "booking.json"
    And the returned booking matches what was sent

  Scenario: Fetching an unknown booking returns 404
    When I fetch booking 999999999
    Then the response status is 404

  Scenario: The booking list includes a newly created booking
    Given a booking exists with:
      | firstname   | Meera          |
      | lastname    | Roy-{unique}   |
      | totalprice  | 210            |
      | depositpaid | true           |
      | checkin     | 2027-06-11     |
      | checkout    | 2027-06-13     |
    When I list all bookings
    Then the response status is 200
    And the response matches the schema "booking-list.json"
    And the booking list is not empty
    And the booking list contains that booking

  Scenario: Bookings can be filtered by last name
    Given a booking exists with:
      | firstname   | Arjun          |
      | lastname    | Bose-{unique}  |
      | totalprice  | 150            |
      | depositpaid | false          |
      | checkin     | 2027-07-20     |
      | checkout    | 2027-07-22     |
    When I list bookings filtered by that booking's last name
    Then the response status is 200
    And the booking list contains only that booking

  Scenario: Creating a booking without the required fields fails
    When I create a booking with only:
      | firstname | Incomplete |
    Then the response status is 500
