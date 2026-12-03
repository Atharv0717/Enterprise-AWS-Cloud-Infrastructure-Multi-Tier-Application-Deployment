#!/bin/bash
# SNS email + CloudWatch alarms: CPUUtilization and ALB UnHealthyHostCount.
# Usage: ALERT_EMAIL=you@example.com ./05-sns-cloudwatch-alarms.sh
set -e
REGION=ap-south-1
ALERT_EMAIL="${ALERT_EMAIL:?set ALERT_EMAIL}"
ALB_NAME=CompanyVault-ALB
TG_NAME=CompanyVault-TG

# --- SNS topics + email subscriptions (confirm via the email AWS sends) ---
CPU_TOPIC=$(aws sns create-topic --name CompanyVault-High-CPU-Alarm --region $REGION --query TopicArn --output text)
ALB_TOPIC=$(aws sns create-topic --name CompanyVault-ALB-Unhealthy-Target-Alarm --region $REGION --query TopicArn --output text)
aws sns subscribe --topic-arn "$CPU_TOPIC" --protocol email --notification-endpoint "$ALERT_EMAIL" --region $REGION
aws sns subscribe --topic-arn "$ALB_TOPIC" --protocol email --notification-endpoint "$ALERT_EMAIL" --region $REGION

# --- Look up ALB / TG dimension values ---
ALB_DIM=$(aws elbv2 describe-load-balancers --names $ALB_NAME --region $REGION \
  --query 'LoadBalancers[0].LoadBalancerArn' --output text | sed 's/.*:loadbalancer\///')
TG_DIM=$(aws elbv2 describe-target-groups --names $TG_NAME --region $REGION \
  --query 'TargetGroups[0].TargetGroupArn' --output text | sed 's/.*://')

# --- Alarm 1: per-instance CPUUtilization > 60 (1 datapoint, 5 min) for each app server ---
for N in Enterprise-App-01 Enterprise-App-02; do
  IID=$(aws ec2 describe-instances --region $REGION \
    --filters "Name=tag:Name,Values=$N" "Name=instance-state-name,Values=running" \
    --query 'Reservations[0].Instances[0].InstanceId' --output text)
  aws cloudwatch put-metric-alarm --region $REGION \
    --alarm-name "CompanyVault-${N#Enterprise-}-High-CPU-60" \
    --namespace AWS/EC2 --metric-name CPUUtilization \
    --dimensions Name=InstanceId,Value=$IID \
    --statistic Average --period 300 --evaluation-periods 1 --datapoints-to-alarm 1 \
    --threshold 60 --comparison-operator GreaterThanThreshold \
    --alarm-actions "$CPU_TOPIC" --ok-actions "$CPU_TOPIC"
done

# --- Alarm 2: ALB UnHealthyHostCount > 0 (1 datapoint, 1 min) ---
aws cloudwatch put-metric-alarm --region $REGION \
  --alarm-name "CompanyVault-ALB-Unhealthy-Target-Alarm" \
  --namespace AWS/ApplicationELB --metric-name UnHealthyHostCount \
  --dimensions Name=LoadBalancer,Value=$ALB_DIM Name=TargetGroup,Value=$TG_DIM \
  --statistic Maximum --period 60 --evaluation-periods 1 --datapoints-to-alarm 1 \
  --threshold 0 --comparison-operator GreaterThanThreshold \
  --treat-missing-data notBreaching \
  --alarm-actions "$ALB_TOPIC" --ok-actions "$ALB_TOPIC"

echo "Now open your inbox and click 'Confirm subscription' in BOTH AWS emails."
# Test: aws cloudwatch set-alarm-state --alarm-name CompanyVault-App-01-High-CPU-60 --state-value ALARM --state-reason test
