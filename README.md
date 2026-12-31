# Expense Report API

Serverless API to record montly expense reports and export then to CSV, using Java 21, AWS Lambda, API Gateway, DynamoDB, S3 and Terraform.

## Architecture

```text
Client -> API Gateway -> Lambda -> DynamoDB
                                -> S3 (CSV files)
```

All lambdas share the same JAR; each one points to its own handler.

## Code layout

| Package             | Contents                         |
| ------------------- | -------------------------------- |
| `handler`           | Entry point of each lambda       |
| `service`           | Validation and business rules    |
| `repository`        | DynamoDB access                  |
| `storage`           | S3 access                        |
| `model`, `dto`      | Entities, requests and responses |
| `exception`, `util` | Errors, JSON and CSV             |

## Build

```bash
make build
```

This creates report.jar

## Deploy

Build first, then from terraform folder

```bash
terraform init
terraform plan -var-file="envs/dev.tfvars"
terraform apply -var-file="envs/dev.tfvars"
terraform destroy -var-file="envs/dev.tfvars" (to destroy all the resources from AWS).
```

## Endpoints

| Method | Path                                 | Description                        | Success |
| ------ | ------------------------------------ | ---------------------------------- | ------- |
| GET    | `/health`                            | Checks that the API responds       | 200     |
| POST   | `/reports`                           | Creates a report                   | 201     |
| GET    | `/reports?month=YYYY-MM`             | Lists the reports of a month       | 200     |
| GET    | `/reports/{id}`                      | Report with its expenses           | 200     |
| PUT    | `/reports/{id}`                      | Changes the title                  | 200     |
| DELETE | `/reports/{id}`                      | Deletes report, expenses and CSV   | 204     |
| POST   | `/reports/{id}/expenses`             | Adds an expense                    | 201     |
| PUT    | `/reports/{id}/expenses/{expenseId}` | Replaces an expense                | 200     |
| DELETE | `/reports/{id}/expenses/{expenseId}` | Deletes an expense                 | 204     |
| POST   | `/reports/{id}/file`                 | Generates the CSV in S3            | 201     |
| GET    | `/reports/{id}/file`                 | Download URL (valid for 5 minutes) | 200     |

Errors: 400 (validation), 404 (not found), 409 (conflict) and 500 (internal error).
