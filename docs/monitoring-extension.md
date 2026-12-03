# Monitoring extension: CloudWatch + SNS email alerts

Both alarms notify your email through Amazon SNS.

| Alarm | Metric | Condition | SNS topic |
|---|---|---|---|
| High CPU | `EC2` > Per-Instance Metrics > `CPUUtilization` (application EC2) | > 60, 1 datapoint in 5 min | `CompanyVault-High-CPU-Alarm` |
| Unhealthy targets | `ApplicationELB` > `UnHealthyHostCount` (target group + load balancer) | > 0, 1 datapoint in 1 min | `CompanyVault-ALB-Unhealthy-Target-Alarm` |

Flow: CloudWatch alarm -> SNS topic -> email subscription -> your inbox.

## Create a high CPU alarm (console)
1. CloudWatch > Alarms > Create alarm > **Select metric**.
2. EC2 > **Per-Instance Metrics** > your application EC2's `CPUUtilization` (screens 51, 62).
3. Statistic Average, period 5 minutes, threshold **greater than 60**, 1 of 1 datapoints.
4. Notification: create SNS topic `CompanyVault-High-CPU-Alarm`, enter your email, create the alarm.
5. Open the AWS email and click **Confirm subscription** (screens 52-54).

## Create an ALB target health alarm (console)
1. CloudWatch > Metrics > **ApplicationELB**.
2. Choose the target group and load balancer combination, metric `UnHealthyHostCount` (screen 59).
3. Statistic Maximum, period 1 minute, threshold **greater than 0**.
4. Notification: SNS topic `CompanyVault-ALB-Unhealthy-Target-Alarm` with your email; confirm the subscription (screens 60-61).

## Same thing with the CLI
```bash
ALERT_EMAIL=you@example.com ./scripts/05-sns-cloudwatch-alarms.sh
```
Evidence of alarms firing: 55, 59, 68.

Test without load:
```bash
aws cloudwatch set-alarm-state --alarm-name CompanyVault-App-01-High-CPU-60 --state-value ALARM --state-reason test
```

## Verify CloudTrail events
1. Open **CloudTrail > Event history**.
2. Select the last 90 days or an appropriate time range.
3. Filter by event source (e.g. `s3.amazonaws.com`) or event name (e.g. `PutObject`, `RunInstances`).
4. Trail `CompanyVault-Trail` also delivers logs to S3 bucket `company-vault-cloudtrail-2026` (screens 62, 65, 66).
