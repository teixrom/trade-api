# Trade API

API REST para operações de compra e venda de ativos.

Na venda, calcula o lucro baseado no preço médio de compra. Se houve lucro, cobra 20% de taxa. Se não, taxa zero.

## Endpoints

`POST /api/trades/buy` — registrar compra  
`POST /api/trades/sell` — registrar venda  
`GET /api/trades` — listar todas  
`GET /api/trades/{ativo}` — listar por ativo  

## Exemplos

```
curl -X POST http://localhost:8080/api/trades/buy \
  -H "Content-Type: application/json" \
  -d '{"assetName": "PETR4", "quantity": 100, "unitPrice": 25.50}'
```

```
curl -X POST http://localhost:8080/api/trades/sell \
  -H "Content-Type: application/json" \
  -d '{"assetName": "PETR4", "quantity": 50, "unitPrice": 30.00}'
```

Resposta:
```json
{
  "id": 2,
  "assetName": "PETR4",
  "type": "SELL",
  "quantity": 50,
  "unitPrice": 30.00,
  "totalValue": 1500.00,
  "totalTax": 45.00,
  "date": "2026-07-27T09:00:00"
}
```

## Rodar

```bash
cd projetos/trade-api
mvn spring-boot:run
```

## Testes

```bash
mvn test
```

### Cenários validados

| Cenário | Resultado |
|---|---|
| Listar vazio | `[]` |
| Comprar 100 PETR4 @ 25,50 | taxa 0, total 2550,00 |
| Comprar 50 VALE3 @ 60,00 | taxa 0, total 3000,00 |
| Vender 50 PETR4 @ 35,00 (lucro) | taxa 95,00 (20% de 475,00) |
| Vender 20 VALE3 @ 50,00 (prejuízo) | taxa 0 |
| Vender mais que o saldo | erro 400: "Saldo insuficiente" |
| Listar todas | 4 transações ordenadas |
| Listar por ativo | apenas transações do ativo |
| Validação (ativo vazio) | erro 400 com detalhe do campo |
| Erro interno | 500 genérico (logado no servidor) |
