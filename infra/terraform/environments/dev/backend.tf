############################################
# Remote state backend (azurerm)
#
# Bootstrapping: this storage account/container must exist BEFORE you can
# run `terraform init` here, since Terraform can't create the place it
# stores its own state. One-time setup (run once per subscription, outside
# of this Terraform config - e.g. via az cli or a tiny separate bootstrap
# stack that you apply locally with a local backend first):
#
#   az group create -n rg-shopflow-tfstate -l eastus2
#   az storage account create \
#     -n shopflowtfstateXXXX \
#     -g rg-shopflow-tfstate \
#     -l eastus2 \
#     --sku Standard_LRS \
#     --kind StorageV2 \
#     --min-tls-version TLS1_2 \
#     --allow-blob-public-access false
#   az storage container create \
#     --account-name shopflowtfstateXXXX \
#     --name tfstate \
#     --auth-mode login
#
# (replace XXXX with a random/unique suffix - storage account names must
# be globally unique). Enable versioning + soft delete on the account for
# extra safety, and restrict network access / grant access via RBAC
# (Storage Blob Data Contributor) to whoever/whatever runs Terraform,
# rather than falling back to the account key.
#
# Fill in the placeholders below (or pass -backend-config= flags / a
# backend.hcl file at `terraform init` time so the values aren't hardcoded
# per contributor) and remove this comment block once bootstrapped.
############################################

terraform {
  backend "azurerm" {
    resource_group_name  = "rg-shopflow-tfstate"
    storage_account_name = "shopflowtfstateXXXX" # TODO: replace with the bootstrapped account name
    container_name        = "tfstate"
    key                    = "shopflow/dev/terraform.tfstate"
    use_azuread_auth        = true # authenticate with Azure AD instead of the storage account key
  }
}
