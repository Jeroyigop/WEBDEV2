# Browser Network Smoke Record — H2 Only

These are real browser requests to the local Spring Boot process, but that process used temporary H2. Do not treat this as MySQL evidence.

| Browser request | Result | UI/API observation |
|---|---:|---|
| `GET /api/pets?page=0&size=10&sort=name%2Casc` | `200` | JSON `Page` had three entries under `content`; UI rendered Basil, Clover, and Pixel |
| `GET /api/pets/1` | `200` | `PetResponse` had ID `1`, name `Clover`, species `Rabbit`, breed `Holland Lop`, and microchip `W13-QA-001`; UI displayed the same values |
| `GET /api/pets?page=0&size=10&sort=name%2Casc&species=Unicorn` | `200` | Empty `content`; UI displayed “No pets found.” |
| `GET /api/pets/999999` | `404` | `ErrorResponse` message was `Pet with ID 999999 was not found.`; UI displayed “Pet not found.” |
| List request intentionally intercepted in browser | `503` | Simulated JSON message `Temporary API outage`; UI displayed `Could not load pets: Temporary API outage` |

The three rows were inserted into the ephemeral H2 database only for this smoke check. No row comparison against MySQL was possible: local MySQL authentication was denied because no password was configured for this session.
