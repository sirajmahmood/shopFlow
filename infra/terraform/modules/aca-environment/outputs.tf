output "id" {
  description = "Resource ID of the Container Apps Environment."
  value       = azurerm_container_app_environment.this.id
}

output "name" {
  description = "Name of the Container Apps Environment."
  value       = azurerm_container_app_environment.this.name
}

output "default_domain" {
  description = "Default (internal) DNS suffix for Container Apps in this environment."
  value       = azurerm_container_app_environment.this.default_domain
}

output "static_ip_address" {
  description = "Internal static IP address of the environment's load balancer."
  value       = azurerm_container_app_environment.this.static_ip_address
}
