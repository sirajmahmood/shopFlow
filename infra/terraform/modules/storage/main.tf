############################################
# Storage Account (StorageV2)
#
# Backs catalog-service's "product-images" blob container. No shared key
# access - catalog-service's user-assigned managed identity is granted
# "Storage Blob Data Contributor" (RBAC, assigned in the root module) and
# authenticates with Azure AD instead of an account key/connection string.
############################################

resource "azurerm_storage_account" "this" {
  name                = var.name
  resource_group_name = var.resource_group_name
  location            = var.location

  account_kind             = "StorageV2"
  account_tier              = var.account_tier
  account_replication_type  = var.account_replication_type

  min_tls_version                = var.min_tls_version
  shared_access_key_enabled       = var.allow_shared_key_access
  allow_nested_items_to_be_public = false
  public_network_access_enabled   = false
  https_traffic_only_enabled      = true

  blob_properties {
    versioning_enabled = true

    delete_retention_policy {
      days = 7
    }

    container_delete_retention_policy {
      days = 7
    }
  }

  tags = var.tags
}

############################################
# "product-images" blob container
#
# Requires the Terraform run identity to hold an RBAC data-plane role
# (e.g. Storage Blob Data Contributor) on the account and the azurerm
# provider configured with `storage_use_azuread = true`, since
# shared_access_key_enabled = false disables account-key based management.
############################################

resource "azurerm_storage_container" "product_images" {
  name                  = var.container_name
  storage_account_id   = azurerm_storage_account.this.id
  container_access_type = "private"
}

############################################
# Private endpoint (blob subresource)
############################################

resource "azurerm_private_endpoint" "this" {
  count = var.private_endpoint_subnet_id != null ? 1 : 0

  name                = "pe-${var.name}-blob"
  resource_group_name = var.resource_group_name
  location            = var.location
  subnet_id            = var.private_endpoint_subnet_id

  private_service_connection {
    name                           = "psc-${var.name}-blob"
    private_connection_resource_id = azurerm_storage_account.this.id
    subresource_names               = ["blob"]
    is_manual_connection             = false
  }

  dynamic "private_dns_zone_group" {
    for_each = length(var.private_dns_zone_ids) > 0 ? [1] : []
    content {
      name                 = "default"
      private_dns_zone_ids = var.private_dns_zone_ids
    }
  }

  tags = var.tags
}

############################################
# Diagnostic settings (blob service sub-resource)
############################################

resource "azurerm_monitor_diagnostic_setting" "blob" {
  count = var.log_analytics_workspace_id != null ? 1 : 0

  name                       = "diag-${var.name}-blob"
  target_resource_id         = "${azurerm_storage_account.this.id}/blobServices/default"
  log_analytics_workspace_id = var.log_analytics_workspace_id

  enabled_log {
    category = "StorageRead"
  }

  enabled_log {
    category = "StorageWrite"
  }

  enabled_log {
    category = "StorageDelete"
  }

  metric {
    category = "Transaction"
  }
}
