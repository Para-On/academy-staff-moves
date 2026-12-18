CREATE TABLE practice_notes(id BIGINT PRIMARY KEY, title VARCHAR(160) NOT NULL);
CREATE TABLE events(id BIGINT AUTO_INCREMENT PRIMARY KEY, actor_id INT NOT NULL, entity_type VARCHAR(30) NOT NULL,
    entity_id BIGINT NOT NULL, action VARCHAR(32) NOT NULL, quantity_delta INT DEFAULT 0, occurred_at TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6));
CREATE TABLE teams(id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(12) NOT NULL, name VARCHAR(100) NOT NULL, accepting BOOLEAN);
CREATE TABLE employees(id BIGINT AUTO_INCREMENT PRIMARY KEY, code VARCHAR(12) UNIQUE NOT NULL,
    full_name VARCHAR(100) NOT NULL, email VARCHAR(160) UNIQUE NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP);
CREATE TABLE transfers(id BIGINT AUTO_INCREMENT PRIMARY KEY,employee_id BIGINT NOT NULL,source_team_id BIGINT NOT NULL,
    target_team_id BIGINT NOT NULL, status VARCHAR(16) DEFAULT 'PENDING', reason VARCHAR(200) NOT NULL,
    submitted_at TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6), decided_at TIMESTAMP(6) NULL, decided_by INT, rejection_reason VARCHAR(200),
    pending_employee BIGINT AS (IF(status='PENDING',employee_id,NULL)), CONSTRAINT pending UNIQUE(pending_employee),
    FOREIGN KEY(employee_id) REFERENCES employees(id), FOREIGN KEY(source_team_id) REFERENCES teams(id), FOREIGN KEY(target_team_id) REFERENCES teams(id));
CREATE TABLE assignments(id BIGINT AUTO_INCREMENT PRIMARY KEY, employee_id BIGINT NOT NULL, team_id BIGINT NOT NULL,
    starts_on DATE NOT NULL, ends_on DATE,transfer_id BIGINT UNIQUE,
    current_employee BIGINT AS (IF(ends_on IS NULL,employee_id,NULL)) UNIQUE,
    FOREIGN KEY(employee_id) REFERENCES employees(id), FOREIGN KEY(team_id) REFERENCES teams(id), FOREIGN KEY(transfer_id) REFERENCES transfers(id));
CREATE VIEW current_members AS SELECT employee_id,team_id FROM assignments WHERE ends_on IS NULL;
