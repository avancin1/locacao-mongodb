# Sistema de Locação de Veículos — MongoDB

## Sobre o projeto

Desenvolvemos este sistema para a avaliação C3 da disciplina de Banco de Dados da FAESA. A ideia é facilitar o controle de uma locadora de veículos, desde o cadastro de clientes e veículos até o registro das locações e a emissão de relatórios.

Na C2, utilizamos o PostgreSQL. Para a C3, adaptamos o acesso aos dados para o MongoDB, mantendo as principais funcionalidades do sistema. Usamos o driver oficial do Java e os comandos `find`, `insertOne`, `updateOne`, `deleteOne`, `deleteMany`, `countDocuments` e `aggregate`.

## Tecnologias utilizadas

- Java 17
- MongoDB 8.0 (funciona também com 6.0 e 7.0)
- MongoDB Java Driver (sync)
- Maven
- PostgreSQL (apenas para o script de migração do projeto C2)
- SQL Power Architect (diagrama relacional)

## Banco de dados

O banco `locadora` possui três coleções, com os mesmos nomes das tabelas do projeto C2:

| Coleção | Campos | Relacionamentos |
|---|---|---|
| `clientes` | `id_cliente` (PK), `nome`, `cpf` (único), `telefone`, `cnh` | — |
| `veiculos` | `id_veiculo` (PK), `placa` (única), `modelo`, `marca`, `ano`, `valor_diaria`, `disponivel` (`S`/`N`) | — |
| `locacoes` | `id_locacao` (PK), `id_cliente` (FK), `id_veiculo` (FK), `data_retirada`, `data_devolucao_prevista`, `data_devolucao`, `valor_total` | `id_cliente` → `clientes`, `id_veiculo` → `veiculos` |

Exemplo de documento da coleção `locacoes`:

```json
{
  "id_locacao": 1,
  "id_cliente": 1,
  "id_veiculo": 1,
  "data_retirada": "2026-09-01T00:00:00Z",
  "data_devolucao_prevista": "2026-09-04T00:00:00Z",
  "data_devolucao": "2026-09-04T00:00:00Z",
  "valor_total": 450.0
}
```

As coleções são criadas com validação de esquema (`$jsonSchema`) com os campos obrigatórios do diagrama, e com índices únicos nas chaves primárias, no CPF e na placa. Como o MongoDB não tem chave estrangeira, o próprio sistema confere se o cliente e o veículo existem antes de gravar uma locação e verifica se há locações vinculadas antes de remover um cliente ou veículo.

O diagrama relacional está na pasta `diagrama`.
## Funcionalidades

Ao iniciar, o sistema exibe o nome da aplicação, os integrantes do grupo e a quantidade de documentos de cada coleção. Em seguida, mostra o menu principal:

- **Relatórios**
  - *Locações por modelo de veículo* (sumarização): `$lookup` + `$group` por modelo, com total de locações, duração média em dias e soma do valor.
  - *Locações detalhadas* (junção): `$lookup` de `locacoes` com `clientes` e `veiculos`.
- **Inserir documentos:** escolha a coleção, informe cada campo e o documento é inserido. O sistema pergunta se deseja continuar inserindo.
- **Remover documentos:** escolha a coleção, veja a lista de documentos, selecione pelo ID e confirme. Se um cliente ou veículo tiver locações, o sistema avisa e pergunta se deseja remover também as locações vinculadas.
- **Atualizar documentos:** escolha a coleção, veja a lista, selecione pelo ID, informe os novos dados e o documento atualizado é exibido.
- **Sair**

## Como executar no Linux (Ubuntu/Debian)

1. Instalar Java, Maven e Git

```bash
sudo apt update
sudo apt install -y git openjdk-17-jdk maven
```

2. Instalar e iniciar o MongoDB

Opção A — pacote oficial (Ubuntu 22.04 ou 24.04):

```bash
sudo apt install -y gnupg curl
curl -fsSL https://www.mongodb.org/static/pgp/server-8.0.asc | \
  sudo gpg -o /usr/share/keyrings/mongodb-server-8.0.gpg --dearmor
echo "deb [ arch=amd64,arm64 signed-by=/usr/share/keyrings/mongodb-server-8.0.gpg ] https://repo.mongodb.org/apt/ubuntu $(lsb_release -cs)/mongodb-org/8.0 multiverse" | \
  sudo tee /etc/apt/sources.list.d/mongodb-org-8.0.list
sudo apt update
sudo apt install -y mongodb-org
sudo systemctl start mongod
sudo systemctl status mongod   # deve aparecer "active (running)"
```

Se algo mudar nesses comandos, siga o guia oficial: https://www.mongodb.com/docs/manual/administration/install-on-linux/

Opção B — Docker:

```bash
docker run -d --name mongo -p 27017:27017 mongo:8
```

3. Baixar o projeto

```bash
git clone https://github.com/avancin1/locacao-mongodb.git
cd locacao-mongodb
```

4. Configurar o arquivo .env

```bash
cp .env.example .env
nano .env
```

Com o MongoDB local sem senha, os valores padrão já funcionam:

```env
MONGO_URI=mongodb://localhost:27017
MONGO_DB=locadora
```

As variáveis `DB_URL`, `DB_USER` e `DB_PASSWORD` só são usadas pelo script de migração do PostgreSQL (passo 5, opção B).

Importante: o `.env` não deve ser enviado ao GitHub (já está no `.gitignore`).
5. Criar as coleções

Execute uma das opções abaixo, sempre a partir da pasta principal do projeto.

Opção A — criar as coleções do zero (com documentos de exemplo opcionais):

```bash
mvn -q compile exec:java -Dexec.mainClass=scripts.CriarColecoes
```

O script pergunta se pode apagar/recriar as coleções e se deseja inserir os documentos de exemplo.

Opção B — migrar os dados do projeto C2 (PostgreSQL → MongoDB):

Com o banco `locadora` do PostgreSQL da C2 em funcionamento (scripts em `sql/`) e o `.env` preenchido com os dados de acesso a ele:

```bash
mvn -q compile exec:java -Dexec.mainClass=scripts.MigrarPostgresParaMongo
```

O script conecta ao PostgreSQL, consulta as tabelas `clientes`, `veiculos` e `locacoes`, conecta ao MongoDB, cria uma coleção com o mesmo nome de cada tabela e insere um documento para cada registro.

> Atenção: as duas opções apagam e recriam as coleções. Executar de novo zera os dados do MongoDB.

6. Executar o sistema

```bash
export LC_ALL=C.UTF-8
mvn -q compile exec:java
```

Se aparecer "Não foi possível conectar ao MongoDB", confira se o serviço está ligado (`sudo systemctl start mongod`) e se o `.env` está na pasta de onde o comando foi executado.

## Conferindo os dados pelo mongosh (opcional)

```bash
mongosh locadora
db.clientes.find()
db.locacoes.countDocuments()
```

## Organização do projeto

```text
├── diagrama/                 Diagrama relacional (PDF)
├── sql/                      Scripts do banco relacional da C2 (origem da migração)
├── src/main/java/
│   ├── Principal.java        Classe principal (splash screen + menu principal)
│   ├── conexion/             Conexões com o MongoDB e com o PostgreSQL (migração)
│   ├── controller/           Comandos MongoDB de cada coleção (CRUD)
│   ├── interfaces/           Fluxos de inserir, remover e atualizar documentos
│   ├── model/                Classes Cliente, Veiculo e Locacao
│   ├── reports/              Relatórios (pipelines de agregação)
│   ├── scripts/              Scripts de criação das coleções e de migração
│   └── utils/                Menus, entrada de dados, formatação e splash screen
├── .env.example              Modelo de configuração
└── pom.xml                   Dependências e configuração do Maven
```

## Vídeo de apresentação

Link do vídeo: https://youtu.be/mfoIfnwiRXQ

## Integrantes

Ana Julia Alvarenga Avancini

Dayane Bernardo Rinaldi## Contribuições

## Contribuições
**Dayane Bernardo Rinaldi**
- Estrutura inicial do projeto (Maven, `.gitignore`, `.env.example`)
- Scripts SQL da C2 e diagrama relacional
- Conexão com o MongoDB e com o PostgreSQL (`conexion/`)
- Classes de modelo: Cliente, Veiculo e Locacao (`model/`)
- Utilitários de entrada, formulários, menus, tabelas e splash screen (`utils/`)
- Script de criação das coleções e script de migração PostgreSQL → MongoDB (`scripts/`)

**Ana Julia Alvarenga Avancini**
- Classes controladoras com os comandos MongoDB de cada coleção (`controller/`)
- Fluxos de inserir, remover e atualizar documentos (`interfaces/`)
- Listagens dos documentos para seleção
- Relatórios de sumarização e de junção (`reports/`)
- Classe principal com o menu do sistema (`Principal.java`)
- Documentação: README, roteiro de testes e registro de uso de IA


## Utilização de Inteligência Artificial

Registramos no arquivo `USO_IA.md` como utilizamos a inteligência artificial durante o desenvolvimento e a revisão do trabalho.

## Informações acadêmicas

Instituição: FAESA  
Disciplina: Banco de Dados  
Professor: Howard Roatti  
Projeto: Sistema de Locação de Veículos (C3 — MongoDB)
