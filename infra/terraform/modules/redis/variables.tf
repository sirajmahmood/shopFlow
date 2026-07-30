variable "name" {
  description = "Name of the Azure Cache for Redis instance."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the cache."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "capacity" {
  description = "Cache size. Meaning depends on family/sku - see azurerm_redis_cache docs."
  type        = number
  default     = 1
}

variable "family" {
  description = "Redis SKU family (C = Basic/Standard, P = Premium)."
  type        = string
  default     = "C"
}

variable "sku_name" {
  description = "Redis SKU name (Basic, Standard, Premium)."
  type        = string
  default     = "Standard"
}

variable "redis_version" {
  description = "Redis major version."
  type        = string
  default     = "6"
}

variable "minimum_tls_version" {
  description = "Minimum TLS version accepted by the cache."
  type        = string
  default     = "1.2"
}

variable "private_endpoint_subnet_id" {
  description = "Subnet ID (snet-privateendpoints) to deploy the Redis private endpoint into. Set to null to skip creating a private endpoint."
  type        = string
  default     = null
}

variable "private_dns_zone_ids" {
  description = "IDs of the privatelink.redis.cache.windows.net Private DNS Zone(s) to link the private endpoint's DNS zone group to."
  type        = list(string)
  default     = []
}

variable "key_vault_id" {
  description = "Key Vault resource ID in which to store the generated primary access key. Azure Cache for Redis (Basic/Standard/Premium) does not support Entra ID data-plane auth, so the access key remains the credential app services use, sourced from Key Vault rather than app config. If you move to Redis Enterprise, prefer Entra ID authentication instead and drop this secret entirely."
  type        = string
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
