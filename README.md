# TaxEase

A Java 17 and Spring Boot 3 REST API for GST invoices and annual income tax.

Use Java 17 with Maven 3.9. Run `mvn test` to check startup using an in-memory test database.

See [Decisions](docs/DECISIONS.md), [Architecture](docs/ARCHITECTURE.md), [API Guide](docs/API.md), and the [Postman Collection](postman/TaxEase.postman_collection.json).

## MySQL Docker Container (Debian WSL)

Create and start (one-time):
```bash
docker run -d \
  --name taxease-mysql \
  -e MYSQL_ROOT_PASSWORD=root123 \
  -e MYSQL_DATABASE=taxease \
  -e MYSQL_USER=taxease \
  -e MYSQL_PASSWORD=taxease \
  -p 3306:3306 \
  -v taxease-mysql-data:/var/lib/mysql \
  mysql:8.4
```

Lifecycle commands:
```bash
docker start taxease-mysql
docker stop taxease-mysql
docker restart taxease-mysql
docker ps -a --filter name=taxease-mysql
docker logs -f taxease-mysql
docker exec -it taxease-mysql mysql -utaxease -ptaxease taxease
docker rm -f taxease-mysql
```
