# Week 17 Evidence

This folder records the tested branch state without retaining secrets.

- Clean build summary: [build-and-start.txt](build-and-start.txt)
- Maven test and local H2 configuration output: [build-and-startup-output.txt](build-and-startup-output.txt)
- Manager session screenshot: [aut_Manager.png](aut_Manager.png); it shows the account name only, not its password or session data.
- Packaged artifact: `target/webdev2-0.0.1-SNAPSHOT.jar`
- UAT scenarios: [uat.md](../uat.md)
- Setup reproduction: [setup.md](../setup.md)
- Schema: [database/week17-mysql.sql](../../../database/week17-mysql.sql)

Actual runtime observations:

- Frontend `/` returned `200`.
- `/api/csrf` returned `200`.
- Anonymous protected `/api/pets` returned `401`.
- Manager login returned `MANAGER`; reader login returned `READER`.
- Reader authenticated read returned `200`; reader mutation returned `403`.
- Manager pet create returned pet ID `1`.
- Filter/pagination reported 1 Rabbit record and page size 5.
- Successful atomic intake returned pet ID `2`.
- Duplicate-microchip intake returned `409`; duplicate-name search returned 0.
- Manager logout returned `204`.
- Stop/restart returned the persisted pet ID `1`.

No cookie, CSRF token, password, database password, or password hash is committed. Live MySQL execution is documented as unavailable in this environment.
