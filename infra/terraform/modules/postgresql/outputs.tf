output "id" {
  description = "Resource ID of the PostgreSQL Flexible Server."
  value       = azurerm_postgresql_flexible_server.this.id
}

output "name" {
  description = "Name of the PostgreSQL Flexible Server."
  value       = azurerm_postgresql_flexible_server.this.name
}

output "fqdn" {
  description = "Fully qualified domain name of the server (private, resolvable only from within the VNet)."
  value       = azurerm_postgresql_flexible_server.this.fqdn
}

output "admin_username" {
  description = "Administrator (password-auth) login name."
  value       = var.admin_username
}

output "admin_password_secret_name" {
  description = "Name of the Key Vault secret holding the generated administrator password."
  value       = azurerm_key_vault_secret.admin_password.name
}

output "admin_password_secret_versionless_id" {
  description = "Versionless Key Vault secret ID for the administrator password - use this for azurerm_container_app secret.key_vault_secret_id references. NOTE: this is a break-glass/shared credential; prefer migrating individual services to least-privilege Azure AD Postgres roles (see README) rather than fanning this out to every app."
  value       = azurerm_key_vault_secret.admin_password.versionless_id
}

output "database_names" {
  description = "Names of the databases created on this server."
  value       = [for db in azurerm_postgresql_flexible_server_database.this : db.name]
}

output "private_dns_zone_id" {
  description = "Resource ID of the PostgreSQL private DNS zone."
  value       = azurerm_private_dns_zone.postgres.id
}
