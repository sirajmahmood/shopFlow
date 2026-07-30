############################################
# Container Apps Environment
#
# Internal-only: internal_load_balancer_enabled = true. There is no
# public ingress at this layer by design - public entry into ShopFlow is
# exclusively via Application Gateway -> APIM (Internal VNet mode) -> this
# environment's internal load balancer.
############################################

resource "azurerm_container_app_environment" "this" {
  name                = var.name
  resource_group_name = var.resource_group_name
  location            = var.location

  infrastructure_subnet_id      = var.infrastructure_subnet_id
  internal_load_balancer_enabled = true
  zone_redundancy_enabled         = var.zone_redundancy_enabled

  log_analytics_workspace_id = var.log_analytics_workspace_id

  dynamic "workload_profile" {
    for_each = var.workload_profiles
    content {
      name                  = workload_profile.value.name
      workload_profile_type = workload_profile.value.workload_profile_type
      minimum_count          = workload_profile.value.minimum_count
      maximum_count          = workload_profile.value.maximum_count
    }
  }

  tags = var.tags
}
