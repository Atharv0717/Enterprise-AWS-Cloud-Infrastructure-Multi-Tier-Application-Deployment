#!/bin/bash
set -e
EFS_ID="${EFS_ID:-fs-02eb7d39c26ca3579}"
sudo dnf install -y amazon-efs-utils
sudo mkdir -p /mnt/companyvault-efs
sudo mount -t efs -o tls ${EFS_ID}:/ /mnt/companyvault-efs
df -h | grep efs
