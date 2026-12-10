# ReTap v1.0 Quality Assurance Record

our tests

**17 tests present is not 17 tests passing.** Run the complete suite with:

```bash
docker compose --env-file RetapAPI/.env -f compose.team.yaml -f compose.test.yaml run --rm tests
```

Result: **NOT RUN / NOT YET RECORDED**. Record test totals and failures from the Maven Surefire summary and attach a terminal screenshot.

| Automated class | Method count | Result |
| --- | ---: | --- |
| StarterApplicationTests | 1 | Pending run |
| MongoConnectionTests | 1 | Pending run |
| UserAccountRepositoryTests | 1 | Pending run |
| DecklistParserTest | 2 | Pending run |
| DecklistParserReleaseTests | 12 | Pending run |

![alt text](image.png)

## Manual test checklist 

| ID | Scenario | Expected outcome | Result | Evidence |
| --- | --- | --- | --- | --- |
| M01 | Fresh browser loads landing/login pages | UI reachable, navigation works | PASS
| M02 | Register with a new valid email | Account created; login available | PASS
| M03 | Log in with valid credentials | Home shows user; JWT accepted | PASS
| M04 | Try invalid password | Login rejected, no authorized room  | PASS
| M05 | Import a valid named decklist | Deck saved; quantities and commander correct | PASS
| M06 | Import malformed decklist or unknown card | Useful errors; no partial deck saved  | PASS
| M07 | Log out, log in, view saved decks | Previously imported deck still appears  | PASS
| M08 | Attempt another user's deck URL/API request | Unauthorized or not found; no other user's data exposed | PASS
| M09 | CREATE ROOM, choose saved deck | Selected deck loads; commander and library counts match | PASS
| M10 | Click library to draw, then drag a card to another zone | Library decrements; hand/target zone increases | PASS 
| M11 | Double-click battlefield card to tap and untap | Rotation and state toggle correctly | PASS
| M12 | Right-click card to inspect printing and rules | Accurate card detail dialog; closes properly | PASS
| M13 | If included in tag: VIEW ALL graveyard/exile and move a card via context menu | Gallery opens; move updates both zone counts | PASS
| M14 | If included in tag: scry/surveil then cancel and confirm | Cancel does not change library; confirm applies destinations  | PASS


