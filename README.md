# BsDnD - Sistema Bancário

## Sobre o Projeto

O BsDnD é um ecossistema bancário desenvolvido em Java e Spring Boot, concebido como
um **projeto de evolução contínua para estudo e aprofundamento técnico**.

O sistema expõe suas funcionalidades por meio de uma API REST completa, refletindo práticas reais.

O foco central deste repositório é a aplicação de princípios de engenharia
de software de nível corporativo, com ênfase em segurança, escalabilidade e manutenibilidade
através de padrões de design modernos e de uma Arquitetura Hexagonal.

---

## Funcionalidades Principais

### Interface API REST
- Endpoints RESTful: Suporte a operações de usuários, contas e transferências via HTTP.
- Segurança JWT: Proteção de rotas utilizando JSON Web Tokens.
- Tratamento Global de Exceções: Respostas padronizadas para erros de negócio e técnicos.


---

## Internacionalização (i18n)

O projeto é construído com suporte a múltiplos idiomas. Os textos e retornos do sistema utilizam **Resource Bundles** (`messages.properties`), centralizando as mensagens e facilitando a tradução ou alteração de diálogos sem a necessidade de modificar o código-fonte.

---

## Arquitetura Hexagonal e Princípios SOLID

O projeto adota a Arquitetura Hexagonal combinada aos princípios SOLID para isolar totalmente
as regras de negócio dos detalhes de infraestrutura. Toda comunicação com o mundo externo
ocorre estritamente via portas e adaptadores.

O sistema expõe suas funcionalidades por meio de uma API REST (Web), que se comunica com o núcleo do domínio apenas via portas. Essa estrutura garante baixo acoplamento, alta extensibilidade e impacto mínimo ao acoplar novas funcionalidades.

---

## Segurança Unificada

O sistema utiliza uma infraestrutura de segurança compartilhada:
- Contexto de Segurança Global: A API utiliza o SecurityContextHolder do Spring Security para gerenciar a identidade do usuário.
- Implementação de UserDetails: A entidade BankUser integra-se nativamente ao framework de segurança.
- Criptografia: Uso de BCrypt para armazenamento de senhas e proteção de dados sensíveis em memória.
- Filtros de Segurança: Validação de tokens Bearer para todas as requisições à API.

---

## Documentação da API REST

A API utiliza autenticação baseada em token.

Fluxo de Autenticação:
1. POST em /api/auth/login com CPF e senha.
2. Recebimento do JWT.
3. Inclusão do header "Authorization: Bearer <token>" em requisições subsequentes.

Endpoints Principais:
- POST /api/auth/login: Autenticação e geração de token.
- POST /api/users: Cadastro de novos usuários.
- GET /api/accounts: Listagem de contas do usuário autenticado.
- POST /api/transfers: Execução de transferências entre contas.

---

## Como Executar

### Pré-requisitos
- Docker com Docker Compose (suficiente para o Modo A).
- Java 17 ou superior e Maven 3.9 ou superior (Modo B).
- MySQL Server, somente se você não quiser usar o MySQL do Docker.

### Configuração
1. Clone o repositório.
2. Crie um arquivo .env na raiz do projeto com as seguintes variáveis:
   DB_NAME=bsdnd
   DB_USER=seu_usuario
   DB_PASSWORD=sua_senha
   JWT_SECRET=um_segredo_longo_para_assinar_tokens
3. Para usar o MySQL do Docker (Modos A e B abaixo), use `DB_USER=root`: o container cria apenas o usuário root, com a senha definida em `DB_PASSWORD`. Para usar um MySQL já instalado na sua máquina, crie o banco `bsdnd` nele.

### Execução

O `docker-compose.yml` usa **perfis**: o serviço da aplicação (`app`) só sobe quando o perfil `app` é pedido. Assim, o Docker e a sua IDE nunca disputam a porta 8080 por acidente.

**Modo A: tudo no Docker (não precisa de Java nem de MySQL instalados)**

```
docker compose --profile app up --build
```

Sobe MySQL, Adminer e a API. A API fica em `http://localhost:8080` e o Adminer em `http://localhost:8081`.

**Modo B: desenvolvimento (API pela IDE ou pelo Maven, banco no Docker)**

```
docker compose up -d
mvn spring-boot:run
```

O primeiro comando sobe apenas o MySQL (porta 3306) e o Adminer (porta 8081). A API roda na sua máquina, em `http://localhost:8080`.

**Para encerrar:** `docker compose --profile app down` (adicione `-v` para apagar também os dados do banco).

### Solução de problemas

**`Web server failed to start. Port 8080 was already in use.`** Algo já usa a porta 8080, normalmente o container `bsdnd-app` de uma execução anterior no Modo A. Pare-o com `docker compose --profile app stop app` e rode a API de novo. Para saber quem usa a porta no Windows: `netstat -ano | findstr :8080`.

---

## Testes Automatizados

O projeto utiliza JUnit 5 para testes de integração. A suíte de testes utiliza o perfil "test" com um banco de dados H2 em memória, garantindo isolamento total do ambiente de desenvolvimento.
Comando para execução: `mvn test`

---

## Autor

Jean da Cruz Silva
GitHub: https://github.com/jeaaanc
