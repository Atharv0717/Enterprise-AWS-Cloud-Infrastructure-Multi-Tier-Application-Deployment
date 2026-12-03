# Implementation guide

Screenshot numbers refer to `screenshots/NN-*.png`.

## 1. Network (01-08, 40)
1. VPC `Enterprise-WebApp-VPC`, 10.0.0.0/16.
2. Subnets:

| Tier | Subnet | CIDR | Availability Zone |
|---|---|---|---|
| Public | Public-Subnet-A | 10.0.1.0/24 | ap-south-1a |
| Public | Public-Subnet-B | 10.0.2.0/24 | ap-south-1b |
| Application | Private-App-Subnet-A | 10.0.11.0/24 | ap-south-1a |
| Application | Private-App-Subnet-B | 10.0.12.0/24 | ap-south-1b |
| Database | Private-DB-Subnet-A | 10.0.21.0/24 | ap-south-1a |
| Database | Private-DB-Subnet-B | 10.0.22.0/24 | ap-south-1b |

3. Internet Gateway `Enterprise-IGW` attached to the VPC.
4. NAT Gateway `Enterprise-NAT-A` in Public-Subnet-A with an Elastic IP.
5. `Enterprise-Public-RT`: 0.0.0.0/0 to IGW, associated with both public subnets.
6. `Enterprise-Private-RT`: 0.0.0.0/0 to NAT, associated with the private app subnets.

## 2. Security groups (09-13)
| SG | Inbound |
|---|---|
| ALB-SG | 80, 443 from 0.0.0.0/0 |
| Bastion-SG | 22 from one trusted /32 |
| App-EC2-SG | 8080 from ALB-SG, 22 from Bastion-SG |
| RDS-MySQL-SG | 3306 from App-EC2-SG |
| EFS-SG | 2049 (NFS) from App-EC2-SG |

## 3. EC2 (14-17, 26)
| Role | Name | Subnet | Instance type | S3 IAM role attached? |
|---|---|---|---|---|
| Bastion | Enterprise-Bastion | Public-Subnet-A | t3.micro | No |
| Application 1 | Enterprise-App-01 | Private-App-Subnet-A | t3.small | Yes |
| Application 2 | Enterprise-App-02 | Private-App-Subnet-B | t3.small | Yes |

Amazon Linux 2023, IMDSv2 required, app servers have no public IP.
- Copy the key to the Bastion with `scp`, then SSH Bastion to private servers.

## 4. S3 and IAM (18-25)
- Bucket `company-vault-2026`, versioning enabled.
- Role `CompanyVault-EC2-S3-Role` with the inline policy from `iam-policies/`; attach to both app servers (not to the Bastion).

## 5. Deploy the application (27-30, 33-34, 42, 58)
The source is in `app/` (same as `company_vault_final`). Upload it to `s3://company-vault-2026/Company_vault/company_vault_final/`; the servers pull it with their IAM role.
```bash
aws s3 cp app/ s3://company-vault-2026/Company_vault/company_vault_final/ --recursive
```
Then on each app server:
```bash
./scripts/01-pull-app-and-install.sh      # aws s3 cp ... --recursive, Java 17, Maven, MariaDB client, mvn package
./scripts/02-rds-import-and-run.sh        # schema import, mvn spring-boot:run (port 8080)
```

## 6. Load balancing and Auto Scaling (31-32, 35-39)
- Target group `CompanyVault-TG`: HTTP 8080, targets App-01 and App-02.
- ALB `CompanyVault-ALB`: internet-facing, public subnets A/B, ALB-SG, listener HTTP:80 to the target group.
- Launch template `CompanyVault-Launch-Template` (t3.small, key pair, App-EC2-SG).
- ASG `CompanyVault-ASG`: min 2, max 4, target tracking average CPU 60, warm-up 300 s.

## 7. Database (41-43, 74)
- DB subnet group `companyvault-db-subnet-group` (Private-DB-A/B).
- RDS MySQL `database-1`, db.t3.micro, RDS-MySQL-SG.
- Import `database/company_vault_schema.sql`; verify tables `employees` and `stored_documents`.

## 8. EBS and EFS (44-50)
```bash
./scripts/03-ebs-mount.sh      # xfs, /data/companyvault, fstab
./scripts/04-efs-mount.sh      # amazon-efs-utils, mount -t efs -o tls
```

## 9. Monitoring and audit (51-55, 59-62, 65-66, 68)
See [monitoring-extension.md](monitoring-extension.md). CloudTrail `CompanyVault-Trail` (multi-region, log validation) writes to `company-vault-cloudtrail-2026`.

## Verify CloudTrail events
1. Open **CloudTrail > Event history**.
2. Select the last 90 days or an appropriate time range.
3. Filter by event source (e.g. `s3.amazonaws.com`) or event name (e.g. `PutObject`, `RunInstances`).
4. Trail `CompanyVault-Trail` also delivers logs to S3 bucket `company-vault-cloudtrail-2026` (screens 62, 65, 66).

## 10. Application test (56-57, 63-64, 67-78)
Open the ALB DNS name, sign in as admin, add an employee, upload documents; verify objects under `employees/<email>/` in S3 and rows in MySQL.
