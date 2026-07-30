variable "name" {
  description = "Name of the Application Gateway."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the gateway."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "subnet_id" {
  description = "Subnet ID (snet-appgw) to deploy the gateway into."
  type        = string
}

variable "public_ip_name" {
  description = "Name of the public IP resource for the gateway's frontend."
  type        = string
}

variable "sku_name" {
  description = "Application Gateway SKU name."
  type        = string
  default     = "WAF_v2"
}

variable "sku_tier" {
  description = "Application Gateway SKU tier."
  type        = string
  default     = "WAF_v2"
}

variable "enable_autoscale" {
  description = "Whether to use autoscaling (recommended for v2 SKUs) instead of a fixed capacity."
  type        = bool
  default     = true
}

variable "autoscale_min_capacity" {
  description = "Minimum instance count when autoscaling."
  type        = number
  default     = 2
}

variable "autoscale_max_capacity" {
  description = "Maximum instance count when autoscaling."
  type        = number
  default     = 10
}

variable "capacity" {
  description = "Fixed instance count, used only when enable_autoscale = false."
  type        = number
  default     = 2
}

variable "zones" {
  description = "Availability zones for the gateway (v2 SKU). Leave empty to let Azure choose."
  type        = list(string)
  default     = []
}

variable "waf_mode" {
  description = "WAF policy mode: Detection or Prevention."
  type        = string
  default     = "Prevention"
}

variable "waf_rule_set_version" {
  description = "OWASP Core Rule Set version applied by the WAF policy."
  type        = string
  default     = "3.2"
}

variable "apim_backend_hostname" {
  description = "Hostname of the APIM Internal-VNet gateway used as the /api/* backend pool target (e.g. apim.azure-api.net, resolvable inside the VNet via APIM's private DNS zone)."
  type        = string
}

variable "web_backend_fqdn" {
  description = "Internal FQDN of the shopflow-web Container App, used as the default (/*) backend pool target for the Angular frontend."
  type        = string
}

# --- TLS certificate -------------------------------------------------------
# TODO: For a real environment, issue/import a certificate into Key Vault
# (e.g. via azurerm_key_vault_certificate or an ACME/DigiCert integration)
# and set `ssl_certificate_key_vault_secret_id`. The gateway's managed
# identity (created by this module when that variable is set) is granted
# "Key Vault Secrets User" on the vault so it can retrieve the cert.
#
# As a stop-gap for early dev environments, you may instead supply a
# base64-encoded PFX directly via `ssl_certificate_data` /
# `ssl_certificate_password` - do NOT do this for staging/prod.
variable "ssl_certificate_key_vault_secret_id" {
  description = "Key Vault secret ID (versionless or versioned) of a PFX certificate to use for the HTTPS listener. Preferred over ssl_certificate_data."
  type        = string
  default     = null
}

variable "key_vault_id" {
  description = "Key Vault resource ID that holds the certificate referenced by ssl_certificate_key_vault_secret_id. Required (and used to grant RBAC to the gateway's identity) when that variable is set."
  type        = string
  default     = null
}

variable "ssl_certificate_data" {
  description = "TODO/dev-only fallback: base64-encoded PFX bundle. Prefer ssl_certificate_key_vault_secret_id instead."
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
