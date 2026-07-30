############################################
# Application Gateway (WAF_v2) - the ONLY public entry point into ShopFlow.
#
# Terminates TLS, applies an OWASP WAF policy in Prevention mode, redirects
# HTTP -> HTTPS, and path-routes:
#   /api/*  -> APIM (Internal VNet mode) -> ACA backend services
#   /*      -> shopflow-web Container App (Angular frontend)
############################################

resource "azurerm_public_ip" "this" {
  name                = var.public_ip_name
  resource_group_name = var.resource_group_name
  location            = var.location

  allocation_method = "Static"
  sku                = "Standard"
  zones              = length(var.zones) > 0 ? var.zones : null

  tags = var.tags
}

############################################
# WAF policy - OWASP Core Rule Set, Prevention mode
############################################

resource "azurerm_web_application_firewall_policy" "this" {
  name                = "waf-${var.name}"
  resource_group_name = var.resource_group_name
  location            = var.location

  managed_rules {
    managed_rule_set {
      type    = "OWASP"
      version = var.waf_rule_set_version
    }
  }

  policy_settings {
    enabled                     = true
    mode                          = var.waf_mode
    request_body_check            = true
    file_upload_limit_in_mb       = 100
    max_request_body_size_in_kb   = 128
  }

  tags = var.tags
}

############################################
# Optional managed identity, only needed when pulling the TLS cert from
# Key Vault (see variables.tf TODO on ssl_certificate_key_vault_secret_id).
############################################

resource "azurerm_user_assigned_identity" "this" {
  count = var.ssl_certificate_key_vault_secret_id != null ? 1 : 0

  name                = "id-${var.name}"
  resource_group_name = var.resource_group_name
  location            = var.location

  tags = var.tags
}

resource "azurerm_role_assignment" "kv_secrets_user" {
  count = var.ssl_certificate_key_vault_secret_id != null && var.key_vault_id != null ? 1 : 0

  scope                = var.key_vault_id
  role_definition_name = "Key Vault Secrets User"
  principal_id           = azurerm_user_assigned_identity.this[0].principal_id
}

############################################
# Application Gateway
############################################

locals {
  frontend_ip_configuration_name = "appgw-frontend-ip"
  gateway_ip_configuration_name  = "appgw-ip-config"
  http_frontend_port_name         = "port-80"
  https_frontend_port_name        = "port-443"
  http_listener_name               = "listener-http"
  https_listener_name              = "listener-https"
  apim_backend_pool_name           = "pool-apim"
  web_backend_pool_name            = "pool-shopflow-web"
  apim_http_settings_name          = "https-settings-apim"
  web_http_settings_name           = "https-settings-web"
  apim_probe_name                  = "probe-apim"
  web_probe_name                   = "probe-shopflow-web"
  url_path_map_name                = "shopflow-path-map"
  ssl_certificate_name             = "shopflow-tls-cert"
}

resource "azurerm_application_gateway" "this" {
  name                = var.name
  resource_group_name = var.resource_group_name
  location            = var.location
  zones                = length(var.zones) > 0 ? var.zones : null

  firewall_policy_id = azurerm_web_application_firewall_policy.this.id

  sku {
    name      = var.sku_name
    tier       = var.sku_tier
    capacity   = var.enable_autoscale ? null : var.capacity
  }

  dynamic "autoscale_configuration" {
    for_each = var.enable_autoscale ? [1] : []
    content {
      min_capacity = var.autoscale_min_capacity
      max_capacity = var.autoscale_max_capacity
    }
  }

  dynamic "identity" {
    for_each = var.ssl_certificate_key_vault_secret_id != null ? [1] : []
    content {
      type          = "UserAssigned"
      identity_ids  = [azurerm_user_assigned_identity.this[0].id]
    }
  }

  gateway_ip_configuration {
    name      = local.gateway_ip_configuration_name
    subnet_id = var.subnet_id
  }

  frontend_port {
    name = local.http_frontend_port_name
    port = 80
  }

  frontend_port {
    name = local.https_frontend_port_name
    port = 443
  }

  frontend_ip_configuration {
    name                  = local.frontend_ip_configuration_name
    public_ip_address_id  = azurerm_public_ip.this.id
  }

  # --- TLS certificate -------------------------------------------------
  # See variables.tf for the Key-Vault-vs-inline-PFX TODO.
  dynamic "ssl_certificate" {
    for_each = var.ssl_certificate_key_vault_secret_id != null ? [1] : []
    content {
      name                 = local.ssl_certificate_name
      key_vault_secret_id  = var.ssl_certificate_key_vault_secret_id
    }
  }

  dynamic "ssl_certificate" {
    for_each = var.ssl_certificate_key_vault_secret_id == null && var.ssl_certificate_data != null ? [1] : []
    content {
      name      = local.ssl_certificate_name
      data       = var.ssl_certificate_data
      password   = var.ssl_certificate_password
    }
  }

  # --- Backend pools -----------------------------------------------------
  backend_address_pool {
    name  = local.apim_backend_pool_name
    fqdns  = [var.apim_backend_hostname]
  }

  backend_address_pool {
    name  = local.web_backend_pool_name
    fqdns  = [var.web_backend_fqdn]
  }

  # --- Health probes -------------------------------------------------------
  probe {
    name                                       = local.apim_probe_name
    protocol                                     = "Https"
    path                                          = "/status-0123456789abcdef" # APIM's built-in Internal-mode health endpoint.
    pick_host_name_from_backend_http_settings   = true
    interval                                     = 30
    timeout                                       = 30
    unhealthy_threshold                          = 3
  }

  probe {
    name                                       = local.web_probe_name
    protocol                                     = "Https"
    path                                          = "/"
    pick_host_name_from_backend_http_settings   = true
    interval                                     = 30
    timeout                                       = 30
    unhealthy_threshold                          = 3
  }

  # --- Backend HTTP settings ----------------------------------------------
  backend_http_settings {
    name                                 = local.apim_http_settings_name
    port                                    = 443
    protocol                                = "Https"
    cookie_based_affinity                    = "Disabled"
    pick_host_name_from_backend_address    = true
    request_timeout                        = 30
    probe_name                              = local.apim_probe_name
  }

  backend_http_settings {
    name                                 = local.web_http_settings_name
    port                                    = 443
    protocol                                = "Https"
    cookie_based_affinity                    = "Disabled"
    pick_host_name_from_backend_address    = true
    request_timeout                        = 30
    probe_name                              = local.web_probe_name
  }

  # --- Listeners -------------------------------------------------------
  http_listener {
    name                            = local.http_listener_name
    frontend_ip_configuration_name = local.frontend_ip_configuration_name
    frontend_port_name              = local.http_frontend_port_name
    protocol                         = "Http"
  }

  http_listener {
    name                            = local.https_listener_name
    frontend_ip_configuration_name = local.frontend_ip_configuration_name
    frontend_port_name              = local.https_frontend_port_name
    protocol                         = "Https"
    ssl_certificate_name             = local.ssl_certificate_name
  }

  # --- HTTP -> HTTPS redirect ---------------------------------------------
  redirect_configuration {
    name                  = "redirect-http-to-https"
    redirect_type          = "Permanent"
    target_listener_name  = local.https_listener_name
    include_path            = true
    include_query_string    = true
  }

  request_routing_rule {
    name                        = "rule-http-redirect"
    rule_type                    = "Basic"
    http_listener_name           = local.http_listener_name
    redirect_configuration_name = "redirect-http-to-https"
    priority                     = 100
  }

  # --- Path-based routing on HTTPS -----------------------------------------
  # EXTENDING THIS: add another `path_rule` block below to send additional
  # prefixes at other backends (e.g. a dedicated pool per ACA app instead of
  # funnelling everything through APIM), or add more entries to
  # `backend_address_pool` / `backend_http_settings` above and reference them
  # here. The default_backend_* pair below is the catch-all "/*" route.
  url_path_map {
    name                                = local.url_path_map_name
    default_backend_address_pool_name  = local.web_backend_pool_name    # "/*"          -> shopflow-web (Angular)
    default_backend_http_settings_name = local.web_http_settings_name

    path_rule {
      name                        = "api"
      paths                        = ["/api/*"]                          # "/api/*"      -> APIM -> backend microservices
      backend_address_pool_name  = local.apim_backend_pool_name
      backend_http_settings_name = local.apim_http_settings_name
    }
  }

  request_routing_rule {
    name                = "rule-https-path-based"
    rule_type             = "PathBasedRouting"
    http_listener_name    = local.https_listener_name
    url_path_map_name     = local.url_path_map_name
    priority               = 110
  }

  tags = var.tags
}

############################################
# Diagnostic settings
############################################

resource "azurerm_monitor_diagnostic_setting" "this" {
  count = var.log_analytics_workspace_id != null ? 1 : 0

  name                       = "diag-${var.name}"
  target_resource_id         = azurerm_application_gateway.this.id
  log_analytics_workspace_id = var.log_analytics_workspace_id

  enabled_log {
    category = "ApplicationGatewayAccessLog"
  }

  enabled_log {
    category = "ApplicationGatewayPerformanceLog"
  }

  enabled_log {
    category = "ApplicationGatewayFirewallLog"
  }

  metric {
    category = "AllMetrics"
  }
}
