-- T06 • Synthetic Acacia snapshot for the restore drill. Restore it into the sandbox catalog only:
--   docker compose exec -T db sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -u learner sandbox' < database/practice/T06-sandbox-dump.sql
-- Then compare counts with the live acacia catalog. Expected: 3 teams, 2 employees, 2 assignments, 3 transfers.

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;
DROP TABLE IF EXISTS `teams`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `teams` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(12) NOT NULL,
  `name` varchar(100) NOT NULL,
  `accepting` tinyint(1) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=104 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `teams` WRITE;
/*!40000 ALTER TABLE `teams` DISABLE KEYS */;
INSERT INTO `teams` VALUES (101,'OPS','Ops',1),(102,'FIN','Finance',1),(103,'LEG','Legal',0);
/*!40000 ALTER TABLE `teams` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `employees`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `employees` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `code` varchar(12) NOT NULL,
  `full_name` varchar(100) NOT NULL,
  `email` varchar(160) NOT NULL,
  `active` tinyint(1) NOT NULL DEFAULT '1',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `code` (`code`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `employees` WRITE;
/*!40000 ALTER TABLE `employees` DISABLE KEYS */;
INSERT INTO `employees` VALUES (11,'E011','Lea Tan','lea@example.test',1,'2026-12-18 03:23:22','2026-12-18 03:23:22'),(12,'E012','Nico Uy','nico@example.test',1,'2026-12-18 03:23:22','2026-12-18 03:23:22');
/*!40000 ALTER TABLE `employees` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `assignments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `assignments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `employee_id` bigint NOT NULL,
  `team_id` bigint NOT NULL,
  `starts_on` date NOT NULL,
  `ends_on` date DEFAULT NULL,
  `transfer_id` bigint DEFAULT NULL,
  `current_employee` bigint GENERATED ALWAYS AS (if((`ends_on` is null),`employee_id`,NULL)) VIRTUAL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `transfer_id` (`transfer_id`),
  UNIQUE KEY `current_employee` (`current_employee`),
  KEY `employee_id` (`employee_id`),
  KEY `team_id` (`team_id`),
  CONSTRAINT `assignments_ibfk_1` FOREIGN KEY (`employee_id`) REFERENCES `employees` (`id`),
  CONSTRAINT `assignments_ibfk_2` FOREIGN KEY (`team_id`) REFERENCES `teams` (`id`),
  CONSTRAINT `assignments_ibfk_3` FOREIGN KEY (`transfer_id`) REFERENCES `transfers` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `assignments` WRITE;
/*!40000 ALTER TABLE `assignments` DISABLE KEYS */;
INSERT INTO `assignments` (`id`, `employee_id`, `team_id`, `starts_on`, `ends_on`, `transfer_id`) VALUES (1,11,101,'2026-01-01',NULL,NULL),(2,12,101,'2026-01-01',NULL,NULL);
/*!40000 ALTER TABLE `assignments` ENABLE KEYS */;
UNLOCK TABLES;
DROP TABLE IF EXISTS `transfers`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `transfers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `employee_id` bigint NOT NULL,
  `source_team_id` bigint NOT NULL,
  `target_team_id` bigint NOT NULL,
  `status` varchar(16) DEFAULT 'PENDING',
  `reason` varchar(200) NOT NULL,
  `submitted_at` timestamp(6) NULL DEFAULT CURRENT_TIMESTAMP(6),
  `decided_at` timestamp(6) NULL DEFAULT NULL,
  `decided_by` int DEFAULT NULL,
  `rejection_reason` varchar(200) DEFAULT NULL,
  `pending_employee` bigint GENERATED ALWAYS AS (if((`status` = _utf8mb4'PENDING'),`employee_id`,NULL)) VIRTUAL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `pending` (`pending_employee`),
  KEY `employee_id` (`employee_id`),
  KEY `source_team_id` (`source_team_id`),
  KEY `target_team_id` (`target_team_id`),
  CONSTRAINT `transfers_ibfk_1` FOREIGN KEY (`employee_id`) REFERENCES `employees` (`id`),
  CONSTRAINT `transfers_ibfk_2` FOREIGN KEY (`source_team_id`) REFERENCES `teams` (`id`),
  CONSTRAINT `transfers_ibfk_3` FOREIGN KEY (`target_team_id`) REFERENCES `teams` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

LOCK TABLES `transfers` WRITE;
/*!40000 ALTER TABLE `transfers` DISABLE KEYS */;
INSERT INTO `transfers` (`id`, `employee_id`, `source_team_id`, `target_team_id`, `status`, `reason`, `submitted_at`, `decided_at`, `decided_by`, `rejection_reason`) VALUES (1,11,101,102,'PENDING','Join the budgeting project','2026-12-18 03:23:22.530418',NULL,NULL,NULL),(2,12,101,103,'REJECTED','Contract review rotation','2026-12-18 03:23:22.530418','2026-06-10 09:00:00.000000',21,'Legal intake is closed'),(3,11,101,103,'REJECTED','Compliance training','2026-12-18 03:23:22.530418','2026-05-04 14:30:00.000000',21,'Apply after the budget cycle');
/*!40000 ALTER TABLE `transfers` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

