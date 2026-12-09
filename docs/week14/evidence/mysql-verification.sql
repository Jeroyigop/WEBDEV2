-- Read-only application verification. Run only against the disposable week14_lab schema.
-- Replace both markers with the exact fabricated values submitted through the application.
USE week14_lab;

SET @success_microchip = 'REPLACE-WITH-SUCCESS-MICROCHIP';
SET @failed_microchip = 'REPLACE-WITH-FAILED-MICROCHIP';
SET @duplicate_owner_email = 'REPLACE-WITH-EXISTING-OWNER-EMAIL';

-- BEFORE the controlled failing intake: pet and visit markers should be absent,
-- while the duplicate email should already belong to an existing owner.
SELECT COUNT(*) AS failed_intake_pet_rows_before
FROM pet
WHERE microchip_number = @failed_microchip;

SELECT COUNT(*) AS failed_intake_owner_rows_before
FROM pet_owner
WHERE email = @duplicate_owner_email;

SELECT COUNT(*) AS failed_intake_visit_rows_before
FROM vet_visit AS v
JOIN pet AS p ON p.id = v.pet_id
WHERE p.microchip_number = @failed_microchip;

-- A committed intake should return its pet, linked owner, and first visit.
SELECT p.id AS pet_id, p.microchip_number, p.name AS pet_name,
       o.id AS owner_id, o.full_name, o.email,
       v.id AS visit_id, v.visit_at, v.visit_type, v.fee
FROM pet AS p
JOIN vet_visit AS v ON v.pet_id = p.id
JOIN pet_owner AS o ON o.id = v.owner_id
WHERE p.microchip_number = @success_microchip;

-- A deliberately failed duplicate-owner intake should leave no pet or visit for this marker.
SELECT COUNT(*) AS failed_intake_pet_rows
FROM pet
WHERE microchip_number = @failed_microchip;

SELECT COUNT(*) AS failed_intake_visit_rows
FROM vet_visit AS v
JOIN pet AS p ON p.id = v.pet_id
WHERE p.microchip_number = @failed_microchip;

SELECT COUNT(*) AS duplicate_owner_rows_after
FROM pet_owner
WHERE email = @duplicate_owner_email;
