variable "name" {
  description = "Name of the PostgreSQL Flexible Server."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the server."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "delegated_subnet_id" {
  description = "Subnet ID delegated to Microsoft.DBforPostgreSQL/flexibleServers (snet-postgres)."
  type        = string
}

variable "vnet_id" {
  description = "VNet ID to link the PostgreSQL private DNS zone to."
  type        = string
}

variable "private_dns_zone_name" {
  description = "Name of the private DNS zone used for VNet-integrated PostgreSQL Flexible Server resolution."
  type        = string
  default     = "privatelink.postgres.database.azure.com"
}

variable "admin_username" {
  description = "PostgreSQL administrator (password-auth) login name."
  type        = string
  default     = "shopflowadmin"
}

variable "postgres_version" {
  description = "PostgreSQL major version."
  type        = string
  default     = "16"
}

variable "sku_name" {
  description = "Compute SKU, e.g. GP_Standard_D2s_v3, B_Standard_B1ms."
  type        = string
  default     = "GP_Standard_D2s_v3"
}

variable "storage_mb" {
  description = "Provisioned storage in MB."
  type        = number
  default     = 32768
}

variable "storage_tier" {
  description = "Storage performance tier. Leave null to use the default tier for the chosen storage_mb."
  type        = string
  default     = null
}

variable "zone" {
  description = "Availability zone for the primary server instance. Leave null to let Azure pick."
  type        = string
  default     = null
}

variable "ha_enabled" {
  description = "Whether to enable Zone-Redundant High Availability."
  type        = bool
  default     = false
}

variable "ha_standby_zone" {
  description = "Availability zone for the HA standby replica. Required if ha_enabled = true."
  type        = string
  default     = null
}

variable "backup_retention_days" {
  description = "Automated backup retention window in days (7-35)."
  type        = number
  default     = 7
}

variable "geo_redundant_backup_enabled" {
  description = "Whether backups are geo-redundant."
  type        = bool
  default     = false
}

variable "databases" {
  description = "Names of the databases to create on this server."
  type        = list(string)
  default     = ["catalogdb", "ordersdb", "usersdb"]
}

variable "aad_admin" {
  description = "Azure AD administrator to grant on the server, enabling Entra ID authentication alongside the generated SQL admin password. Set to null to skip (password auth only)."
  type = object({
    object_id      = string
    principal_name = string
    principal_type = string # "User", "Group", or "ServicePrincipal"
  })
  default = null
}

variable "key_vault_id" {
  description = "Key Vault resource ID in which to store the generated administrator password. The Terraform run identity must already hold the 'Key Vault Secrets Officer' RBAC role on this vault."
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
