output "service_url" {
  description = "URL pública da API"
  value       = google_cloud_run_v2_service.api.uri
}

output "image_repository" {
  description = "Endereço do repositório de imagens"
  value       = "${var.region}-docker.pkg.dev/${var.project_id}/${google_artifact_registry_repository.images.repository_id}"
}

output "wif_provider" {
  description = "Valor da variável WIF_PROVIDER no GitHub"
  value       = google_iam_workload_identity_pool_provider.github.name
}

output "deployer_service_account" {
  description = "Valor da variável DEPLOYER_SA no GitHub"
  value       = google_service_account.deployer.email
}

output "public_url" {
  description = "URL pública da API pelo Firebase Hosting"
  value       = "https://${google_firebase_hosting_site.default.site_id}.web.app"
}
