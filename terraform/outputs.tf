output "ec2_public_ip" {
  description = "Elastic IP of the QueueFlow EC2 host"
  value       = aws_eip.app.public_ip
}

output "rds_endpoint" {
  description = "Private RDS PostgreSQL endpoint (accessible from EC2 inside VPC only)"
  value       = aws_db_instance.postgres.endpoint
}

output "s3_uploads_bucket" {
  description = "S3 bucket name for optional file uploads"
  value       = aws_s3_bucket.uploads.id
}

output "cloudwatch_log_group" {
  description = "CloudWatch log group for QueueFlow logs"
  value       = aws_cloudwatch_log_group.app.name
}

output "ssh_command" {
  description = "SSH command to connect to the EC2 host"
  value       = "ssh -i /path/to/${var.key_pair_name}.pem ec2-user@${aws_eip.app.public_ip}"
}
