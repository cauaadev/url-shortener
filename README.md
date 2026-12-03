# URL Shortener

Encurtador de links hospedado em ambiente de nuvem do Google. A aplicação roda no Cloud Run com dados no Firestore, a infraestrutura é provisionada com Terraform e o deploy é automatizado com GitHub Actions.

API em produção em `https://url-shortener-caua.web.app`. Exemplo de link gerado: [url-shortener-caua.web.app/MPQ5grJ](https://url-shortener-caua.web.app/MPQ5grJ)

## Arquitetura

<p align="center">
  <img src="docs/arquitetura.svg" alt="Arquitetura do URL Shortener" width="100%"/>
</p>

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

## Como usar

Criar um link curto:

```bash
curl -X POST https://url-shortener-caua.web.app/api/links \
  -H "Content-Type: application/json" \
  -d '{"url": "https://github.com/cauaadev"}'
```

Resposta:

```json
{
  "code": "MPQ5grJ",
  "shortUrl": "https://url-shortener-caua.web.app/MPQ5grJ",
  "url": "https://github.com/cauaadev",
  "clicks": 0,
  "createdAt": "2026-12-02T23:15:42.118Z"
}
```

Abrir o `shortUrl` no navegador leva ao endereço original. Para consultar os cliques:

```bash
curl https://url-shortener-caua.web.app/api/links/MPQ5grJ
```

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
  hosting.tf              Firebase Hosting com o domínio público
.github/workflows/        pipeline de CI/CD
```

## Stack

<img src="https://img.shields.io/badge/GOOGLE_CLOUD-161b22?style=for-the-badge&logo=googlecloud&logoColor=4285F4" alt="Google Cloud"/> <img src="https://img.shields.io/badge/CLOUD_RUN-161b22?style=for-the-badge&logo=googlecloud&logoColor=4285F4" alt="Cloud Run"/> <img src="https://img.shields.io/badge/FIRESTORE-161b22?style=for-the-badge&logo=firebase&logoColor=FFCA28" alt="Firestore"/> <img src="https://img.shields.io/badge/FIREBASE_HOSTING-161b22?style=for-the-badge&logo=firebase&logoColor=FFCA28" alt="Firebase Hosting"/> <img src="https://img.shields.io/badge/TERRAFORM-161b22?style=for-the-badge&logo=terraform&logoColor=844FBA" alt="Terraform"/> <img src="https://img.shields.io/badge/GITHUB_ACTIONS-161b22?style=for-the-badge&logo=githubactions&logoColor=2088FF" alt="GitHub Actions"/> <img src="https://img.shields.io/badge/DOCKER-161b22?style=for-the-badge&logo=docker&logoColor=2496ED" alt="Docker"/> <img src="https://img.shields.io/badge/JAVA_21-161b22?style=for-the-badge&logo=openjdk&logoColor=f89820" alt="Java 21"/> <img src="https://img.shields.io/badge/SPRING_BOOT-161b22?style=for-the-badge&logo=springboot&logoColor=6DB33F" alt="Spring Boot"/>
