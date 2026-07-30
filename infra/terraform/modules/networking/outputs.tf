output "vnet_id" {
  description = "Resource ID of the virtual network."
  value       = azurerm_virtual_network.this.id
}

output "vnet_name" {
  description = "Name of the virtual network."
  value       = azurerm_virtual_network.this.name
}

output "subnet_ids" {
  description = "Map of subnet key (appgw, apim, aca, postgres, privateendpoints) to subnet resource ID."
  value       = { for k, v in azurerm_subnet.this : k => v.id }
}

output "subnet_appgw_id" {
  description = "Resource ID of snet-appgw."
  value       = azurerm_subnet.this["appgw"].id
}

output "subnet_apim_id" {
  description = "Resource ID of snet-apim."
  value       = azurerm_subnet.this["apim"].id
}

output "subnet_aca_id" {
  description = "Resource ID of snet-aca."
  value       = azurerm_subnet.this["aca"].id
}

output "subnet_postgres_id" {
  description = "Resource ID of snet-postgres."
  value       = azurerm_subnet.this["postgres"].id
}

output "subnet_privateendpoints_id" {
  description = "Resource ID of snet-privateendpoints."
  value       = azurerm_subnet.this["privateendpoints"].id
}

output "nsg_ids" {
  description = "Map of subnet key to network security group resource ID."
  value       = local.nsg_ids
}
