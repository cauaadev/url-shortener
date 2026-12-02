# Encurta: API serverless no Google Cloud

<img src="https://img.shields.io/badge/GOOGLE_CLOUD-161b22?style=for-the-badge&logo=googlecloud&logoColor=4285F4" alt="Google Cloud"/> <img src="https://img.shields.io/badge/CLOUD_RUN-161b22?style=for-the-badge&logo=googlecloud&logoColor=4285F4" alt="Cloud Run"/> <img src="https://img.shields.io/badge/FIRESTORE-161b22?style=for-the-badge&logo=firebase&logoColor=FFCA28" alt="Firestore"/> <img src="https://img.shields.io/badge/TERRAFORM-161b22?style=for-the-badge&logo=terraform&logoColor=844FBA" alt="Terraform"/> <img src="https://img.shields.io/badge/GITHUB_ACTIONS-161b22?style=for-the-badge&logo=githubactions&logoColor=2088FF" alt="GitHub Actions"/> <img src="https://img.shields.io/badge/DOCKER-161b22?style=for-the-badge&logo=docker&logoColor=2496ED" alt="Docker"/> <img src="https://img.shields.io/badge/JAVA_21-161b22?style=for-the-badge&logo=openjdk&logoColor=f89820" alt="Java 21"/> <img src="https://img.shields.io/badge/SPRING_BOOT-161b22?style=for-the-badge&logo=springboot&logoColor=6DB33F" alt="Spring Boot"/>

Laboratório de cloud no Google Cloud: um encurtador de links em Java que roda no **Cloud Run**, guarda os dados no **Firestore**, tem toda a infraestrutura escrita em **Terraform** e é publicado automaticamente pelo **GitHub Actions**, sem nenhuma chave de acesso salva no repositório.

## Arquitetura

```mermaid
flowchart LR
    U[Usuário] -->|HTTPS| CR[Cloud Run<br/>API Java]
    CR -->|service account<br/>roles/datastore.user| FS[(Firestore)]
    GH[GitHub Actions] -->|OIDC| WIF[Workload Identity<br/>Federation]
    WIF -->|credencial temporária| GH
    GH -->|docker push| AR[Artifact Registry]
    GH -->|gcloud run deploy| CR
    AR -.->|imagem| CR
    MON[Cloud Monitoring<br/>uptime check] -->|a cada 5 min| CR
    MON -.->|alerta| EM[E-mail]
    TF[Terraform] -.->|cria tudo| GCP((Projeto GCP))
```

## O que este laboratório demonstra

| Área | Como foi feito |
|---|---|
| Computação serverless | Cloud Run escalando de 0 a 2 instâncias, cobrando só quando recebe requisições |
| Banco gerenciado | Firestore em modo nativo, com incremento atômico de cliques entre instâncias |
| Infraestrutura como código | Todos os recursos criados e destruídos com Terraform |
| Segurança e IAM | Uma service account por função, com o mínimo de permissão necessário |
| Deploy sem segredo | Workload Identity Federation: o GitHub troca o token OIDC por credencial temporária, sem chave JSON |
| CI/CD | Testes, validação do Terraform, build da imagem, deploy e teste de fumaça a cada push na `main` |
| Containers | Dockerfile multi-stage, imagem final só com JRE e usuário sem privilégio |
| Observabilidade | Uptime check no `/actuator/health` e alerta por e-mail se a API cair |
| Custo | Escala até zero, limpeza automática de imagens antigas e serviços dentro do nível gratuito |

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/api/links` | Cria um link curto. Corpo: `{"url": "https://..."}` |
| `GET` | `/{code}` | Redireciona (302) para a URL original e conta o clique |
| `GET` | `/api/links/{code}` | Mostra a URL, o número de cliques e a data de criação |
| `GET` | `/actuator/health` | Health check usado pelo monitoramento |

## Estrutura

```
app/                      API Java 21 + Spring Boot 3
  src/main/java/...       controller, service e repositórios (memória e Firestore)
  Dockerfile              build multi-stage
infra/                    Terraform
  apis.tf                 habilita as APIs do projeto
  run.tf                  Artifact Registry, Firestore, service account e Cloud Run
  cicd.tf                 service account de deploy e Workload Identity Federation
  monitoring.tf           uptime check e alerta por e-mail
.github/workflows/        pipeline de CI/CD
```

## Como rodar localmente

Não precisa de conta no Google Cloud. Os dados ficam em memória.

```bash
cd app
mvn spring-boot:run

curl -X POST localhost:8080/api/links \
  -H 'Content-Type: application/json' \
  -d '{"url":"https://cloud.google.com/run"}'
```

## Como subir no Google Cloud

Pré-requisitos: uma conta no Google Cloud com faturamento ativo (o teste gratuito serve), o [gcloud CLI](https://cloud.google.com/sdk/docs/install) e o [Terraform](https://developer.hashicorp.com/terraform/install).

**1. Crie o projeto e faça login**

```bash
gcloud auth login
gcloud auth application-default login
gcloud projects create SEU-PROJETO-ID
gcloud billing projects link SEU-PROJETO-ID --billing-account=SUA-CONTA-DE-FATURAMENTO
```

**2. Crie a infraestrutura**

```bash
cd infra
cp terraform.tfvars.example terraform.tfvars   # preencha com o seu projeto e repositório
terraform init
terraform plan
terraform apply
```

No fim, o Terraform mostra `service_url`, `wif_provider` e `deployer_service_account`.

**3. Configure o GitHub**

Em *Settings → Secrets and variables → Actions → Variables*, crie:

| Variável | Valor |
|---|---|
| `GCP_PROJECT_ID` | ID do projeto |
| `GCP_REGION` | `us-central1` |
| `WIF_PROVIDER` | saída `wif_provider` do Terraform |
| `DEPLOYER_SA` | saída `deployer_service_account` do Terraform |

Nenhum desses valores é secreto. A segurança vem da regra do Workload Identity Federation, que só aceita tokens deste repositório.

**4. Faça o deploy**

Qualquer push na `main` roda o pipeline. Para rodar na hora, use *Actions → CI/CD → Run workflow*. O último passo do pipeline cria um link na API publicada e confere o redirecionamento.

**5. Teste**

```bash
URL=$(terraform -chdir=infra output -raw service_url)
curl -X POST "$URL/api/links" -H 'Content-Type: application/json' -d '{"url":"https://github.com"}'
```

## Custos

Com pouco tráfego, o laboratório fica dentro do nível gratuito do Google Cloud: o Cloud Run escala até zero, o Firestore tem cota diária gratuita e o Artifact Registry guarda só as imagens recentes. Mesmo assim, crie um **alerta de orçamento** em *Faturamento → Orçamentos e alertas* (por exemplo, R$ 10) antes de começar.

## Como apagar tudo

```bash
cd infra
terraform destroy
```

## Decisões técnicas

- **Cloud Run em vez de VM:** não tem servidor para manter, o HTTPS vem pronto e o custo fica perto de zero quando ninguém acessa.
- **Firestore em vez de Cloud SQL:** o Cloud SQL cobra por hora mesmo parado. Para um encurtador, que só faz leitura e escrita por chave, um banco de documentos resolve melhor.
- **Workload Identity Federation:** uma chave JSON no GitHub poderia vazar e dar acesso ao projeto. Com o OIDC, a credencial dura alguns minutos e só funciona para este repositório.
- **Terraform ignora a imagem do Cloud Run:** a infraestrutura é do Terraform, mas a versão da aplicação é do pipeline. Assim os dois não brigam a cada deploy.

## Autor

Cauã Diniz · [LinkedIn](https://www.linkedin.com/in/cauadiniz/) · [GitHub](https://github.com/cauaadev)
