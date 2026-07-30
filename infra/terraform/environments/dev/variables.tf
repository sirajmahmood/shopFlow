variable "subscription_id" {
  description = "Azure subscription ID to deploy into."
  type        = string
}

variable "tenant_id" {
  description = "Azure AD tenant ID (used by Key Vault RBAC and the PostgreSQL Azure AD administrator)."
  type        = string
}

variable "location" {
  description = "Azure region for all resources."
  type        = string
  default     = "eastus2"
}

# --- Networking --------------------------------------------------------
variable "vnet_address_space" {
  description = "Address space of the ShopFlow VNet."
  type        = list(string)
  default     = ["10.20.0.0/16"]
}

variable "appgw_allowed_source_address_prefix" {
  description = "Source address prefix allowed to reach the Application Gateway on 80/443. Defaults to the public Internet."
  type        = string
  default     = "Internet"
}

# --- Key Vault -----------------------------------------------------------
variable "key_vault_allowed_ip_ranges" {
  description = "Optional CIDR ranges allowed through the Key Vault firewall in addition to the private endpoint (e.g. a break-glass admin IP). Leave empty for a fully private vault."
  type        = list(string)
  default     = []
}

# --- PostgreSQL ----------------------------------------------------------
variable "postgres_aad_admin_object_id" {
  description = "Object ID of the Azure AD user/group/service principal to configure as the PostgreSQL Azure AD administrator."
  type        = string
}

variable "postgres_aad_admin_principal_name" {
  description = "Display name (UPN or group name) of the PostgreSQL Azure AD administrator."
  type        = string
}

variable "postgres_aad_admin_principal_type" {
  description = "Principal type of the PostgreSQL Azure AD administrator: User, Group, or ServicePrincipal."
  type        = string
  default     = "User"
}

variable "postgres_sku_name" {
  description = "PostgreSQL Flexible Server compute SKU."
  type        = string
  default     = "GP_Standard_D2s_v3"
}

variable "postgres_storage_mb" {
  description = "PostgreSQL Flexible Server provisioned storage in MB."
  type        = number
  default     = 32768
}

variable "postgres_ha_enabled" {
  description = "Whether to enable Zone-Redundant HA on PostgreSQL. Usually left off in dev to save cost."
  type        = bool
  default     = false
}

variable "postgres_ha_standby_zone" {
  description = "Availability zone for the HA standby, if postgres_ha_enabled = true."
  type        = string
  default     = null
}

variable "postgres_backup_retention_days" {
  description = "PostgreSQL automated backup retention window in days."
  type        = number
  default     = 7
}

variable "postgres_geo_redundant_backup_enabled" {
  description = "Whether PostgreSQL backups are geo-redundant."
  type        = bool
  default     = false
}

# --- Redis -----------------------------------------------------------------
variable "redis_sku_name" {
  description = "Azure Cache for Redis SKU."
  type        = string
  default     = "Standard"
}

variable "redis_family" {
  description = "Azure Cache for Redis SKU family (C or P)."
  type        = string
  default     = "C"
}

variable "redis_capacity" {
  description = "Azure Cache for Redis capacity."
  type        = number
  default     = 1
}

# --- ACR -------------------------------------------------------------------
variable "acr_sku" {
  description = "Azure Container Registry SKU. Premium is required for private endpoints / geo-replication."
  type        = string
  default     = "Premium"
}

variable "acr_georeplications" {
  description = "Optional additional regions to geo-replicate the registry to."
  type = list(object({
    location                = string
    zone_redundancy_enabled = optional(bool, true)
  }))
  default = []
}

# --- Container Apps --------------------------------------------------------
variable "image_tags" {
  description = "Container image tag to deploy for each ShopFlow service, keyed by service name. Populated by the CI/CD pipeline in practice."
  type        = map(string)
  default = {
    catalog-service = "latest"
    cart-service     = "latest"
    order-service    = "latest"
    user-service     = "latest"
    shopflow-web     = "latest"
  }
}

variable "service_sizing" {
  description = "Per-service Container App compute sizing and scale limits."
  type = map(object({
    cpu           = number
    memory         = string
    min_replicas   = number
    max_replicas   = number
  }))
  default = {
    catalog-service = { cpu = 0.5, memory = "1Gi", min_replicas = 1, max_replicas = 3 }
    cart-service     = { cpu = 0.5, memory = "1Gi", min_replicas = 1, max_replicas = 3 }
    order-service    = { cpu = 0.5, memory = "1Gi", min_replicas = 1, max_replicas = 3 }
    user-service     = { cpu = 0.5, memory = "1Gi", min_replicas = 1, max_replicas = 3 }
    shopflow-web     = { cpu = 0.25, memory = "0.5Gi", min_replicas = 1, max_replicas = 3 }
  }
}

# --- APIM --------------------------------------------------------------
variable "apim_publisher_name" {
  description = "Publisher name shown on the APIM developer portal."
  type        = string
  default     = "ShopFlow"
}

variable "apim_publisher_email" {
  description = "Publisher email for APIM."
  type        = string
}

variable "apim_sku_name" {
  description = "APIM SKU + capacity, e.g. 'Developer_1' for dev/test (no SLA) or 'Premium_1' for prod."
  type        = string
  default     = "Developer_1"
}

# --- Application Gateway ----------------------------------------------
variable "app_gateway_waf_mode" {
  description = "WAF policy mode: Detection or Prevention."
  type        = string
  default     = "Prevention"
}

variable "ssl_certificate_key_vault_secret_id" {
  description = "Key Vault secret ID of a PFX certificate for the App Gateway HTTPS listener. TODO: populate once a real cert is issued/imported; see modules/app-gateway for the dev-only inline PFX fallback."
  type        = string
  default     = null
}

variable "ssl_certificate_data" {
  description = "TODO/dev-only fallback: base64-encoded PFX bundle for the App Gateway HTTPS listener."
  type        = string
  default     = null
  sensitive   = true
}

variable "ssl_certificate_password" {
  description = "TODO/dev-only fallback: password for ssl_certificate_data."
  type        = string
  default     = null
  sensitive   = true
}
