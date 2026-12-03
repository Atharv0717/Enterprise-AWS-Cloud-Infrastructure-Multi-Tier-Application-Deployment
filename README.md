# Enterprise AWS Multi-Tier Web Application (Company Vault)

Production-style, highly available 3-tier deployment on AWS (region **ap-south-1, Mumbai**): custom VPC, public/private subnets across 2 AZs, Bastion host, private app servers behind an Application Load Balancer with Auto Scaling, RDS MySQL, EBS + EFS storage, S3 document vault, and CloudWatch / SNS / CloudTrail monitoring.

> Application: Spring Boot "Employee Management and Company Vault" (`com.atharv.ems`, port 8080).

## Architecture

![Architecture](architecture/AWS_Company_Vault_3-Tier_Architecture.png)

| Layer | Resources |
|---|---|
| Network | VPC `Enterprise-WebApp-VPC` 10.0.0.0/16, Internet Gateway `Enterprise-IGW`, NAT Gateway `Enterprise-NAT-A`, route tables Public / Private |
| Compute | `Enterprise-Bastion` (t3.micro, public), `Enterprise-App-01/02` (t3.small, private), Amazon Linux 2023, IMDSv2 required |
| Load balancing | `CompanyVault-ALB` (internet-facing, HTTP:80) to target group `CompanyVault-TG` (HTTP:8080) |
| Auto Scaling | `CompanyVault-ASG`, launch template `CompanyVault-Launch-Template`, min 2 / max 4, target tracking CPU 60% |
| Database | RDS MySQL `database-1` (db.t3.micro) in `companyvault-db-subnet-group`, database `emsdb` |
| Storage | EBS volume mounted at `/data/companyvault`, EFS `CompanyVault-EFS` mounted at `/mnt/companyvault-efs`, S3 `company-vault-2026` (versioning on) |
| Security | Security groups (ALB, App-EC2, Bastion, RDS-MySQL, EFS), IAM role `CompanyVault-EC2-S3-Role` (least-privilege S3 policy) |
| Monitoring | CloudWatch alarms to SNS to email, CloudTrail trail `CompanyVault-Trail` to `company-vault-cloudtrail-2026` |

### Subnets

| Tier | Subnet | CIDR | Availability Zone |
|---|---|---|---|
| Public | Public-Subnet-A | 10.0.1.0/24 | ap-south-1a |
| Public | Public-Subnet-B | 10.0.2.0/24 | ap-south-1b |
| Application | Private-App-Subnet-A | 10.0.11.0/24 | ap-south-1a |
| Application | Private-App-Subnet-B | 10.0.12.0/24 | ap-south-1b |
| Database | Private-DB-Subnet-A | 10.0.21.0/24 | ap-south-1a |
| Database | Private-DB-Subnet-B | 10.0.22.0/24 | ap-south-1b |

### EC2 instances

| Role | Name | Subnet | Instance type | S3 IAM role attached? |
|---|---|---|---|---|
| Bastion | Enterprise-Bastion | Public-Subnet-A | t3.micro | No |
| Application 1 | Enterprise-App-01 | Private-App-Subnet-A | t3.small | Yes |
| Application 2 | Enterprise-App-02 | Private-App-Subnet-B | t3.small | Yes |

### Traffic and security flow
`Internet -> ALB-SG (80/443) -> ALB -> App-EC2-SG (8080 from ALB-SG only) -> RDS-MySQL-SG (3306 from App-EC2-SG only)`
Admin access: `You -> Bastion (22 from one trusted IP) -> private EC2 (22 from Bastion-SG only)`.

## Application (`app/`)
Spring Boot "Company Vault" (Java 17, Maven): employee management, payroll/PF estimates, document vault in S3, MySQL on RDS. Schema: `app/database/company_vault_schema.sql`. Demo files: `app/uploads/`, loaded to S3 with `app/scripts/upload-demo-files-to-s3.sh`. Configuration is by environment variables only (`DB_HOST`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD`, `APP_S3_BUCKET`, `APP_AWS_REGION`); no secrets are stored in the repo. Details: `app/README.md`.

## Requirement checklist (from the project brief)

| # | Brief item | Status | Evidence |
|---|---|---|---|
| 1 | Custom VPC | Done | 02 |
| 2 | 2 public + 2 private subnets, 2 AZs | Done (plus 2 DB subnets) | 01, 40 |
| 3 | IGW + NAT Gateway | Done | 03, 04 |
| 4 | Public / private route tables | Done | 05-08 |
| 5 | Bastion host in public subnet | Done | 16, 26 |
| 6 | App EC2 in private subnets | Done | 14, 15 |
| 7 | Application Load Balancer | Done | 35, 36 |
| 8 | Auto Scaling Group | Done | 37-39 |
| 9 | RDS MySQL in private subnets | Done | 41-43 |
| 10 | EBS + EFS | Done | 44-50 |
| 11 | S3 bucket for app files/backups | Done | 18-19, 67-78 |
| 12 | CloudWatch alarms + CloudTrail | Done | 51-55, 59-62 |

Not covered by these screenshots: VPC Peering, custom Network ACLs (default NACL), a second (internal) ALB, Route 53 (excluded by the brief), RDS Multi-AZ standby.

## Repository layout

```
architecture/    architecture diagram (PNG)
app/             Company Vault Spring Boot source (company_vault_final): pom.xml, src/, database/, scripts/, uploads/
docs/            IMPLEMENTATION, implementation-guide, monitoring-extension, troubleshooting
iam-policies/    trust policy + least-privilege S3 policy
screenshots/     78 numbered screenshots (1280 px wide, browser tabs/taskbar cropped)
scripts/         app install, RDS import, EBS/EFS mount, SNS + CloudWatch alarms
.gitignore  LICENSE  README.md
```

## How to reproduce (summary)
1. Build network, security groups, EC2, IAM role, S3 (screens 01-25).
2. Upload `app/` to S3 (`s3://company-vault-2026/Company_vault/company_vault_final/`). On each app server: `scripts/01-pull-app-and-install.sh`, then `scripts/02-rds-import-and-run.sh`.
3. Create target group, ALB, launch template, ASG (31-39).
4. RDS in the DB subnet group, import schema (41-43).
5. Mount EBS and EFS: `scripts/03-ebs-mount.sh`, `scripts/04-efs-mount.sh`.
6. SNS + alarms: `scripts/05-sns-cloudwatch-alarms.sh` (see `docs/monitoring-alerts.md`).
7. CloudTrail to S3 (62, 65, 66).

## Troubleshooting
See [docs/troubleshooting.md](docs/troubleshooting.md) and [docs/implementation-guide.md](docs/implementation-guide.md): EC2 unreachable, ALB target unhealthy, private EC2 no internet, app cannot reach RDS, ASG not launching, EFS not mounting.

## Screenshot gallery

### 1. Networking (VPC, subnets, IGW, NAT, route tables)

**01. Subnets: Public-A/B, Private-App-A/B (+ DB subnets)**

![Subnets: Public-A/B, Private-App-A/B (+ DB subnets)](screenshots/01-vpc-subnets-list.png)

**02. VPC Enterprise-WebApp-VPC 10.0.0.0/16**

![VPC Enterprise-WebApp-VPC 10.0.0.0/16](screenshots/02-vpc-details-enterprise-webapp-vpc.png)

**03. NAT Gateway Enterprise-NAT-A in Public-Subnet-A**

![NAT Gateway Enterprise-NAT-A in Public-Subnet-A](screenshots/03-nat-gateway-enterprise-nat-a.png)

**04. Internet Gateway Enterprise-IGW attached to VPC**

![Internet Gateway Enterprise-IGW attached to VPC](screenshots/04-internet-gateway-enterprise-igw.png)

**05. Enterprise-Public-RT subnet associations**

![Enterprise-Public-RT subnet associations](screenshots/05-public-rt-subnet-associations.png)

**06. Enterprise-Public-RT routes: 0.0.0.0/0 to IGW**

![Enterprise-Public-RT routes: 0.0.0.0/0 to IGW](screenshots/06-public-rt-routes-to-igw.png)

**07. Enterprise-Private-RT subnet associations**

![Enterprise-Private-RT subnet associations](screenshots/07-private-rt-subnet-associations.png)

**08. Enterprise-Private-RT routes: 0.0.0.0/0 to NAT**

![Enterprise-Private-RT routes: 0.0.0.0/0 to NAT](screenshots/08-private-rt-routes-to-nat.png)


### 2. Security groups

**09. App-EC2-SG: 8080 from ALB-SG, 22 from Bastion-SG**

![App-EC2-SG: 8080 from ALB-SG, 22 from Bastion-SG](screenshots/09-sg-app-ec2.png)

**10. EFS-SG: NFS 2049 from App-EC2-SG**

![EFS-SG: NFS 2049 from App-EC2-SG](screenshots/10-sg-efs.png)

**11. Bastion-SG: SSH 22 from a single admin IP**

![Bastion-SG: SSH 22 from a single admin IP](screenshots/11-sg-bastion.png)

**12. RDS-MySQL-SG: 3306 from App-EC2-SG**

![RDS-MySQL-SG: 3306 from App-EC2-SG](screenshots/12-sg-rds-mysql.png)

**13. ALB-SG: HTTP 80 / HTTPS 443 from internet**

![ALB-SG: HTTP 80 / HTTPS 443 from internet](screenshots/13-sg-alb.png)


### 3. EC2 instances (Bastion + private app servers)

**14. Enterprise-App-01 (private subnet A)**

![Enterprise-App-01 (private subnet A)](screenshots/14-ec2-app-01-details.png)

**15. Enterprise-App-02 (private subnet B)**

![Enterprise-App-02 (private subnet B)](screenshots/15-ec2-app-02-details.png)

**16. Enterprise-Bastion (public subnet A)**

![Enterprise-Bastion (public subnet A)](screenshots/16-ec2-bastion-details.png)

**17. All three instances running, 3/3 checks passed**

![All three instances running, 3/3 checks passed](screenshots/17-ec2-instances-list.png)


### 4. S3 bucket and IAM role

**18. S3 bucket company-vault-2026 created**

![S3 bucket company-vault-2026 created](screenshots/18-s3-bucket-company-vault-created.png)

**19. S3 bucket versioning enabled**

![S3 bucket versioning enabled](screenshots/19-s3-bucket-versioning-enabled.png)

**20. IAM role CompanyVault-EC2-S3-Role**

![IAM role CompanyVault-EC2-S3-Role](screenshots/20-iam-role-summary.png)

**21. Role permissions: CompanyVault-S3-Access-Policy**

![Role permissions: CompanyVault-S3-Access-Policy](screenshots/21-iam-role-permissions.png)

**22. Least-privilege S3 policy (JSON)**

![Least-privilege S3 policy (JSON)](screenshots/22-iam-s3-policy-json.png)

**23. IAM role attached to App-01**

![IAM role attached to App-01](screenshots/23-attach-iam-role-app-01.png)

**24. IAM role attached to App-02**

![IAM role attached to App-02](screenshots/24-attach-iam-role-app-02.png)

**25. Bastion has no IAM role (least privilege)**

![Bastion has no IAM role (least privilege)](screenshots/25-bastion-no-iam-role.png)


### 5. Bastion access and pulling the app from S3

**26. Copy key pair to Bastion with scp**

![Copy key pair to Bastion with scp](screenshots/26-scp-key-to-bastion.png)

**27. SSH to App-01, assumed role + env vars**

![SSH to App-01, assumed role + env vars](screenshots/27-ssh-app-01-identity-and-env.png)

**28. SSH to App-02, assumed role + env vars**

![SSH to App-02, assumed role + env vars](screenshots/28-ssh-app-02-identity-and-env.png)

**29. App-02 pulls project from S3**

![App-02 pulls project from S3](screenshots/29-s3-app-download-app-02.png)

**30. App-01 pulls project from S3**

![App-01 pulls project from S3](screenshots/30-s3-app-download-app-01.png)


### 6. Target group and application build

**31. Target group CompanyVault-TG (HTTP:8080)**

![Target group CompanyVault-TG (HTTP:8080)](screenshots/31-target-group-details.png)

**32. Registered targets App-01 / App-02**

![Registered targets App-01 / App-02](screenshots/32-target-group-registered-targets.png)

**33. App-01: install Java 17, Maven, MariaDB client**

![App-01: install Java 17, Maven, MariaDB client](screenshots/33-app-01-install-java-maven-mariadb.png)

**34. App-02: install Java 17, Maven, MariaDB client**

![App-02: install Java 17, Maven, MariaDB client](screenshots/34-app-02-install-java-maven-mariadb.png)


### 7. Application Load Balancer and Auto Scaling

**35. CompanyVault-ALB internet-facing, Active**

![CompanyVault-ALB internet-facing, Active](screenshots/35-alb-details.png)

**36. ALB listener HTTP:80 forwards to CompanyVault-TG**

![ALB listener HTTP:80 forwards to CompanyVault-TG](screenshots/36-alb-listener-http-80.png)

**37. Launch template CompanyVault-Launch-Template**

![Launch template CompanyVault-Launch-Template](screenshots/37-launch-template.png)

**38. ASG scaling: target tracking CPU 60**

![ASG scaling: target tracking CPU 60](screenshots/38-asg-scaling-policy.png)

**39. Auto Scaling group CompanyVault-ASG**

![Auto Scaling group CompanyVault-ASG](screenshots/39-asg-details.png)


### 8. Database tier (RDS MySQL)

**40. Final VPC resource map with DB subnets**

![Final VPC resource map with DB subnets](screenshots/40-vpc-resource-map-final.png)

**41. RDS subnet group (Private-DB-Subnet-A/B)**

![RDS subnet group (Private-DB-Subnet-A/B)](screenshots/41-rds-db-subnet-group.png)

**42. Schema imported: emsdb, tables employees + stored_documents**

![Schema imported: emsdb, tables employees + stored_documents](screenshots/42-mysql-emsdb-tables.png)

**43. RDS database-1 Available**

![RDS database-1 Available](screenshots/43-rds-database-available.png)


### 9. Storage: EBS and EFS

**44. Attach EBS volume to App-01**

![Attach EBS volume to App-01](screenshots/44-ebs-attach-volume.png)

**45. EBS: mkfs.xfs and mount at /data/companyvault**

![EBS: mkfs.xfs and mount at /data/companyvault](screenshots/45-ebs-format-and-mount.png)

**46. EBS: persistent /etc/fstab entry**

![EBS: persistent /etc/fstab entry](screenshots/46-ebs-fstab-entry.png)

**47. EBS: blkid and mount -a verification**

![EBS: blkid and mount -a verification](screenshots/47-ebs-blkid-mount-all.png)

**48. EFS file system CompanyVault-EFS**

![EFS file system CompanyVault-EFS](screenshots/48-efs-file-system.png)

**49. EFS mount targets Available in both AZs**

![EFS mount targets Available in both AZs](screenshots/49-efs-mount-targets-available.png)

**50. Install amazon-efs-utils and mount EFS**

![Install amazon-efs-utils and mount EFS](screenshots/50-efs-utils-install-and-mount.png)


### 10. CloudWatch + SNS: CPU alarm

**51. CloudWatch EC2 metrics (CPU, EBS)**

![CloudWatch EC2 metrics (CPU, EBS)](screenshots/51-cloudwatch-ec2-metrics.png)

**52. SNS confirmation email (CPU alarm topic)**

![SNS confirmation email (CPU alarm topic)](screenshots/52-sns-cpu-subscription-email.png)

**53. SNS subscription confirmed (CPU alarm)**

![SNS subscription confirmed (CPU alarm)](screenshots/53-sns-cpu-subscription-confirmed.png)

**54. SNS topic CompanyVault-High-CPU-Alarm: Confirmed**

![SNS topic CompanyVault-High-CPU-Alarm: Confirmed](screenshots/54-sns-cpu-topic-confirmed.png)

**55. CloudWatch alarm: CPUUtilization > 60**

![CloudWatch alarm: CPUUtilization > 60](screenshots/55-cloudwatch-high-cpu-alarm.png)


### 11. Application running behind the ALB

**56. App login page via ALB DNS**

![App login page via ALB DNS](screenshots/56-app-login-page.png)

**57. Administrator dashboard via ALB**

![Administrator dashboard via ALB](screenshots/57-app-admin-dashboard.png)

**58. Spring Boot started on App-02**

![Spring Boot started on App-02](screenshots/58-spring-boot-run-app-02.png)


### 12. ALB UnHealthyHostCount alarm + CloudTrail

**59. CloudWatch alarm: UnHealthyHostCount > 0 (In alarm)**

![CloudWatch alarm: UnHealthyHostCount > 0 (In alarm)](screenshots/59-cloudwatch-alb-unhealthy-alarm.png)

**60. SNS confirmation email (ALB alarm topic)**

![SNS confirmation email (ALB alarm topic)](screenshots/60-sns-alb-subscription-email.png)

**61. SNS subscription confirmed (ALB alarm)**

![SNS subscription confirmed (ALB alarm)](screenshots/61-sns-alb-subscription-confirmed.png)

**62. CloudTrail CompanyVault-Trail logging**

![CloudTrail CompanyVault-Trail logging](screenshots/62-cloudtrail-trail-logging.png)


### 13. Application features, S3 evidence and audit logs

**63. Admin: employee list**

![Admin: employee list](screenshots/63-app-admin-employee-list.png)

**64. Admin: add employee**

![Admin: add employee](screenshots/64-app-add-employee-form.png)

**65. CloudTrail log files in S3**

![CloudTrail log files in S3](screenshots/65-cloudtrail-logs-in-s3.png)

**66. CloudTrail S3 bucket AWSLogs/**

![CloudTrail S3 bucket AWSLogs/](screenshots/66-s3-cloudtrail-bucket.png)

**67. Vault bucket: employees/ prefix**

![Vault bucket: employees/ prefix](screenshots/67-s3-employees-prefix.png)

**68. Alarm email received: High CPU (OK to ALARM)**

![Alarm email received: High CPU (OK to ALARM)](screenshots/68-alarm-email-high-cpu.png)

**69. Admin: payroll and PF estimates**

![Admin: payroll and PF estimates](screenshots/69-app-admin-payroll.png)

**70. S3 per-employee backup/ folder**

![S3 per-employee backup/ folder](screenshots/70-s3-employee-backup-folder.png)

**71. Employee dashboard (own data only)**

![Employee dashboard (own data only)](screenshots/71-app-employee-dashboard.png)

**72. Documents page with uploaded files**

![Documents page with uploaded files](screenshots/72-app-documents-page.png)

**73. S3 employee folders: company-document, hr-document**

![S3 employee folders: company-document, hr-document](screenshots/73-s3-employee-document-folders.png)

**74. MySQL verification: 16 employees**

![MySQL verification: 16 employees](screenshots/74-mysql-employees-16-rows.png)

**75. Uploading an HR document**

![Uploading an HR document](screenshots/75-app-upload-document.png)

**76. Documents list (HR doc + demo files)**

![Documents list (HR doc + demo files)](screenshots/76-app-documents-list.png)

**77. S3 employees/ with 3 employee folders**

![S3 employees/ with 3 employee folders](screenshots/77-s3-employees-three-folders.png)

**78. S3 hr-document folder for new employee**

![S3 hr-document folder for new employee](screenshots/78-s3-employee-hr-document.png)


## License
MIT, see [LICENSE](LICENSE).
