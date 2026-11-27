# AluraFood - Infraestrutura AWS com CDK

Infraestrutura como código, em Java com AWS CDK, para publicar o microsserviço de pedidos do AluraFood no **Amazon ECS com Fargate**, usando um banco **MySQL no RDS**.

## Recursos criados

| Stack | Recursos |
|---|---|
| `Vpc` | VPC em até 3 zonas de disponibilidade, com sub-redes públicas e privadas |
| `Cluster` | Cluster ECS `cluster-alura-food` |
| `Rds` | MySQL 8 (db.t3.micro) em sub-rede privada, com credenciais geradas no Secrets Manager e acesso restrito à VPC |
| `Service` | Serviço Fargate com Application Load Balancer público, logs no CloudWatch, circuit breaker com rollback e auto scaling por CPU (70%) e memória (65%), de 1 a 3 tarefas |

A senha do banco não passa por parâmetro nem por output: o ECS lê usuário e senha direto do Secrets Manager e injeta no container como `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`.

## Pré-requisitos

- Java 17+ e Maven
- AWS CLI configurada com uma conta e região
- AWS CDK CLI (`npm install -g aws-cdk`) e `cdk bootstrap` executado na conta

## Comandos

```bash
mvn test        # testes das stacks
cdk synth       # gera os templates do CloudFormation
cdk deploy --all
cdk destroy --all
```

A imagem publicada é `leonardogarconi/pedidos-ms`, gerada a partir do módulo `pedidos` do repositório [alurafood](https://github.com/garconi-leonardo/alurafood).
