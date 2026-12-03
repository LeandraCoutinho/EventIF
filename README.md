# EventIF — Sistema de Gestão de Eventos Acadêmicos

Sistema web para divulgação de eventos acadêmicos (semanas de curso, congressos, jornadas), gerenciamento de atividades, inscrições, controle de presença e emissão de certificados no âmbito do **IFCE — Campus Maracanaú**.

- **Disciplina:** Tópicos em Java para a Web (Prof. Corneli Gomes Furtado Júnior)
- **Integrantes:** *Informe aqui os nomes dos integrantes da equipe*
- **Vídeo explicativo:** *Adicione aqui o link do vídeo (YouTube não listado ou Google Drive)*

---

## Pré-requisitos

### Execução recomendada (Docker)
- Docker Desktop / Docker Engine com Docker Compose (`docker compose`)

### Execução manual (sem Docker)
- Java **21** (JDK 21)
- Maven **3.9+**
- MySQL **8.4+** (ou PostgreSQL com ajuste do driver e dialect)

---

## Como subir o projeto com Docker (Recomendado)

Na raiz do repositório, execute:

```bash
docker compose up --build
```

O `docker-compose.yml` sobe automaticamente:
1. O banco **MySQL 8.4** (`eventif-mysql`) na porta `3307` com healthcheck.
2. A aplicação **EventIF** (`eventif-app`) na porta `8080`, aplicando as migrations do Flyway e carregando os dados iniciais de demonstração.

Acesse no navegador:
- **URL:** `http://localhost:8080`

Para encerrar os containers:
```bash
docker compose down
```

---

## Como subir manualmente (sem Docker)

1. Crie o banco de dados no MySQL local:
   ```sql
   CREATE DATABASE eventif CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'eventif'@'localhost' IDENTIFIED BY 'eventif';
   GRANT ALL PRIVILEGES ON eventif.* TO 'eventif'@'localhost';
   FLUSH PRIVILEGES;
   ```
2. Configure as variáveis de ambiente (ou use os valores padrão de `application.properties`):
   - `DB_URL` (padrão: `jdbc:mysql://localhost:3307/eventif?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Fortaleza`)
   - `DB_USER` (padrão: `eventif`)
   - `DB_PASSWORD` (padrão: `eventif`)
3. Execute a aplicação:
   ```bash
   mvn spring-boot:run
   ```
4. Acesse `http://localhost:8080`.

---

## Usuários de teste (carregados na inicialização)

| Perfil | E-mail | Senha | O que testar |
|---|---|---|---|
| **Administrador** (`ROLE_ADMIN`) | `admin@ifce.edu.br` | `admin123` | CRUD de categorias e concessão/retirada do perfil `ORGANIZADOR` |
| **Organizador 1** (`ROLE_ORGANIZADOR`) | `carlos.mendes@ifce.edu.br` | `org123` | Eventos da SEMINFO, Jornada e Workshop Encerrado; atividades e presenças |
| **Organizador 2** (`ROLE_ORGANIZADOR`) | `ana.bezerra@ifce.edu.br` | `org123` | Congresso de Engenharia e evento em Rascunho; teste de 403 ao tentar editar evento de outro organizador |
| **Participante** (`ROLE_PARTICIPANTE`) | `aluno@ifce.edu.br` | `part123` | Inscrição/cancelamento em atividades, visualização de presença e emissão de certificado HTML/PDF do evento encerrado |

---

## Estrutura do projeto

Pacote base: `br.com.ifce.eventif`

- `config/` — `SecurityConfig` (Spring Security 6, `SecurityFilterChain`, `BCryptPasswordEncoder`, `UserDetailsService`), `DataInitializer` (seed inicial) e `GlobalControllerAdvice` / `ErrorPageController` (tratamento de 403/404 e dados globais do usuário autenticado).
- `entity/` — Entidades JPA (`Usuario`, `Perfil`, `Categoria`, `Evento`, `Atividade`, `Inscricao`) e enums (`StatusEvento`, `TipoAtividade`).
- `repository/` — Repositórios Spring Data JPA com consultas derivadas e paginação (`Pageable`).
- `service/` — Camada transacional com todas as regras de negócio (`RN01`–`RN07`, `EX02`, `EX03`, `RS05`, `RS06`).
- `controller/` — Controllers MVC finos sem regras de negócio (`EventoPublicoController`, `AuthController`, `ParticipanteController`, `OrganizadorEventoController`, `OrganizadorAtividadeController`, `AdminCategoriaController`, `AdminUsuarioController`).
- `dto/` — Formulários com Bean Validation e *view records* imutáveis para os templates Thymeleaf.
- `exception/` — Exceções de domínio (`CadastroInvalidoException`, `RegraNegocioException`, `RecursoNaoEncontradoException`, `AcessoNegadoRecursoException`).
- `src/main/resources/db/migration/` — Migration versionada do Flyway (`V1__cria_esquema_inicial.sql`).
- `src/main/resources/templates/` — Layout único com fragments (`fragments/layout.html`) e todas as telas Thymeleaf por perfil.

---

## Extras implementados

- **EX02:** Impedimento de inscrição em atividades com horários sobrepostos para o mesmo participante.
- **EX03:** Emissão do certificado em **PDF** (`GET /certificados/{eventoId}/pdf`) usando OpenPDF.
- **EX04:** Suíte de testes automatizados JUnit 5 (unitários das regras de negócio e integração com MockMvc/Spring Security/H2).

Para executar os testes automatizados:
```bash
mvn test
```
