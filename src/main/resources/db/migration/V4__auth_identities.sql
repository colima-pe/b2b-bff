-- Passwords moved to b2b-auth; each profile points to its account there
ALTER TABLE app_user ADD COLUMN identity_id UUID;

UPDATE app_user SET identity_id = '00000000-0000-4000-8000-000000000001' WHERE email = 'pepito@demo.test';
UPDATE app_user SET identity_id = '00000000-0000-4000-8000-000000000002' WHERE email = 'maria@demo.test';
UPDATE app_user SET identity_id = '00000000-0000-4000-8000-000000000003' WHERE email = 'baja@demo.test';

ALTER TABLE app_user ALTER COLUMN identity_id SET NOT NULL;
ALTER TABLE app_user ADD CONSTRAINT app_user_identity_key UNIQUE (identity_id);
ALTER TABLE app_user DROP COLUMN password_hash;
