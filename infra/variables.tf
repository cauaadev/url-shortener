variable "project_id" {
  description = "ID do projeto no Google Cloud"
  type        = string
}

variable "region" {
  description = "Região do Cloud Run, Artifact Registry e Firestore. us-central1 entra no nível gratuito."
  type        = string
  default     = "us-central1"
}

variable "github_repo" {
  description = "Repositório que pode fazer deploy, no formato usuario/repositorio"
  type        = string
}

variable "service_name" {
  description = "Nome do serviço no Cloud Run"
  type        = string
  default     = "encurta"
}

variable "alert_email" {
  description = "E-mail que recebe alerta se a API cair. Deixe vazio para não criar o alerta."
  type        = string
  default     = ""
}

variable "hosting_site_id" {
  description = "Subdomínio no Firebase Hosting. A URL pública fica https://<hosting_site_id>.web.app"
  type        = string
  default     = "url-shortener-caua"
}
