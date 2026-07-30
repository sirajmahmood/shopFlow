variable "workspace_name" {
  description = "Name of the Log Analytics workspace."
  type        = string
}

variable "app_insights_name" {
  description = "Name of the Application Insights instance (workspace-based)."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the resources."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "sku" {
  description = "Log Analytics workspace SKU."
  type        = string
  default     = "PerGB2018"
}

variable "retention_in_days" {
  description = "Data retention in days for the Log Analytics workspace."
  type        = number
  default     = 30
}

variable "daily_quota_gb" {
  description = "Daily data ingestion cap in GB. -1 disables the cap."
  type        = number
  default     = -1
}

variable "application_type" {
  description = "Application Insights application type."
  type        = string
  default     = "web"
}

variable "tags" {
  description = "Tags applied to all resources."
  type        = map(string)
  default     = {}
}
