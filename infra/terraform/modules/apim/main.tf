############################################
# API Management (Internal VNet mode)
#
# Deployed into snet-apim so the gateway is reachable only from inside
# the VNet (i.e. from Application Gateway in snet-appgw). Scaffolds one
# backend + placeholder API per ShopFlow service, bundled into a single
# "shopflow" product protected by a subscription key.
############################################

resource "azurerm_api_management" "this" {
  name                = var.name
  resource_group_name = var.resource_group_name
  location            = var.location

  publisher_name  = var.publisher_name
  publisher_email = var.publisher_email
  sku_name         = var.sku_name

  virtual_network_type = "Internal"
  virtual_network_configuration {
    subnet_id = var.subnet_id
  }

  # System-assigned identity so APIM can pull certificates from Key Vault
  # (app-gateway module) or call other Azure AD-protected resources later.
  identity {
    type = "SystemAssigned"
  }

  tags = var.tags
}

############################################
# One backend + API + routing policy per ShopFlow service
############################################

resource "azurerm_api_management_backend" "this" {
  for_each = var.services

  name                = each.key
  resource_group_name = var.resource_group_name
  api_management_name = azurerm_api_management.this.name

  protocol = "http" # "http" here means "HTTP-based backend" (REST), not the URL scheme.
  url       = "${each.value.backend_protocol}://${each.value.backend_fqdn}"

  tls {
    validate_certificate_chain = true
    validate_certificate_name  = true
  }
}

resource "azurerm_api_management_named_value" "backend_fqdn" {
  for_each = var.services

  name                = "${each.key}-backend-fqdn"
  resource_group_name = var.resource_group_name
  api_management_name = azurerm_api_management.this.name
  display_name         = "${each.key}-backend-fqdn"
  value                 = each.value.backend_fqdn
}

resource "azurerm_api_management_api" "this" {
  for_each = var.services

  name                = each.key
  resource_group_name = var.resource_group_name
  api_management_name = azurerm_api_management.this.name

  revision      = "1"
  display_name  = each.value.display_name
  path           = each.value.path
  protocols      = ["https"]
  subscription_required = true

  # TODO: replace this placeholder scaffold with a real OpenAPI import once
  # each Spring Boot service publishes its springdoc/OpenAPI spec, e.g.:
  #
  # import {
  #   content_format = "openapi+json-link"
  #   content_value  = "https://${each.value.backend_fqdn}/v3/api-docs"
  # }
  #
  # Left out for now because the services aren't deployed/reachable at
  # `terraform plan` time in a fresh environment.
}

resource "azurerm_api_management_api_policy" "this" {
  for_each = var.services

  api_name             = azurerm_api_management_api.this[each.key].name
  api_management_name = azurerm_api_management.this.name
  resource_group_name = var.resource_group_name

  xml_content = <<XML
<policies>
  <inbound>
    <base />
    <set-backend-service backend-id="${each.key}" />
  </inbound>
  <backend>
    <base />
  </backend>
  <outbound>
    <base />
  </outbound>
  <on-error>
    <base />
  </on-error>
</policies>
XML
}

############################################
# Product bundling all ShopFlow APIs behind a subscription key
############################################

resource "azurerm_api_management_product" "shopflow" {
  product_id            = "shopflow"
  api_management_name  = azurerm_api_management.this.name
  resource_group_name  = var.resource_group_name

  display_name          = "ShopFlow APIs"
  description            = "All ShopFlow backend APIs (catalog, cart, order, user), bundled behind a single subscription key."
  subscription_required = true
  approval_required       = false
  published               = true
}

resource "azurerm_api_management_product_api" "this" {
  for_each = var.services

  product_id            = azurerm_api_management_product.shopflow.product_id
  api_name               = azurerm_api_management_api.this[each.key].name
  api_management_name  = azurerm_api_management.this.name
  resource_group_name  = var.resource_group_name
}

resource "azurerm_api_management_product_policy" "shopflow" {
  product_id            = azurerm_api_management_product.shopflow.product_id
  api_management_name  = azurerm_api_management.this.name
  resource_group_name  = var.resource_group_name

  # subscription_required = true on the product already enforces the
  # Ocp-Apim-Subscription-Key check; this policy is where you'd layer on
  # rate limiting / quota per subscription as ShopFlow grows.
  xml_content = <<XML
<policies>
  <inbound>
    <base />
    <rate-limit-by-key calls="600" renewal-period="60" counter-key="@(context.Subscription?.Id ?? "anonymous")" />
  </inbound>
  <backend>
    <base />
  </backend>
  <outbound>
    <base />
  </outbound>
  <on-error>
    <base />
  </on-error>
</policies>
XML
}

############################################
# Diagnostic settings
############################################

resource "azurerm_monitor_diagnostic_setting" "this" {
  count = var.log_analytics_workspace_id != null ? 1 : 0

  name                       = "diag-${var.name}"
  target_resource_id         = azurerm_api_management.this.id
  log_analytics_workspace_id = var.log_analytics_workspace_id

  enabled_log {
    category = "GatewayLogs"
  }

  metric {
    category = "AllMetrics"
  }
}
