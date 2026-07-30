variable "name" {
  description = "Name of the Container Apps Environment."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the environment."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "infrastructure_subnet_id" {
  description = "Subnet ID (snet-aca, delegated to Microsoft.App/environments) to VNet-integrate the environment into."
  type        = string
}

variable "log_analytics_workspace_id" {
  description = "Log Analytics workspace resource ID to wire the environment's platform logs into."
  type        = string
}

variable "zone_redundancy_enabled" {
  description = "Whether the environment is zone redundant. Requires infrastructure_subnet_id to be set (it is)."
  type        = bool
  default     = false
}

variable "workload_profiles" {
  description = "Optional Consumption+Dedicated workload profiles. Leave empty to use the default Consumption-only plan."
  type = list(object({
    name                  = string
    workload_profile_type = string
    minimum_count          = optional(number)
    maximum_count          = optional(number)
  }))
  default = []
}

variable "tags" {
  description = "Tags applied to all resources."
  type        = map(string)
  default     = {}
}
