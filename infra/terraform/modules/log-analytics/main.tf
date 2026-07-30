############################################
# Log Analytics workspace - central sink for diagnostic settings from
# every resource in the environment (NSGs, Postgres, Redis, Storage, ACR,
# Key Vault, ACA Environment, APIM, App Gateway).
############################################

resource "azurerm_log_analytics_workspace" "this" {
  name                = var.workspace_name
  resource_group_name = var.resource_group_name
  location            = var.location
  sku                 = var.sku
  retention_in_days    = var.retention_in_days
  daily_quota_gb       = var.daily_quota_gb

  tags = var.tags
}

############################################
# Application Insights (workspace-based) - used by the Java/Spring Boot
# microservices and the Angular frontend for distributed tracing / RUM.
############################################

resource "azurerm_application_insights" "this" {
  name                = var.app_insights_name
  resource_group_name = var.resource_group_name
  location            = var.location
  workspace_id         = azurerm_log_analytics_workspace.this.id
  application_type     = var.application_type

  tags = var.tags
}
