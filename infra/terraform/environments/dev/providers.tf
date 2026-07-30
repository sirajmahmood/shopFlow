terraform {
  required_version = ">= 1.7.0"

  required_providers {
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 4.0"
    }
    random = {
      source  = "hashicorp/random"
      version = "~> 3.6"
    }
  }
}

provider "azurerm" {
  features {
    key_vault {
      purge_soft_delete_on_destroy    = false
      recover_soft_deleted_key_vaults = true
    }
    resource_group {
      prevent_deletion_if_contains_resources = true
    }
  }

  # Required so azurerm_storage_container / blob-level resources are
  # managed via Azure AD (RBAC) instead of the storage account key, since
  # modules/storage sets allow_shared_key_access = false. The identity
  # running `terraform apply` must hold an appropriate data-plane RBAC
  # role (e.g. Storage Blob Data Contributor) on the storage account.
  storage_use_azuread = true

  subscription_id = var.subscription_id
}

provider "random" {}
