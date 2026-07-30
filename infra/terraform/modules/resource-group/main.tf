############################################
# Resource Group
#
# Thin wrapper module so every environment creates its
# resource group(s) in a consistent, tagged way.
############################################

resource "azurerm_resource_group" "this" {
  name     = var.name
  location = var.location

  tags = var.tags
}
