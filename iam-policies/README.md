# IAM policies

| File | Purpose |
|---|---|
| `EC2-Trust-Policy.json` | Trust policy of role `CompanyVault-EC2-S3-Role` (EC2 can assume it) |
| `CompanyVault-S3-Access-Policy.json` | Inline policy `CompanyVault-S3-Access-Policy`: list the vault bucket, get/put/delete objects in it |

Attached to: `Enterprise-App-01` and `Enterprise-App-02` through instance profile `CompanyVault-EC2-S3-Role`. The Bastion has no IAM role. No access keys are stored on any server.

Create via CLI:
```bash
aws iam create-role --role-name CompanyVault-EC2-S3-Role --assume-role-policy-document file://EC2-Trust-Policy.json
aws iam put-role-policy --role-name CompanyVault-EC2-S3-Role --policy-name CompanyVault-S3-Access-Policy --policy-document file://CompanyVault-S3-Access-Policy.json
aws iam create-instance-profile --instance-profile-name CompanyVault-EC2-S3-Role
aws iam add-role-to-instance-profile --instance-profile-name CompanyVault-EC2-S3-Role --role-name CompanyVault-EC2-S3-Role
```
Screenshots: 20-25 in the main README.
