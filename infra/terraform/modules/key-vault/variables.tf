variable "name" {
  description = "Name of the Key Vault. Must be globally unique."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the Key Vault."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "tenant_id" {
  description = "Azure AD tenant ID that the vault trusts for RBAC-based authorization."
  type        = string
}

variable "sku_name" {
  description = "Key Vault SKU (standard or premium)."
  type        = string
  default     = "standard"
}

variable "purge_protection_enabled" {
  description = "Whether purge protection is enabled. Recommended true for anything beyond throwaway sandboxes."
  type        = bool
  default     = true
}

variable "soft_delete_retention_days" {
  description = "Soft delete retention window in days (7-90)."
  type        = number
  default     = 90
}

variable "network_default_action" {
  description = "Default action for the Key Vault firewall when no rule matches. Use Deny for private-networking-only vaults."
  type        = string
  default     = "Deny"
}

variable "allowed_ip_ranges" {
  description = "Optional CIDR ranges allowed through the Key Vault firewall (e.g. CI/CD runners, break-glass admin access). Leave empty for a fully private vault."
  type        = list(string)
  default     = []
}

variable "private_endpoint_subnet_id" {
  description = "Subnet ID (snet-privateendpoints) to deploy the Key Vault private endpoint into. Set to null to skip creating a private endpoint."
  type        = string
  default     = null
}

variable "private_dns_zone_ids" {
  description = "IDs of the privatelink.vaultcore.azure.net Private DNS Zone(s) to link the private endpoint's DNS zone group to."
  type        = list(string)
  default     = []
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
