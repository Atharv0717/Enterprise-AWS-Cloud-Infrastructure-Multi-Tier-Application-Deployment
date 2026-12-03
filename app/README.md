# Company Vault — 3D Employee Management & Document Portal

Java 17 + Spring Boot + Maven application combining a 3D-style employee management dashboard, employee document vault, admin/employee sign-in, and illustrative payroll/PF calculations. Docker and Terraform are not required or included.

## Included features

- Separate admin and employee dashboards with role-protected routes.
- Admin can view/create/update/delete employee records, review all document metadata, assign document owners on upload, and delete documents.
- Employees can view only their own profile, their own documents, and their own salary/PF estimate. Employee uploads are assigned to the signed-in account by the server.
- Document upload, listing, download, and admin-only deletion; 25 MB maximum upload.
- MySQL/AWS RDS profile for persistent employee and document metadata. H2 is the local default.
- Optional private Amazon S3 storage, selected by setting `APP_S3_BUCKET`; otherwise files are stored in `uploads/`.
- Included SQL schema and fictional sample records: 15 employees and 10 document metadata rows.
- Payroll estimate shows monthly/yearly gross, assumed basic, employee PF, employer PF, and estimated take-home.

## Requirements

- JDK 17+
- Maven 3.8+
- AWS CLI only if you want to upload demo placeholder files to S3

## Demo sign-in

- Admin: `admin@company.example` / `ChangeMeAdmin!2026`
- Employee: `aarav.kulkarni@example.com` / `ChangeMeEmployee!2026`

These demo defaults are for evaluation only. Change both passwords before exposing the app. The employee username must match an email in the `employees` table. Only one employee demo account is configured by default; this starter does not provision every employee as a login account.

Configure credentials with environment variables:

```bash
export APP_ADMIN_USERNAME='admin@company.example'
export APP_ADMIN_PASSWORD='replace-with-a-strong-unique-admin-password'
export APP_EMPLOYEE_USERNAME='aarav.kulkarni@example.com'
export APP_EMPLOYEE_PASSWORD='replace-with-a-strong-unique-employee-password'
```

## Routes

- `/` or `/login`: sign-in page; successful login routes by role.
- `/admin.html`: admin employee management dashboard (ADMIN only).
- `/employee.html`: employee profile, own documents, and own payroll estimate (EMPLOYEE only).
- `/documents.html`: role-aware document portal (admin sees all; employee sees own).
- `/payroll.html`: all employee payroll estimates (ADMIN only).
- `/actuator/health`: application health endpoint.

## Build and run locally

```bash
mvn clean test
mvn clean package
mvn spring-boot:run
```

Open `http://localhost:8080/` and sign in with a demo account. The default H2 database is in-memory and resets on restart. Files are stored in `uploads/` unless S3 is configured.

## Connect to AWS RDS MySQL

1. Create a MySQL database named `emsdb` in RDS.
2. Configure the RDS security group to allow port 3306 only from the EC2 app's security group.
3. Import the SQL script from the project root:

```bash
mysql -h YOUR_RDS_ENDPOINT -P 3306 -u YOUR_DB_USER -p emsdb < database/company_vault_schema.sql
```

The SQL file contains `CREATE DATABASE` and `USE emsdb`; it can also be imported as `mysql -h YOUR_RDS_ENDPOINT -P 3306 -u YOUR_DB_USER -p < database/company_vault_schema.sql` if that database user has permission to create/use the database.

Set environment variables (do not commit credentials):

```bash
export DB_HOST='your-rds-endpoint.amazonaws.com'
export DB_PORT='3306'
export DB_NAME='emsdb'
export DB_USER='your-db-user'
export DB_PASSWORD='your-db-password'
export APP_ADMIN_PASSWORD='strong-admin-password'
export APP_EMPLOYEE_PASSWORD='strong-employee-password'
mvn clean package
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

The MySQL profile uses SSL (`sslMode=REQUIRED`). For a production deployment, configure certificate verification according to your organization's RDS trust policy.

## Optional Amazon S3 private object storage

Set a private S3 bucket and region. When `APP_S3_BUCKET` is set, the app stores uploads in S3 instead of local disk.

```bash
export APP_S3_BUCKET='your-private-company-vault-bucket'
export APP_AWS_REGION='ap-south-1'
```

Attach an EC2 instance IAM role with least-privilege `s3:PutObject`, `s3:GetObject`, and `s3:DeleteObject` access to the required bucket/prefix. Keep S3 Block Public Access enabled. Uploaded objects use SSE-S3 encryption. The app uses the AWS SDK default credential chain; prefer the EC2 IAM role over static access keys.

The SQL demo rows reference harmless placeholder files under `uploads/`. If using S3 with those demo rows, upload the matching placeholders after configuring the bucket:

```bash
bash scripts/upload-demo-files-to-s3.sh
```

## Payroll/PF estimate assumptions

The app treats `employees.salary` as annual gross salary and uses an illustrative calculation: basic pay = 40% of annual gross; employee PF = 12% of assumed basic pay; employer PF = 12% of assumed basic pay; estimated take-home = monthly gross minus employee PF. It does not calculate income tax, professional tax, statutory wage caps, allowances, bonuses, or company-specific deductions. This is not an official payroll engine and must not be used to pay employees or issue statutory payslips without implementation and review of the actual company policy by a qualified payroll professional.

## Important authentication / production limitations

This starter uses Spring Security session login with demo in-memory admin/employee accounts. Cognito User Pools, sign-up, password reset, and Cognito group/role mapping are **not yet integrated**. Real deployment should replace the demo user provider with Cognito/OIDC, provision individual employee accounts, configure HTTPS and secure cookies, rotate secrets, test role boundaries, add audit logging, validate file contents, and implement company-specific payroll rules before storing real salary, payslip, banking, or HR data.

## SQL file

The SQL script is located in both `database/company_vault_schema.sql` and `src/main/resources/db/company_vault_schema.sql`. It creates `employees` and `stored_documents`, then inserts 15 fictional employees and 10 fictional document metadata rows. Matching harmless text placeholder files are in `uploads/`.

## Supplied UI reference files

The original user-provided `index.html`, `styles.css`, and `app.js` are retained in `reference-ui/` for design reference only. The live app uses `src/main/resources/static/` and the secured Java APIs instead of those reference files.
