variable "name" {
  description = "Name of the Azure Container Registry. Must be globally unique, alphanumeric only."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the registry."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "sku" {
  description = "ACR SKU. Premium is required for private endpoints and geo-replication."
  type        = string
  default     = "Premium"
}

variable "admin_enabled" {
  description = "Whether the ACR admin account is enabled. Should stay false - use managed identities + AcrPull role assignments instead."
  type        = bool
  default     = false
}

variable "public_network_access_enabled" {
  description = "Whether the registry is reachable over the public internet. Should stay false; only the private endpoint should reach it."
  type        = bool
  default     = false
}

variable "private_endpoint_subnet_id" {
  description = "Subnet ID (snet-privateendpoints) to deploy the ACR private endpoint into. Set to null to skip creating a private endpoint."
  type        = string
  default     = null
}

variable "private_dns_zone_ids" {
  description = "IDs of the privatelink.azurecr.io Private DNS Zone(s) to link the private endpoint's DNS zone group to."
  type        = list(string)
  default     = []
}

variable "georeplications" {
  description = "Optional list of additional regions to geo-replicate the registry to (Premium SKU only)."
  type = list(object({
    location                = string
    zone_redundancy_enabled = optional(bool, true)
    tags                     = optional(map(string), {})
  }))
  default = []
}

variable "log_analytics_workspace_id" {
  description = "Log Analytics workspace resource ID for diagnostic settings. Set to null to skip."
  type        = string
  default     = null
}

variable "tags" {
  description = "Tags applied to all resources."
  type        = map(string)
  default     = {}
}
