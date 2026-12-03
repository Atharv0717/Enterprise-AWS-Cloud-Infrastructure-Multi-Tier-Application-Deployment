#!/bin/bash
# Attach the EBS volume to App-01 in the console first (/dev/sdb shows up as /dev/nvme1n1).
set -e
lsblk
sudo mkfs -t xfs /dev/nvme1n1
sudo mkdir -p /data/companyvault
sudo mount /dev/nvme1n1 /data/companyvault
df -h
sudo touch /data/companyvault/ebs-test.txt

UUID=$(sudo blkid -s UUID -o value /dev/nvme1n1)
echo "UUID=$UUID /data/companyvault xfs defaults,nofail 0 2" | sudo tee -a /etc/fstab
sudo mount -a   # must return no errors
