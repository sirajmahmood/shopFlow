variable "name" {
  description = "Name of the API Management instance."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create APIM."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "publisher_name" {
  description = "Publisher name shown on the developer portal."
  type        = string
}

variable "publisher_email" {
  description = "Publisher email address."
  type        = string
}

variable "sku_name" {
  description = "APIM SKU + capacity, e.g. 'Developer_1' (non-prod, no SLA) or 'Premium_1' (VNet Internal mode supported on both; use Premium for prod SLA/multi-region)."
  type        = string
  default     = "Developer_1"
}

variable "subnet_id" {
  description = "Subnet ID (snet-apim) to deploy APIM into, in Internal VNet mode."
  type        = string
}

variable "services" {
  description = "Map of backend service key => config. One API + backend is scaffolded per entry, pointing at the corresponding ACA app's internal FQDN."
  type = map(object({
    display_name      = string
    path               = string
    backend_fqdn        = string
    backend_protocol   = optional(string, "https")
  }))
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
