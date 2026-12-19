# 🐾 Clínica Veterinária

Sistema web para gerenciamento de uma **clínica veterinária pública**, desenvolvido em Java com Spring Boot. O projeto centraliza o cadastro de usuários e animais, os prontuários, os agendamentos e o histórico de consultas, com controle de acesso por perfil e emissão de relatórios em PDF.

Projeto acadêmico desenvolvido em dupla na disciplina de **Desenvolvimento de Aplicações Web I (DAW I)**, do curso de Análise e Desenvolvimento de Sistemas do IFTM.

![Java](https://img.shields.io/badge/Java-26-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.1-6DB33F?logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-6DB33F?logo=springsecurity&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-005F0F?logo=thymeleaf&logoColor=white)
![HTMX](https://img.shields.io/badge/HTMX-4.0.0-3366CC?logo=htmx&logoColor=white)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-4.3.3-06B6D4?logo=tailwindcss&logoColor=white)
![JasperReports](https://img.shields.io/badge/JasperReports-7.0.6-CE1126)
![Status](https://img.shields.io/badge/Status-Conclu%C3%ADdo-brightgreen)

[Telas da aplicação](#telas-da-aplicação) · [Funcionalidades](#-funcionalidades) · [Como executar](#-como-executar)

## Telas da aplicação

As capturas mostram a interface de um tutor com dados fictícios.

### Página inicial

Menu de navegação do tutor com acesso a animais, prontuários, agendamentos e consultas.

![Página inicial da Clínica Veterinária com os atalhos de atendimento](docs/imagens/inicio.png)

### Animais cadastrados

Cadastro dos animais do tutor com acesso a prontuários e ações por registro.

![Listagem dos animais do tutor com opções de pesquisa e ações por registro](docs/imagens/animais.png)

### Agendamentos

Lista de horários, motivos e situações dos agendamentos, com opções para remarcar ou cancelar os pendentes.

![Lista de agendamentos com animal, veterinário, data e situação](docs/imagens/agendamentos.png)

## 🎯 Objetivo

Organizar o fluxo de atendimento veterinário, desde o cadastro do animal até o registro da consulta, garantindo que cada usuário tenha acesso somente às operações e aos dados permitidos pelo seu perfil.

Por se tratar de uma clínica pública, o sistema não possui controle de pagamentos ou cobrança de consultas.

## ✨ Funcionalidades

### Cliente (tutor)

- Cadastrar, pesquisar, editar e inativar seus próprios animais.
- Informar alergias, doenças preexistentes e observações durante o cadastro.
- Consultar os prontuários e o histórico de atendimentos dos seus animais.
- Agendar, remarcar e cancelar consultas pendentes.
- Gerar relatórios em PDF de um animal ou de todos os seus animais ativos.

### Veterinário

- Consultar animais e respectivos prontuários.
- Atualizar informações clínicas dos prontuários.
- Visualizar a própria agenda e cancelar agendamentos pendentes.
- Realizar atendimentos, registrando diagnóstico e tratamento.
- Consultar o histórico clínico e editar ou inativar as consultas de sua responsabilidade.
- Gerar relatórios individuais de animais ou gerais por cliente.

### Administrador

- Cadastrar, pesquisar, editar e inativar usuários.
- Gerenciar contas com os perfis de cliente, veterinário e administrador.
- Consultar animais, prontuários, agendamentos e consultas.
- Emitir relatórios de animais e de clientes.
- Acessar dados clínicos em modo de leitura, sem alterar prontuários ou consultas.

Todos os perfis possuem autenticação por e-mail, opção de troca da própria senha e interface com menus adaptados às permissões do usuário.

## 📋 Regras de negócio

| Área | Regra |
|---|---|
| Animais | Cada animal pertence a um tutor e possui um prontuário criado automaticamente. |
| Prontuário | Representa o estado atual de saúde. Depois do cadastro inicial, somente veterinários podem alterar os dados clínicos. |
| Agendamento | Somente o cliente pode agendar para seus próprios animais. |
| Horários | Atendimentos de 30 minutos, de segunda a sexta, com início entre 08:00 e 18:00. Datas passadas não são aceitas. |
| Conflitos | O back-end verifica sobreposições de agendamentos pendentes para o mesmo animal ou veterinário. |
| Remarcação | Altera o horário do mesmo agendamento, preservando seu identificador. |
| Atendimento | Somente o veterinário responsável pode realizar um agendamento pendente. |
| Consulta | O registro da consulta e a alteração do agendamento para REALIZADO ocorrem na mesma transação. |
| Exclusão lógica | Registros inativados são preservados no banco. A inativação de animais ou veterinários também afeta seus agendamentos. |
| Histórico | Exibe apenas consultas ativas, da mais recente à mais antiga. |

Fluxo de atendimento:

```mermaid
flowchart LR
    A[Cliente agenda] --> B[Pendente]
    B -->|Remarcar| B
    B -->|Cancelar| C[Cancelado]
    B -->|Veterinário atende| D[Realizado]
    D --> E[Consulta registrada]
```

## 🔐 Segurança

- Autenticação com **Spring Security** e controle de acesso baseado em papéis.
- Autorização por rota e verificação de propriedade dos recursos na camada de serviços.
- Armazenamento de senhas com hash **Argon2** e validação de senha.
- Proteção CSRF integrada às requisições HTMX.
- Troca de senha mediante confirmação da senha atual.
- Cookies de sessão com `Secure`, `HttpOnly` e `SameSite=Lax`.
- HTTPS no ambiente de desenvolvimento, com redirecionamento da porta 8080 para 8443.
- Bloqueio de autoinativação do administrador.
- Logs de validação sem registrar os valores sensíveis rejeitados.

## 📄 Relatórios em PDF

A aplicação utiliza JasperReports para gerar relatórios diretamente pelo navegador:

| Relatório | Conteúdo |
|---|---|
| Animal individual | Dados do animal, tutor, prontuário e histórico de consultas. |
| Animais do cliente | Lista de animais ativos de um cliente e seus respectivos históricos de consultas. |

O histórico de consultas é implementado como um **subrelatório reutilizável**, que apresenta a data do atendimento, o veterinário, o diagnóstico e o tratamento.

Os modelos JRXML e seus arquivos Jasper compilados estão em `clinicaveterinaria/src/main/resources/relatorios/`. Os dados são obtidos pelos serviços e repositórios JPA, respeitando o perfil autenticado.

## 🚀 Tecnologias utilizadas

| Camada | Tecnologias |
|---|---|
| Back-end | Java 26, Spring Boot 4.1.1, Spring MVC |
| Persistência | Spring Data JPA, Hibernate, PostgreSQL e Flyway |
| Segurança | Spring Security, Argon2, Bouncy Castle e Passay |
| Front-end | HTML, CSS, JavaScript, Thymeleaf, HTMX 4.0.0, Tailwind CSS 4.3.3 e Alpine.js |
| Interface | SweetAlert2, componentes reutilizáveis e layout responsivo |
| Relatórios | JasperReports 7.0.6 |
| Validação | Jakarta Bean Validation e validadores personalizados |
| Ferramentas | Maven Wrapper (Maven 3.10.0), Lombok, Log4j2, Git e GitHub |

## 🏗️ Arquitetura

A aplicação segue o padrão **MVC**, com separação de responsabilidades em camadas e organização dos pacotes por funcionalidade (*package-by-feature*).

```text
Navegador → Controller → Service → Repository → PostgreSQL
    ↑           │
    └── Thymeleaf / fragmentos HTMX
```

- **Controller:** recebe as requisições HTTP, valida os DTOs e seleciona as views.
- **Service:** centraliza regras de negócio, autorização por escopo e transações.
- **Repository:** realiza consultas e operações de persistência com Spring Data JPA.
- **Entity e DTO:** representam o domínio e transportam dados entre as camadas, respectivamente.
- **View:** renderiza páginas e fragmentos com Thymeleaf, atualizados parcialmente por HTMX.

### Estrutura do projeto

```text
ClinicaVeterinaria/
├── LICENSE
├── README.md
└── clinicaveterinaria/
    ├── .mvn/
    ├── mvnw
    ├── mvnw.cmd
    ├── pom.xml
    └── src/main/
        ├── java/com/example/trabalho/clinicaveterinaria/
        │   ├── ClinicaveterinariaApplication.java
        │   ├── agendamento/
        │   ├── animal/
        │   ├── consulta/
        │   ├── prontuario/
        │   ├── usuario/
        │   ├── relatorio/
        │   ├── common/             # Enums e exceções
        │   └── core/               # Segurança, validação, relatórios e recursos web
        └── resources/
            ├── application.properties
            ├── application-dev.properties
            ├── application-prod.properties
            ├── db/migration/       # Scripts de evolução do banco
            ├── relatorios/         # JRXML e Jasper compilados
            ├── static/             # CSS, JS, imagens e fontes
            └── templates/          # Views e fragmentos Thymeleaf
```

### Modelo de dados

```mermaid
erDiagram
    USUARIO ||--o{ ANIMAL : "tutor"
    ANIMAL ||--|| PRONTUARIO : "possui"
    ANIMAL ||--o{ AGENDAMENTO : "possui"
    USUARIO ||--o{ AGENDAMENTO : "veterinário"
    AGENDAMENTO ||--o| CONSULTA : "gera"
```

O Flyway gerencia a criação e a evolução do esquema do banco de dados. Um agendamento pode gerar no máximo uma consulta, garantindo a unicidade do atendimento por meio de uma restrição no banco.

## 💻 Como executar

### Pré-requisitos

- JDK 26 e Git.
- PostgreSQL em execução.
- Conexão com a internet para baixar as dependências na primeira execução.

O projeto inclui o Maven Wrapper. Uma IDE com suporte a Java, como VS Code, IntelliJ IDEA ou Eclipse, é opcional.

### 1. Clonar o repositório

```bash
git clone https://github.com/JoaoGabrielRochaSilva/ClinicaVeterinaria.git
cd ClinicaVeterinaria/clinicaveterinaria
```

### 2. Configurar o PostgreSQL

Crie o banco `clinicaveterinaria` no PostgreSQL:

```sql
CREATE DATABASE clinicaveterinaria;
```

Configure um usuário do PostgreSQL com acesso ao banco e permissão para executar as migrations. As configurações de desenvolvimento estão em `src/main/resources/application-dev.properties`.

Para manter as credenciais fora do código-fonte, configure as variáveis de ambiente:

| Variável | Valor esperado |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/clinicaveterinaria` |
| `SPRING_DATASOURCE_USERNAME` | Seu usuário do PostgreSQL |
| `SPRING_DATASOURCE_PASSWORD` | Sua senha do PostgreSQL |
| `SSL_KEY_STORE_PASSWORD` | Senha do keystore local, criado no próximo passo |

As variáveis podem ser definidas na configuração de execução da IDE ou no ambiente do terminal. O Flyway criará as tabelas ao iniciar a aplicação pela primeira vez.

### 3. Configurar HTTPS local

O perfil `dev` exige um certificado local. O keystore não é versionado, por segurança. Na pasta que contém o `pom.xml`, execute:

```bash
keytool -genkeypair -alias tomcat -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore src/main/resources/keystore.p12 -validity 365 -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1"
```

Defina a variável `SSL_KEY_STORE_PASSWORD` com a mesma senha informada ao criar o keystore. O arquivo `.env.example` mostra a variável esperada; caso use um arquivo `.env` local, configure a IDE para carregá-lo ou exporte as variáveis no terminal (o Maven não carrega esse arquivo automaticamente).

> Nunca versione senhas, arquivos `.env` ou keystores. Use o certificado autoassinado apenas no ambiente local.

### 4. Iniciar a aplicação

Com as variáveis de ambiente definidas, execute um dos comandos abaixo.

**Linux e macOS**

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

**Windows (PowerShell)**

```powershell
.\mvnw.cmd spring-boot:run
```

Também é possível executar a classe `ClinicaveterinariaApplication.java` pela IDE, com as mesmas variáveis de ambiente.

Acesse [https://localhost:8443](https://localhost:8443). O navegador poderá exibir um aviso por causa do certificado autoassinado criado localmente. Confirme que se trata do certificado que você gerou.

O endereço `http://localhost:8080` redireciona para HTTPS.

### 5. Cadastrar o primeiro administrador

Em um banco novo, é necessário criar a primeira conta administrativa manualmente:

1. Execute a aplicação uma vez para aplicar as migrations.
2. Pela IDE, execute o método `main` da classe `core.security.GeradorSenha` e informe uma senha de teste forte.
3. Copie o hash completo gerado (incluindo o prefixo `{argon2}`).
4. Execute o SQL abaixo no banco local, substituindo os valores de exemplo:

```sql
INSERT INTO usuario (nome, email, senha, permissao, status)
VALUES ('Administrador', 'admin@example.invalid', 'HASH_GERADO_LOCALMENTE', 'ADM', 'ATIVO');
```

Faça login com o e-mail escolhido e a senha que você informou ao utilitário, não com o hash. A partir da conta de administrador, cadastre as demais contas pela interface.

## 📚 Conceitos aplicados

- Desenvolvimento web full stack com arquitetura MVC e renderização no servidor.
- Modelagem relacional e mapeamento objeto-relacional.
- Validação de entrada, DTOs com Java Records e tratamento de exceções.
- Transações, paginação, ordenação e exclusão lógica.
- Autenticação, autorização, proteção CSRF e HTTPS.
- Interfaces responsivas com atualizações parciais de HTML.
- Relatórios PDF com relacionamento 1:N e subrelatórios reutilizáveis.
- Versionamento de código e desenvolvimento colaborativo com Git e GitHub.

## 📈 Status

✅ Trabalho acadêmico concluído, apresentado e avaliado com nota máxima.

Os fluxos de negócio, segurança e geração de relatórios foram validados manualmente durante o desenvolvimento. A automação de testes e a implantação em um ambiente de produção ficam como possíveis evoluções do projeto.

Use dados fictícios nas demonstrações. A aplicação é um projeto acadêmico e não foi validada para operação clínica em produção.

## 👥 Desenvolvedores

- [João Gabriel Rocha Silva](https://github.com/JoaoGabrielRochaSilva)
- [Enzo de Tharso](https://github.com/EnzoDeTharso)

**Instituição:** Instituto Federal do Triângulo Mineiro (IFTM) — Campus Uberaba Parque Tecnológico  
**Curso:** Análise e Desenvolvimento de Sistemas  
**Disciplina:** Desenvolvimento de Aplicações Web I  
**Professor:** Rafael Godoi Orbolato  
**Ano:** 2026

## 📝 Licença

Distribuído sob a licença [MIT](LICENSE).
