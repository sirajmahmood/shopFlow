output "resource_group_name" {
  description = "Name of the ShopFlow dev resource group."
  value       = module.resource_group.name
}

output "acr_login_server" {
  description = "Login server hostname of the shared Azure Container Registry."
  value       = module.acr.login_server
}

output "aca_environment_id" {
  description = "Resource ID of the Container Apps Environment."
  value       = module.aca_environment.id
}

output "postgres_fqdn" {
  description = "FQDN of the PostgreSQL Flexible Server (private, VNet-only)."
  value       = module.postgresql.fqdn
}

output "redis_hostname" {
  description = "Hostname of the Azure Cache for Redis instance (private, VNet-only)."
  value       = module.redis.hostname
}

output "storage_account_name" {
  description = "Name of the ShopFlow storage account (product-images container)."
  value       = module.storage.name
}

output "apim_gateway_url" {
  description = "APIM gateway URL (Internal VNet mode - reachable only from inside the VNet, i.e. from App Gateway)."
  value       = module.apim.gateway_url
}

output "app_gateway_public_ip" {
  description = "Public IP address of the Application Gateway - the single public entry point into ShopFlow."
  value       = module.app_gateway.public_ip_address
}

output "app_gateway_public_fqdn" {
  description = "Public FQDN of the Application Gateway, if a DNS label is configured on its public IP."
  value       = module.app_gateway.public_fqdn
}

output "container_app_fqdns" {
  description = "Internal FQDNs of each ShopFlow Container App, keyed by service name."
  value       = { for k, v in module.aca_app : k => v.fqdn }
}
