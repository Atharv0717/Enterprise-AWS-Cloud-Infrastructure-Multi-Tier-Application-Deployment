#!/usr/bin/env bash
set -euo pipefail
: "${APP_S3_BUCKET:?Set APP_S3_BUCKET to your private bucket name}"
aws s3 cp uploads/ "s3://${APP_S3_BUCKET}/" --recursive --exclude "*" --include "demo-*.txt"
echo "Uploaded demo placeholder files to s3://${APP_S3_BUCKET}/"
