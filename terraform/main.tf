resource "render_postgres" "franchise_db" {
  name          = "${var.project_name}-db"
  plan          = var.postgres_plan
  region        = var.render_region
  version       = "16"
  database_name = "franchise_db"
  database_user = "franchise_user"
}

resource "render_web_service" "franchise_api" {
  name              = var.project_name
  plan              = var.web_plan
  region            = var.render_region
  health_check_path = "/actuator/health"

  runtime_source = {
    docker = {
      auto_deploy     = true
      branch          = var.repo_branch
      dockerfile_path = "Dockerfile"
      repo_url        = var.repo_url
    }
  }

  env_vars = {
    PORT = {
      value = "8080"
    }
    DB_URL = {
      value = render_postgres.franchise_db.connection_info.internal_connection_string
    }
    SQL_INIT_MODE = {
      value = "always"
    }
    LOG_FORMAT = {
      value = "logstash"
    }
  }

  custom_domains = var.custom_domain != "" ? [
    {
      name = var.custom_domain
    }
  ] : []
}

resource "cloudflare_dns_record" "api_cname" {
  count = var.cloudflare_zone_id != "" && var.custom_domain != "" ? 1 : 0

  zone_id = var.cloudflare_zone_id
  name    = var.custom_domain
  content = "${render_web_service.franchise_api.slug}.onrender.com"
  type    = "CNAME"
  proxied = false
  ttl     = 1
  comment = "Managed by Terraform for Render Franchise API"
}
