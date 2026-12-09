-- Week 17 reviewed MySQL schema release.
-- Run manually by the DBA on a disposable/new database. Replace placeholders locally.
-- Runtime ownership and privileges are intentionally separated.

CREATE DATABASE IF NOT EXISTS webdev2_week17_test
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE webdev2_week17_test;

CREATE TABLE IF NOT EXISTS app_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    user_role VARCHAR(32) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_app_user_username UNIQUE (username)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS pet (
    id BIGINT NOT NULL AUTO_INCREMENT,
    microchip_number VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    species VARCHAR(80) NOT NULL,
    breed VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_pet_microchip_number UNIQUE (microchip_number)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS pet_owner (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    phone VARCHAR(30) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_pet_owner_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vet_visit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pet_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    visit_at DATETIME(6) NOT NULL,
    visit_type VARCHAR(80) NOT NULL,
    notes VARCHAR(500) NULL,
    fee DECIMAL(8,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_vet_visit_pet FOREIGN KEY (pet_id) REFERENCES pet(id),
    CONSTRAINT fk_vet_visit_owner FOREIGN KEY (owner_id) REFERENCES pet_owner(id)
) ENGINE=InnoDB;

CREATE USER IF NOT EXISTS 'webdev2_week17_app'@'localhost'
    IDENTIFIED BY 'REPLACE_WITH_A_LOCAL_TEST_SECRET';

GRANT SELECT, INSERT, UPDATE, DELETE
    ON webdev2_week17_test.*
    TO 'webdev2_week17_app'@'localhost';

-- The runtime account intentionally receives no ALTER, DROP, CREATE, or TRUNCATE.
