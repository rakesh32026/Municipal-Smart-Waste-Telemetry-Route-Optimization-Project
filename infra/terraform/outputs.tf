output "instance_id" {
  description = "EC2 Instance ID"
  value       = aws_instance.ecoclean.id
}

output "public_ip" {
  description = "Public IPv4 address of EcoClean host"
  value       = aws_instance.ecoclean.public_ip
}

output "dashboard_url" {
  description = "Public Web Dashboard URL (Nginx + API Gateway reverse proxy)"
  value       = "http://${aws_instance.ecoclean.public_ip}"
}

output "api_gateway_url" {
  description = "Direct Spring Cloud API Gateway URL"
  value       = "http://${aws_instance.ecoclean.public_ip}:8080"
}

output "eureka_url" {
  description = "Netflix Eureka Service Registry UI URL"
  value       = "http://${aws_instance.ecoclean.public_ip}:8761"
}
