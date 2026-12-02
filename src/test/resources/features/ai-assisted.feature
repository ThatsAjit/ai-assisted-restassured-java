@ai
Feature: AI-assisted execution
  As an automation engineer
  I want renamed or moved response fields resolved at run time and failures explained
  So that API contract drift costs less maintenance

  Background:
    When I create a booking with:
      | firstname       | Priya          |
      | lastname        | Sen-{unique}   |
      | totalprice      | 180            |
      | depositpaid     | true           |
      | checkin         | 2027-03-10     |
      | checkout        | 2027-03-14     |
      | additionalneeds | Breakfast      |
    Then the response status is 200

  Scenario: A booking id read through a legacy path is healed from the intent
    Then the "booking id" read through the legacy path "id" is a positive number
    And 1 field path was healed in this scenario
    And the healed path for "booking id" was decided by Claude or the heuristic

  Scenario: Two legacy guest-name paths are healed and the values still match what was sent
    Then the "guest first name" read through the legacy path "booking.firstName" equals "Priya"
    And the "booking check-in date" read through the legacy path "booking.dates.checkIn" equals "2027-03-10"
    And 2 field paths were healed in this scenario

  Scenario: A healed path is cached and reused instead of being healed again
    Then the "booking total price" read through the legacy path "booking.price" equals "180"
    And the "booking total price" read through the legacy path "booking.price" equals "180"
    And at most 1 field path was healed in this scenario
    And the heal cache holds a replacement for the path "booking.price"
