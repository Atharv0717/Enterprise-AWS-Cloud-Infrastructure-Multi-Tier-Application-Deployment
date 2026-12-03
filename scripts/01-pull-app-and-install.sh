#!/bin/bash
# Run on each private app server (Enterprise-App-01 / 02) via the Bastion.
set -e
export APP_S3_BUCKET='company-vault-2026'
export APP_AWS_REGION='ap-south-1'

# IAM role CompanyVault-EC2-S3-Role provides credentials (no keys on disk)
aws sts get-caller-identity
aws s3 cp s3://${APP_S3_BUCKET}/Company_vault/ . --recursive

sudo dnf install -y java-17-amazon-corretto-devel maven mariadb105
cd company_vault_final
mvn clean package -DskipTests
