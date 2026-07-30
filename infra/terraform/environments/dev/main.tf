############################################
# ShopFlow - dev environment
#
# Module call order below roughly follows the dependency chain:
#   resource group -> log analytics -> networking -> private DNS zones ->
#   key vault -> acr -> postgresql -> redis -> storage -> aca environment ->
#   aca apps (x5, for_each) -> apim -> app gateway
############################################

resource "random_string" "suffix" {
  length  = 4
  lower   = true
  upper   = false
  numeric = true
  special = false
}

module "resource_group" {
  source = "../../modules/resource-group"

  name     = local.names.resource_group
  location = var.location
  tags     = local.tags
}

module "log_analytics" {
  source = "../../modules/log-analytics"

  workspace_name       = local.names.log_analytics
  app_insights_name   = local.names.app_insights
  resource_group_name = module.resource_group.name
  location             = var.location
  tags                  = local.tags
}

module "networking" {
  source = "../../modules/networking"

  name                = local.names.vnet
  resource_group_name = module.resource_group.name
  location            = var.location
  address_space        = var.vnet_address_space

  appgw_allowed_source_address_prefix = var.appgw_allowed_source_address_prefix
  log_analytics_workspace_id           = module.log_analytics.workspace_id

  tags = local.tags
}

############################################
# Private DNS zones for private-endpoint-backed services.
#
# PostgreSQL is VNet-injected (not a private endpoint) so it manages its
# own private DNS zone inside modules/postgresql.
############################################

locals {
  private_dns_zone_names = {
    kv       = "privatelink.vaultcore.azure.net"
    acr       = "privatelink.azurecr.io"
    redis     = "privatelink.redis.cache.windows.net"
    storage  = "privatelink.blob.core.windows.net"
  }
}

resource "azurerm_private_dns_zone" "this" {
  for_each = local.private_dns_zone_names

  name                = each.value
  resource_group_name = module.resource_group.name

  tags = local.tags
}

resource "azurerm_private_dns_zone_virtual_network_link" "this" {
  for_each = local.private_dns_zone_names

  name                  = "link-${each.key}"
  resource_group_name  = module.resource_group.name
  private_dns_zone_name = azurerm_private_dns_zone.this[each.key].name
  virtual_network_id     = module.networking.vnet_id

  tags = local.tags
}

module "key_vault" {
  source = "../../modules/key-vault"

  name                 = local.names.key_vault
  resource_group_name = module.resource_group.name
  location             = var.location
  tenant_id             = var.tenant_id

  allowed_ip_ranges           = var.key_vault_allowed_ip_ranges
  private_endpoint_subnet_id = module.networking.subnet_privateendpoints_id
  private_dns_zone_ids        = [azurerm_private_dns_zone.this["kv"].id]
  log_analytics_workspace_id  = module.log_analytics.workspace_id

  tags = local.tags
}

module "acr" {
  source = "../../modules/acr"

  name                 = local.names.acr
  resource_group_name = module.resource_group.name
  location             = var.location
  sku                    = var.acr_sku

  private_endpoint_subnet_id = module.networking.subnet_privateendpoints_id
  private_dns_zone_ids        = [azurerm_private_dns_zone.this["acr"].id]
  georeplications              = var.acr_georeplications
  log_analytics_workspace_id  = module.log_analytics.workspace_id

  tags = local.tags
}

module "postgresql" {
  source = "../../modules/postgresql"

  name                 = local.names.postgres
  resource_group_name = module.resource_group.name
  location             = var.location

  delegated_subnet_id = module.networking.subnet_postgres_id
  vnet_id               = module.networking.vnet_id

  sku_name                        = var.postgres_sku_name
  storage_mb                       = var.postgres_storage_mb
  ha_enabled                        = var.postgres_ha_enabled
  ha_standby_zone                  = var.postgres_ha_standby_zone
  backup_retention_days            = var.postgres_backup_retention_days
  geo_redundant_backup_enabled    = var.postgres_geo_redundant_backup_enabled

  databases = ["catalogdb", "ordersdb", "usersdb"]

  aad_admin = {
    object_id      = var.postgres_aad_admin_object_id
    principal_name = var.postgres_aad_admin_principal_name
    principal_type = var.postgres_aad_admin_principal_type
  }

  key_vault_id                 = module.key_vault.id
  log_analytics_workspace_id  = module.log_analytics.workspace_id

  tags = local.tags
}

module "redis" {
  source = "../../modules/redis"

  name                 = local.names.redis
  resource_group_name = module.resource_group.name
  location             = var.location

  sku_name  = var.redis_sku_name
  family     = var.redis_family
  capacity   = var.redis_capacity

  private_endpoint_subnet_id = module.networking.subnet_privateendpoints_id
  private_dns_zone_ids        = [azurerm_private_dns_zone.this["redis"].id]
  key_vault_id                  = module.key_vault.id
  log_analytics_workspace_id  = module.log_analytics.workspace_id

  tags = local.tags
}

module "storage" {
  source = "../../modules/storage"

  name                 = local.names.storage
  resource_group_name = module.resource_group.name
  location             = var.location

  private_endpoint_subnet_id = module.networking.subnet_privateendpoints_id
  private_dns_zone_ids        = [azurerm_private_dns_zone.this["storage"].id]
  log_analytics_workspace_id  = module.log_analytics.workspace_id

  tags = local.tags
}

module "aca_environment" {
  source = "../../modules/aca-environment"

  name                 = local.names.aca_environment
  resource_group_name = module.resource_group.name
  location             = var.location

  infrastructure_subnet_id     = module.networking.subnet_aca_id
  log_analytics_workspace_id  = module.log_analytics.workspace_id

  tags = local.tags
}

############################################
# JWT signing key for user-service (generated once, stored in Key Vault,
# handed to the container app as a Key-Vault-referenced secret).
############################################

resource "random_password" "jwt_signing_key" {
  length            = 64
  special            = true
  override_special   = "!#$%&*()-_=+"
}

resource "azurerm_key_vault_secret" "jwt_signing_key" {
  name         = "jwt-signing-key"
  value        = random_password.jwt_signing_key.result
  key_vault_id = module.key_vault.id
  content_type = "text/plain"

  tags = local.tags
}

############################################
# The 5 ShopFlow Container Apps - one aca-app module instance per service,
# driven by the local.container_apps map (see locals.tf).
############################################

module "aca_app" {
  source   = "../../modules/aca-app"
  for_each = local.container_apps

  name                 = "${local.name_prefix}-${each.key}"
  resource_group_name = module.resource_group.name
  location             = var.location

  container_app_environment_id = module.aca_environment.id
  acr_login_server               = module.acr.login_server
  acr_id                           = module.acr.id

  image  = each.value.image
  port    = each.value.port
  cpu     = each.value.cpu
  memory  = each.value.memory

  min_replicas = each.value.min_replicas
  max_replicas = each.value.max_replicas

  env_vars = each.value.env_vars
  secrets   = each.value.secrets

  key_vault_id = each.value.needs_key_vault_access ? module.key_vault.id : null

  liveness_probe_path  = each.value.liveness_probe_path
  readiness_probe_path = each.value.readiness_probe_path
  startup_probe_path    = each.value.startup_probe_path

  tags = local.tags
}

module "apim" {
  source = "../../modules/apim"

  name                 = local.names.apim
  resource_group_name = module.resource_group.name
  location             = var.location

  publisher_name  = var.apim_publisher_name
  publisher_email = var.apim_publisher_email
  sku_name         = var.apim_sku_name

  subnet_id = module.networking.subnet_apim_id

  services = {
    catalog = {
      display_name  = "Catalog Service"
      path            = "catalog"
      backend_fqdn    = module.aca_app["catalog-service"].fqdn
    }
    cart = {
      display_name  = "Cart Service"
      path            = "cart"
      backend_fqdn    = module.aca_app["cart-service"].fqdn
    }
    order = {
      display_name  = "Order Service"
      path            = "order"
      backend_fqdn    = module.aca_app["order-service"].fqdn
    }
    user = {
      display_name  = "User Service"
      path            = "user"
      backend_fqdn    = module.aca_app["user-service"].fqdn
    }
  }

  log_analytics_workspace_id = module.log_analytics.workspace_id

  tags = local.tags
}

module "app_gateway" {
  source = "../../modules/app-gateway"

  name                 = local.names.app_gateway
  resource_group_name = module.resource_group.name
  location             = var.location

  subnet_id       = module.networking.subnet_appgw_id
  public_ip_name = local.names.app_gateway_pip

  waf_mode = var.app_gateway_waf_mode

  # APIM's Internal-mode gateway hostname, resolved inside the VNet.
  apim_backend_hostname = replace(replace(module.apim.gateway_url, "https://", ""), "/", "")
  web_backend_fqdn        = module.aca_app["shopflow-web"].fqdn

  ssl_certificate_key_vault_secret_id = var.ssl_certificate_key_vault_secret_id
  key_vault_id                          = module.key_vault.id
  ssl_certificate_data                  = var.ssl_certificate_data
  ssl_certificate_password             = var.ssl_certificate_password

  log_analytics_workspace_id = module.log_analytics.workspace_id

  tags = local.tags
}
