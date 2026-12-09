# Week 16 Test Matrix

| ID | Requirement | Test/evidence | Expected | Actual |
|---|---|---|---|---|
| S1 | Duplicate microchip business rule | `PetServiceUnitTests.createRejectsDuplicateMicrochipBeforeSave` | Conflict; no save | Pass |
| S2 | Missing pet resource | `PetServiceUnitTests.replaceReturnsNotFoundForMissingPetId` | 404-style domain exception; no save | Pass |
| S3 | Delete policy conflict | `PetServiceUnitTests.deleteTranslatesVisitHistoryConstraintToConflict` | Conflict and delete call | Pass |
| A1 | Anonymous denial | `Week16ApiSecurityTests.anonymousReadIsRejectedWith401` | 401 JSON | Pass |
| A2 | Reader denial with valid CSRF | `Week16ApiSecurityTests.readerMutationWithValidCsrfIsRejectedWith403` | 403; no persistence | Pass |
| A3 | Manager authorized success | `Week16ApiSecurityTests.managerCreateWithValidCsrfReturns201AndPersists` | 201 and row | Pass |
| A4 | Validation failure | `Week16ApiSecurityTests.invalidCreatePayloadReturns400WithoutPersistence` | 400 field errors | Pass |
| A5 | Missing resource | `Week16ApiSecurityTests.conflictingMissingIdReturns404` | 404 JSON | Pass |
| M1 | Successful MySQL multi-record commit | `Week16MySqlTransactionTests.successfulIntakeCommitsPetOwnerAndVisitInMySql` | One pet, owner, and visit commit | Source ready; execution blocked by missing disposable MySQL credentials |
| M2 | MySQL post-write rollback | `Week16MySqlTransactionTests.postWriteDuplicateOwnerFailureRollsBackEarlierMySqlWrites` | Earlier pet write rolled back; before-state retained | Source ready; execution blocked by missing disposable MySQL credentials |
| B1 | Login | Browser manager login | Manager identity and loaded workspace | Pass on H2 |
| B2 | List/detail/persistence | Browser list and pet detail lookup | Record appears and reload/detail remains | Pass on H2 |
| B3 | Create | Browser pet create | 201-style UI success and list row | Pass on H2 |
| B4 | Update | Browser pet edit | Updated name displayed | Pass on H2 |
| B5 | Delete policy/dialog | Browser custom delete confirmation | Confirmed delete succeeds or referenced delete is explained | Pass on H2 |
| B6 | Invalid form | Browser empty required pet fields | Browser blocks submission | Pass |
| B7 | Forbidden reader UI/action | Reader login | Manager sections hidden and reader role shown | Pass on H2 |
| B8 | Atomic main transaction | Browser new-patient intake | Pet, owner, and visit created by one request | Pass on H2 |
