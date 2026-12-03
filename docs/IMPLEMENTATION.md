# Implementation summary

Region: ap-south-1 (Mumbai). VPC `Enterprise-WebApp-VPC` 10.0.0.0/16, 2 AZs, 3 tiers (web/ALB, app, database).

Build order: VPC and subnets, IGW and NAT, route tables, security groups, EC2 (Bastion + 2 app servers), S3 + IAM role, app deploy from S3, target group + ALB, launch template + ASG, RDS, EBS + EFS, CloudWatch + SNS alarms, CloudTrail, application testing.

Application source: `../app/` (Spring Boot, Java 17, Maven; schema in `app/database/`).

Detailed steps: [implementation-guide.md](implementation-guide.md). Alerts: [monitoring-extension.md](monitoring-extension.md). Problems: [troubleshooting.md](troubleshooting.md).
