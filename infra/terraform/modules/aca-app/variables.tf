variable "name" {
  description = "Name of the Container App (also used to derive its managed identity name)."
  type        = string
}

variable "resource_group_name" {
  description = "Resource group in which to create the Container App."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
}

variable "container_app_environment_id" {
  description = "Resource ID of the (internal) Container Apps Environment to deploy into."
  type        = string
}

variable "acr_login_server" {
  description = "Login server hostname of the shared Azure Container Registry (e.g. shopflowdevacr.azurecr.io)."
  type        = string
}

variable "acr_id" {
  description = "Resource ID of the shared Azure Container Registry, used to scope the AcrPull role assignment."
  type        = string
}

variable "image" {
  description = "Fully qualified container image reference, e.g. '<acr_login_server>/catalog-service:1.0.0'."
  type        = string
}

variable "port" {
  description = "Port the container listens on. Used for both the ingress target_port and the health probes."
  type        = number
}

variable "cpu" {
  description = "CPU cores allocated to the container (e.g. 0.5, 1.0)."
  type        = number
  default     = 0.5
}

variable "memory" {
  description = "Memory allocated to the container (e.g. '1Gi')."
  type        = string
  default     = "1Gi"
}

variable "min_replicas" {
  description = "Minimum number of replicas."
  type        = number
  default     = 1
}

variable "max_replicas" {
  description = "Maximum number of replicas."
  type        = number
  default     = 3
}

variable "revision_mode" {
  description = "Container App revision mode (Single or Multiple)."
  type        = string
  default     = "Single"
}

variable "env_vars" {
  description = "Plain (non-secret) environment variables. Use `secrets` + secret_name for anything sensitive."
  type = list(object({
    name        = string
    value        = optional(string)
    secret_name  = optional(string)
  }))
  default = []
}

variable "secrets" {
  description = "Container App secrets. Provide either a literal `value` or a `key_vault_secret_id` (in which case the app's own user-assigned identity is used to fetch it)."
  type = list(object({
    name                 = string
    value                 = optional(string)
    key_vault_secret_id  = optional(string)
  }))
  default = []
}

variable "key_vault_id" {
  description = "Optional Key Vault resource ID. When set, the app's managed identity is granted the 'Key Vault Secrets User' role on it (needed for key_vault_secret_id-backed secrets)."
  type        = string
  default     = null
}

variable "liveness_probe_path" {
  description = "HTTP path for the liveness probe (Spring Boot actuator health group)."
  type        = string
  default     = "/actuator/health/liveness"
}

variable "readiness_probe_path" {
  description = "HTTP path for the readiness probe (Spring Boot actuator health group)."
  type        = string
  default     = "/actuator/health/readiness"
}

variable "startup_probe_path" {
  description = "HTTP path for the startup probe."
  type        = string
  default     = "/actuator/health"
}

variable "probe_initial_delay_seconds" {
  description = "Initial delay (seconds) before liveness/startup probes begin."
  type        = number
  default     = 5
}

variable "tags" {
  description = "Tags applied to all resources."
  type        = map(string)
  default     = {}
}
