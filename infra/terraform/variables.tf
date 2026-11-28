variable "aws_region" {
  description = "AWS region to deploy EcoClean infrastructure"
  type        = string
  default     = "ap-south-1"
}

variable "project_name" {
  description = "Resource name prefix"
  type        = string
  default     = "ecoclean-smart-waste"
}

variable "instance_type" {
  description = "EC2 instance type for running 6 Spring Boot microservices + PostgreSQL + Nginx"
  type        = string
  default     = "m7i-flex.large"
}

variable "repo_url" {
  description = "GitHub repository URL cloned on EC2 bootstrap"
  type        = string
  default     = "https://github.com/rakesh32026/SOA-Project.git"
}

variable "repo_branch" {
  description = "Git branch to deploy"
  type        = string
  default     = "main"
}

variable "key_name" {
  description = "Optional existing EC2 Key Pair name for SSH access"
  type        = string
  default     = ""
}

variable "allowed_ssh_cidr" {
  description = "CIDR block allowed for SSH (port 22)"
  type        = string
  default     = "0.0.0.0/0"
}

variable "postgres_password" {
  description = "PostgreSQL password configured in Docker Compose .env"
  type        = string
  sensitive   = true
  default     = "123456"
}

variable "jwt_secret" {
  description = "HMAC-SHA256 JWT signing secret (>= 256 bits)"
  type        = string
  sensitive   = true
  default     = "EcoCleanSecretKeyForJWTAuthentication2026VerySecureWithMinimum256BitsLengthForHMACSHA256"
}
