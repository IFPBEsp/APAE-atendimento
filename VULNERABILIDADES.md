# Relatório de Revisão de Dependências e Vulnerabilidades - APAE Atendimento

## 1. Resumo das Correções
- **Frontend:** O `pnpm-lock.yaml` foi totalmente regenerado e validado de forma consistente com os manifests do projeto (`axios`, `next`, `react-pdf`, `pnpm`, etc.).
- **Backend:** Atualizadas as versões gerenciadas pelo Spring Boot e pacotes críticos.

## 2. Exceções Temporárias em `.trivyignore` (Spring MVC)
As seguintes CVEs associadas ao `spring-webmvc` foram mantidas temporariamente no `.trivyignore`:
- **`CVE-2026-47884` exp:2027-05-31 (Severidade vendor: MEDIUM):** Vulnerabilidade em XsltView. A linha comunitária (OSS) não possui patch na versão 6.2.x (o backport está restrito a suporte comercial na 6.2.20, sendo a correção OSS padrão na 7.0.9 / Spring Boot 4.x). A aplicação atua estritamente como API REST JSON, não utilizando renderização de views via XsltView.
- **`CVE-2026-47890` exp:2027-05-31 (Severidade vendor: LOW):** Vulnerabilidade em Server-Sent Events (SSE) com view rendering. Sem correção OSS na linha 6.2.x. A aplicação não utiliza SSE integrado a views.

## 3. Validação de Testes e Imagens Finais
- **Testes Backend:** Suíte completa executada sem `-DskipTests` (173 testes executados com 0 falhas, `BUILD SUCCESS`).
- **Scan de Imagem (Trivy Image):** Validado nas imagens finais produzidas pelos Dockerfiles da aplicação (aplicação com `0` vulnerabilidades).
