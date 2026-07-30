output "id" {
  description = "Resource ID of the Application Gateway."
  value       = azurerm_application_gateway.this.id
}

output "name" {
  description = "Name of the Application Gateway."
  value       = azurerm_application_gateway.this.name
}

output "public_ip_address" {
  description = "Public IP address of the gateway's frontend."
  value       = azurerm_public_ip.this.ip_address
}

output "public_fqdn" {
  description = "FQDN of the gateway's public IP (if a domain name label is configured on the Public IP)."
  value       = azurerm_public_ip.this.fqdn
}

output "waf_policy_id" {
  description = "Resource ID of the WAF policy associated with the gateway."
  value       = azurerm_web_application_firewall_policy.this.id
}
