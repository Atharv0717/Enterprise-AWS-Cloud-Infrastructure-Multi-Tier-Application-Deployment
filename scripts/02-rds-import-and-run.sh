#!/bin/bash
# Import schema into RDS and start the app. Fill the placeholders; never commit real passwords.
set -e
export DB_HOST='<rds-endpoint>.ap-south-1.rds.amazonaws.com'
export DB_PORT='3306'
export DB_NAME='emsdb'
export DB_USER='admin'
export DB_PASSWORD='<set-me>'
export APP_ADMIN_USERNAME='<admin-email>'
export APP_ADMIN_PASSWORD='<set-me>'
export APP_S3_BUCKET='company-vault-2026'
export APP_AWS_REGION='ap-south-1'

mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" -e "CREATE DATABASE IF NOT EXISTS emsdb;"
mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASSWORD" emsdb < database/company_vault_schema.sql
mysql -h "$DB_HOST" -u "$DB_USER" -p"$DB_PASSWORD" emsdb -e "show tables;"

mvn spring-boot:run     # listens on :8080 (ALB target group port)
