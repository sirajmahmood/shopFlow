output "id" {
  description = "Resource ID of the API Management instance."
  value       = azurerm_api_management.this.id
}

output "name" {
  description = "Name of the API Management instance."
  value       = azurerm_api_management.this.name
}

output "gateway_url" {
  description = "Gateway URL clients (App Gateway) send requests to."
  value       = azurerm_api_management.this.gateway_url
}

output "private_ip_addresses" {
  description = "Private IP address(es) of the APIM instance inside snet-apim (Internal VNet mode)."
  value       = azurerm_api_management.this.private_ip_addresses
}

output "identity_principal_id" {
  description = "Principal ID of APIM's system-assigned managed identity."
  value       = azurerm_api_management.this.identity[0].principal_id
}
