output "id" {
  description = "Resource ID of the Redis cache."
  value       = azurerm_redis_cache.this.id
}

output "name" {
  description = "Name of the Redis cache."
  value       = azurerm_redis_cache.this.name
}

output "hostname" {
  description = "Hostname of the Redis cache (private, resolvable only from within the VNet)."
  value       = azurerm_redis_cache.this.hostname
}

output "ssl_port" {
  description = "SSL port for Redis connections."
  value       = azurerm_redis_cache.this.ssl_port
}

output "primary_access_key_secret_name" {
  description = "Name of the Key Vault secret holding the primary access key."
  value       = azurerm_key_vault_secret.primary_access_key.name
}

output "primary_access_key_secret_versionless_id" {
  description = "Versionless Key Vault secret ID for the primary access key - use this for azurerm_container_app secret.key_vault_secret_id references so rotation doesn't require a Terraform apply."
  value       = azurerm_key_vault_secret.primary_access_key.versionless_id
}
