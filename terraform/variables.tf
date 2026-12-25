variable "aws_region" {
  description = "AWS region for QueueFlow resources"
  type        = string
  default     = "ap-south-1"
}

variable "environment" {
  description = "Deployment environment (dev, staging, prod)"
  type        = string
  default     = "prod"
}

variable "project_name" {
  description = "Prefix for resource naming"
  type        = string
  default     = "queueflow"
}

variable "vpc_cidr" {
  description = "CIDR block for QueueFlow VPC"
  type        = string
  default     = "10.20.0.0/16"
}

variable "ec2_instance_type" {
  description = "EC2 instance type for application host"
  type        = string
  default     = "t3.small"
}

variable "key_pair_name" {
  description = "Existing AWS EC2 key pair name for SSH administration"
  type        = string
}

variable "allowed_ssh_cidr" {
  description = "Restrict SSH access to your public IP CIDR (e.g. 203.0.113.10/32)"
  type        = string
}

variable "db_name" {
  description = "PostgreSQL database name"
  type        = string
  default     = "queueflow_db"
}

variable "db_username" {
  description = "PostgreSQL master username"
  type        = string
  default     = "queueflow_admin"
}

variable "db_password" {
  description = "PostgreSQL master password (pass via TF_VAR_db_password or tfvars, never commit!)"
  type        = string
  sensitive   = true
}

variable "db_instance_class" {
  description = "RDS instance class"
  type        = string
  default     = "db.t4g.micro"
}

variable "db_allocated_storage" {
  description = "RDS allocated storage in GB"
  type        = number
  default     = 20
}

variable "enable_multi_az" {
  description = "Enable RDS Multi-AZ for high availability"
  type        = bool
  default     = false
}

variable "log_retention_days" {
  description = "CloudWatch Logs retention in days"
  type        = number
  default     = 30
}
