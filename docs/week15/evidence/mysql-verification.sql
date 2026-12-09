-- Run only against the disposable WEBDEV2 lab schema after provisioning fictional accounts.
-- Do not select or copy password_hash values into evidence.

SELECT username, user_role,
       CASE WHEN password_hash LIKE '$2%' THEN 'BCrypt-shaped' ELSE 'unexpected' END AS password_storage
FROM app_user
ORDER BY username;

-- Replace the marker with a fabricated microchip used only in the lab test.
SELECT COUNT(*) AS matching_pet_rows
FROM pet
WHERE microchip_number = 'REPLACE_WITH_FABRICATED_TEST_MARKER';

-- Expected after a reader's valid-CSRF denied create: matching_pet_rows = 0.
-- Expected after a manager's successful create: matching_pet_rows = 1.
-- After manager delete and reload: matching_pet_rows = 0.
