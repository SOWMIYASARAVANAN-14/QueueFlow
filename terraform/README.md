# QueueFlow AWS Deployment Guide (Terraform — `ap-south-1`)

This folder provisions QueueFlow cloud infrastructure using Terraform:

- **VPC** with 1 public subnet (EC2) and 2 private subnets (RDS)
- **EC2 (`t3.small`)** running Docker & Docker Compose behind **Nginx (HTTPS-ready)**
- **AWS RDS PostgreSQL 16** (encrypted, private subnets only, 7-day automated backups)
- **Amazon S3** bucket (private, versioned, AES-256 encrypted) for optional file storage
- **IAM Role & Instance Profile** with least-privilege CloudWatch Logs + S3 access
- **CloudWatch Log Group** and high-CPU alarm

> **Cost Notice:** Do **not** run `terraform apply` unless you intend to incur AWS charges for EC2, RDS, EIP, and EBS storage.

## Prerequisites

1. AWS CLI configured with appropriate IAM credentials (`aws configure`)
2. Terraform >= 1.6 installed
3. An existing EC2 key pair in `ap-south-1`
4. Your public IP CIDR (`https://checkip.amazonaws.com`) for restricted SSH access

## Provision Infrastructure

```bash
cd terraform
cp terraform.tfvars.example terraform.tfvars
# Edit terraform.tfvars with your key pair name, IP CIDR, and a strong DB password

terraform init
terraform plan
terraform apply
```

Note the outputs: `ec2_public_ip`, `rds_endpoint`, `s3_uploads_bucket`, and `cloudwatch_log_group`.

## Deploy Application on EC2

1. SSH into the EC2 host using the `ssh_command` output.
2. Clone your repository into `/opt/queueflow`.
3. Create `/opt/queueflow/.env` with:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `SPRING_DATASOURCE_URL=jdbc:postgresql://<rds_endpoint>:5432/queueflow_db`
   - `SPRING_DATASOURCE_USERNAME=queueflow_admin`
   - `SPRING_DATASOURCE_PASSWORD=<your_rds_password>`
   - `JWT_SECRET=<random 64-char secret>`
   - `ADMIN_BOOTSTRAP_ENABLED=true`, `ADMIN_BOOTSTRAP_EMAIL=...`, `ADMIN_BOOTSTRAP_PASSWORD=...` (disable after first boot!)
   - `AWS_S3_ENABLED=true`, `AWS_S3_BUCKET=<s3_uploads_bucket>`
4. Copy `terraform/nginx/queueflow.conf` to `/etc/nginx/conf.d/queueflow.conf`, update your domain name, run Certbot for TLS, and reload Nginx.
5. Start the stack (against RDS, omitting the local Postgres container or running `redis backend frontend`):

```bash
docker compose up --build -d redis backend frontend
```

## Tear Down / Destroy Resources

When you no longer need the cloud environment (to stop billing):

```bash
cd terraform
terraform destroy
```

Note: In `environment = "prod"`, RDS `deletion_protection` is enabled to prevent accidental data loss. Disable it in the AWS console or via `environment = "dev"` before running `terraform destroy`.
