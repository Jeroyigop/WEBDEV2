CREATE TABLE IF NOT EXISTS app_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    user_role VARCHAR(32) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_app_user_username UNIQUE (username)
);

-- Run as a database administrator and replace the placeholder before execution.
CREATE USER IF NOT EXISTS 'webdev2_app'@'localhost' IDENTIFIED BY 'REPLACE_WITH_A_LOCAL_SECRET';
GRANT SELECT, INSERT, UPDATE, DELETE ON webdev2_lab7.* TO 'webdev2_app'@'localhost';
