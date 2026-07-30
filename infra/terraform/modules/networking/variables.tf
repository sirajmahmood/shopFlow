variable "name" {
  description = "Name of the virtual network."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the networking resources."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "address_space" {
  description = "Address space of the VNet."
  type        = list(string)
  default     = ["10.20.0.0/16"]
}

variable "subnet_appgw_address_prefixes" {
  description = "Address prefixes for the Application Gateway subnet (snet-appgw)."
  type        = list(string)
  default     = ["10.20.0.0/24"]
}

variable "subnet_apim_address_prefixes" {
  description = "Address prefixes for the API Management subnet (snet-apim)."
  type        = list(string)
  default     = ["10.20.1.0/24"]
}

variable "subnet_aca_address_prefixes" {
  description = "Address prefixes for the Container Apps Environment subnet (snet-aca). Must be at least /23 to leave room for scaling."
  type        = list(string)
  default     = ["10.20.2.0/23"]
}

variable "subnet_postgres_address_prefixes" {
  description = "Address prefixes for the PostgreSQL Flexible Server delegated subnet (snet-postgres)."
  type        = list(string)
  default     = ["10.20.4.0/24"]
}

variable "subnet_privateendpoints_address_prefixes" {
  description = "Address prefixes for the shared private endpoints subnet (snet-privateendpoints)."
  type        = list(string)
  default     = ["10.20.5.0/24"]
}

variable "appgw_allowed_source_address_prefix" {
  description = "Source address prefix allowed to reach the Application Gateway public listener on 80/443. Defaults to Internet; tighten for non-prod or when fronted by another edge (e.g. Front Door/CDN)."
  type        = string
  default     = "Internet"
}

variable "log_analytics_workspace_id" {
  description = "Log Analytics workspace resource ID to send NSG diagnostic logs to. Set to null to skip diagnostic settings."
  type        = string
  default     = null
}

variable "tags" {
  description = "Tags applied to all networking resources."
  type        = map(string)
  default     = {}
}
