variable "name" {
  description = "Name of the storage account. Must be globally unique, lowercase alphanumeric, 3-24 chars."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the storage account."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "account_tier" {
  description = "Storage account performance tier."
  type        = string
  default     = "Standard"
}

variable "account_replication_type" {
  description = "Storage account replication type (LRS, ZRS, GRS, RAGRS, ...)."
  type        = string
  default     = "ZRS"
}

variable "min_tls_version" {
  description = "Minimum TLS version accepted by the storage account."
  type        = string
  default     = "TLS1_2"
}

variable "allow_shared_key_access" {
  description = "Whether shared key (account key) access is allowed. Kept false so all data-plane access goes through Azure AD RBAC (Storage Blob Data Contributor/Reader) via managed identity. NOTE: with this disabled, the Terraform run identity itself must also have an RBAC role on the account (and the azurerm provider must be configured with storage_use_azuread = true) in order to manage containers."
  type        = bool
  default     = false
}

variable "container_name" {
  description = "Name of the blob container to create for product images."
  type        = string
  default     = "product-images"
}

variable "private_endpoint_subnet_id" {
  description = "Subnet ID (snet-privateendpoints) to deploy the blob private endpoint into. Set to null to skip creating a private endpoint."
  type        = string
  default     = null
}

variable "private_dns_zone_ids" {
  description = "IDs of the privatelink.blob.core.windows.net Private DNS Zone(s) to link the private endpoint's DNS zone group to."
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
