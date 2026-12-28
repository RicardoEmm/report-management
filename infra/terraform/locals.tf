locals {
  prefix = "${var.project_name}-${var.environment}"

  jar = "${path.module}/../../expense-report-app/target/report.jar"
  pkg = "org.ricardoemm.expense.report.handler"

  lambdas = {
    HealthHandler = {
      method  = "GET",
      path    = "/health"
      handler = "${local.pkg}.HealthHandler"
    }
  }
}
