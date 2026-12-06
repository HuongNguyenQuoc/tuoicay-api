-- Create a default settings row for users who don't have one yet
INSERT INTO user_settings (user_id)
SELECT u.id
FROM users u
WHERE NOT EXISTS (
    SELECT 1 FROM user_settings s WHERE s.user_id = u.id
);