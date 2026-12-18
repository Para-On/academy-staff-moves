-- T05 • Prepared relationship and workflow fixtures for the scratch database.
-- Run this AFTER your own teams and employees DDL, and after inserting teams 101-103 and employees 11 and 12:
--   docker compose exec -T db sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -u learner scratch' < database/practice/T05-relationship-fixtures.sql
-- It assumes your tables are named teams and employees, each with a BIGINT primary key id.
DROP TABLE IF EXISTS practice_assignments;
DROP TABLE IF EXISTS practice_transfers;
CREATE TABLE practice_transfers(id BIGINT AUTO_INCREMENT PRIMARY KEY, employee_id BIGINT NOT NULL,
    source_team_id BIGINT NOT NULL, target_team_id BIGINT NOT NULL, status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    reason VARCHAR(200) NOT NULL,
    FOREIGN KEY(employee_id) REFERENCES employees(id), FOREIGN KEY(source_team_id) REFERENCES teams(id),
    FOREIGN KEY(target_team_id) REFERENCES teams(id));
CREATE TABLE practice_assignments(id BIGINT AUTO_INCREMENT PRIMARY KEY, employee_id BIGINT NOT NULL,
    team_id BIGINT NOT NULL, starts_on DATE NOT NULL, ends_on DATE, transfer_id BIGINT UNIQUE,
    FOREIGN KEY(employee_id) REFERENCES employees(id), FOREIGN KEY(team_id) REFERENCES teams(id),
    FOREIGN KEY(transfer_id) REFERENCES practice_transfers(id));
INSERT INTO practice_transfers(id,employee_id,source_team_id,target_team_id,status,reason) VALUES
    (1,11,101,102,'APPROVED','Finance project'),(2,12,101,102,'PENDING','Closer to the audit work');
INSERT INTO practice_assignments(employee_id,team_id,starts_on,ends_on,transfer_id) VALUES
    (11,101,'2026-01-01','2026-06-15',NULL),(11,102,'2026-06-15',NULL,1),(12,101,'2026-01-01',NULL,NULL);
-- Invalid reference check: run this on its own and record the error you get.
-- INSERT INTO practice_assignments(employee_id,team_id,starts_on) VALUES (999,101,'2026-06-15');
