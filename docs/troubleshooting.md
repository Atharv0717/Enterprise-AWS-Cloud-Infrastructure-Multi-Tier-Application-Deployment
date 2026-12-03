# Troubleshooting scenarios

**1. EC2 instance not reachable**
Check: instance running and 2/2 status checks; Security Group allows SSH (22) from your IP or Bastion-SG; subnet route table; correct key (`chmod 400 key.pem`); public IP exists for Bastion. `ssh -i key.pem -v ec2-user@<ip>`.

**2. ALB target unhealthy**
Check: app running on 8080 (`curl localhost:8080`); App-EC2-SG allows 8080 from ALB-SG; target group port/health-check path match the app; ALB subnets contain the targets' AZs. Alarm: UnHealthyHostCount.

**3. Private EC2 cannot reach the internet**
Check: Private RT has `0.0.0.0/0 -> NAT Gateway`; NAT sits in a public subnet whose RT routes to the IGW; NAT has an Elastic IP; SG/NACL outbound open. Test: `curl -I https://aws.amazon.com`.

**4. Application cannot connect to RDS**
Check: RDS-MySQL-SG allows 3306 from App-EC2-SG; RDS is in the DB subnet group in the same VPC; endpoint/user/password env vars; `mysql -h <endpoint> -u admin -p`.

**5. Auto Scaling not launching instances**
Check: desired/max capacity; launch template AMI, key pair, SG valid; subnets have free IPs; service quotas; Activity tab in the ASG for the error message; health-check grace period.

**6. EFS not mounting**
Check: `amazon-efs-utils` installed; mount targets Available in the instance's AZ; **mount-target security group allows NFS 2049 from App-EC2-SG** (EFS-SG); `sudo mount -t efs -o tls fs-xxxx:/ /mnt/companyvault-efs`.
Note: the mount-target screenshot (49) lists the VPC *default* security group; confirm EFS-SG is attached if mounts time out.
