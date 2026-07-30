output "id" {
  description = "Resource ID of the Container App."
  value       = azurerm_container_app.this.id
}

output "name" {
  description = "Name of the Container App."
  value       = azurerm_container_app.this.name
}

output "fqdn" {
  description = "Internal FQDN of the Container App's latest revision (used as an APIM backend target)."
  value       = azurerm_container_app.this.latest_revision_fqdn
}

output "identity_principal_id" {
  description = "Principal (object) ID of the app's user-assigned managed identity - use this to grant additional RBAC roles (e.g. Postgres AAD role, Storage Blob Data Contributor)."
  value       = azurerm_user_assigned_identity.this.principal_id
}

output "identity_id" {
  description = "Resource ID of the app's user-assigned managed identity."
  value       = azurerm_user_assigned_identity.this.id
}

output "identity_client_id" {
  description = "Client ID of the app's user-assigned managed identity (used by app SDKs, e.g. Spring Cloud Azure, for DefaultAzureCredential)."
  value       = azurerm_user_assigned_identity.this.client_id
}
