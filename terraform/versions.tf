terraform {
  required_version = ">= 1.5.0"

  required_providers {
    render = {
      source  = "render-oss/render"
      version = "~> 1.9.0"
    }
    cloudflare = {
      source  = "cloudflare/cloudflare"
      version = "~> 5.0"
    }
  }
}

provider "render" {
  # Reads RENDER_API_KEY and RENDER_OWNER_ID from environment variables.
}

provider "cloudflare" {
  # Reads CLOUDFLARE_API_TOKEN from environment variables when DNS resources are enabled.
}
