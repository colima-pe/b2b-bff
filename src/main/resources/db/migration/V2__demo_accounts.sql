-- Fictitious demo accounts, all with password colima-demo
INSERT INTO app_user (email, password_hash, full_name, job_title, active) VALUES
    ('pepito@demo.test', '$2a$10$q79Epuv5zNUFbuMeWIcJlOSnr8dMDw5KU1t/BtMq5zYNw1utUUNM6', 'Pepito Ramos', 'Propietario', TRUE),
    ('maria@demo.test',  '$2a$10$q79Epuv5zNUFbuMeWIcJlOSnr8dMDw5KU1t/BtMq5zYNw1utUUNM6', 'María Torres', 'Compradora',  TRUE),
    ('baja@demo.test',   '$2a$10$q79Epuv5zNUFbuMeWIcJlOSnr8dMDw5KU1t/BtMq5zYNw1utUUNM6', 'Cuenta de Baja', 'Comprador', FALSE);

INSERT INTO store (name, city, site_id) VALUES
    ('Ferretería Pepito', 'Barranca', 2),
    ('Ferretería Pepito Lima', 'Lima', 1),
    ('Ferretería El Constructor', 'Lima', 1);

INSERT INTO user_store (user_id, store_id)
SELECT u.id, s.id
FROM (VALUES
    ('pepito@demo.test', 'Ferretería Pepito'),
    ('pepito@demo.test', 'Ferretería Pepito Lima'),
    ('maria@demo.test',  'Ferretería El Constructor')
) AS v (email, store)
JOIN app_user u ON u.email = v.email
JOIN store s ON s.name = v.store;
