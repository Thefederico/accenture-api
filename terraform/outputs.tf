output "service_url" {
  description = "Default Render URL for the API"
  value       = "https://${render_web_service.franchise_api.slug}.onrender.com"
}

output "custom_domain_url" {
  description = "Custom domain URL if configured"
  value       = var.custom_domain != "" ? "https://${var.custom_domain}" : null
}

output "database_internal_url" {
  description = "Internal PostgreSQL connection string"
  value       = render_postgres.franchise_db.connection_info.internal_connection_string
  sensitive   = true
}
