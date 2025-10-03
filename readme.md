# Subir Redis localmente
sudo docker compose up

# Conectar localmente no redis
sudo docker exec -it 8010e8df3a70 redis-cli

# Comandos simples
keys *
set chave valor
del chave
get chave