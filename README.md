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
  - *