locals {
  prefix = "${var.project_name}-${var.environment}"

  jar = "${path.module}/../../expense-report-app/target/report.jar"
  pkg = "org.ricardoemm.expense.report.handler"

  table_env = {
    TABLE_NAME = aws_dynamodb_table.reports.name
  }

  lambdas = {
    HealthHandler = {
      method  = "GET",
      path    = "/health"
      handler = "${local.pkg}.HealthHandler"
    },
    CreateReportHandler = {
      method      = "POST",
      path        = "/reports",
      handler     = "${local.pkg}.CreateReportHandler"
      environment = local.table_env
    },
    GetReportHandler = {
      method      = "GET",
      path        = "/reports/{id}",
      handler     = "${local.pkg}.GetReportHandler"
      environment = local.table_env
    }
    ListReportsHandler = {
      method      = "GET",
      path        = "/reports",
      handler     = "${local.pkg}.ListReportsHandler"
      environment = local.table_env
    },
    UpdateReportHandler = {
      method      = "PUT",
      path        = "/reports/{id}",
      handler     = "${local.pkg}.UpdateReportHandler"
      environment = local.table_env
    },
    DeleteReportHandler = {
      method      = "DELETE",
      path        = "/reports/{id}",
      handler     = "${local.pkg}.DeleteReportHandler"
      environment = local.table_env
    },
    CreateExpenseHandler = {
      method      = "POST",
      path        = "/reports/{id}/expenses",
      handler     = "${local.pkg}.CreateExpenseHandler"
      environment = local.table_env
    },
    UpdateExpenseHandler = {
      method      = "PUT",
      path        = "/reports/{id}/expenses/{expenseId}",
      handler     = "${local.pkg}.UpdateExpenseHandler"
      environment = local.table_env
    },
    DeleteExpenseHandler = {
      method      = "DELETE",
      path        = "/reports/{id}/expenses/{expenseId}",
      handler     = "${local.pkg}.DeleteExpenseHandler"
      environment = local.table_env
    }
  }
}
