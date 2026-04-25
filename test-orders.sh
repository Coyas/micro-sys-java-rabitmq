#!/bin/bash

ORDERS=(
  '{"orderId": 1, "customerName": "Alice",   "amount": 99.90}'
  '{"orderId": 2, "customerName": "Bob",     "amount": 250.00}'
  '{"orderId": 3, "customerName": "Charlie", "amount": 15.50}'
  '{"orderId": 4, "customerName": "Diana",   "amount": 780.00}'
  '{"orderId": 5, "customerName": "Edward",  "amount": 42.99}'
  '{"orderId": 6, "customerName": "Fiona",   "amount": 300.00}'
  '{"orderId": 7, "customerName": "George",  "amount": 5.00}'
  '{"orderId": 8, "customerName": "Helen",   "amount": 1200.00}'
  '{"orderId": 9, "customerName": "Ivan",    "amount": 67.30}'
  '{"orderId":10, "customerName": "Julia",   "amount": 89.00}'
)

echo "A enviar encomendas em loop infinito com 1s de intervalo..."
echo "Acompanhe em: http://localhost:15672 (guest/guest)"
echo "Ctrl+C para parar."
echo "---"

ID=1
while true; do
  for ORDER in "${ORDERS[@]}"; do
    # Substitui o orderId pelo ID sequencial global
    PAYLOAD=$(echo "$ORDER" | sed "s/\"orderId\": *[0-9]*/\"orderId\": $ID/")
    RESPONSE=$(curl -s -X POST http://localhost:8084/orders \
      -H "Content-Type: application/json" \
      -d "$PAYLOAD")
    echo "$RESPONSE"
    ID=$((ID + 1))
    #sleep 1
  done
done
