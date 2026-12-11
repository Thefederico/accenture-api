variable "project_name" {
  type        = string
  description = "Base name for Render resources"
  default     = "franchise-api"
}

variable "render_region" {
  type        = string
  description = "Render deployment region (oregon, ohio, virginia, frankfurt, singapore)"
  default     = "oregon"
}

variable "repo_url" {
  type        = string
  description = "Git repository URL containing the Dockerfile"
}

variable "repo_branch" {
  type        = string
  description = "Git branch to deploy"
  default     = "main"
}

variable "postgres_plan" {
  type        = string
  description = "Render Postgres plan"
  default     = "free"
}

variable "web_plan" {
  type        = string
  description = "Render Web Service plan"
  default     = "free"
}

variable "custom_domain" {
  type        = string
  description = "Optional custom domain (e.g. api-franquicias.yourdomain.com)"
  default     = ""
}

variable "cloudflare_zone_id" {
  type        = string
  description = "Optional Cloudflare Zone ID to manage the CNAME record automatically"
  default     = ""
}
