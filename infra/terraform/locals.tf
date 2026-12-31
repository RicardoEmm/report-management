locals {
  prefix = "${var.project_name}-${var.environment}"

  jar = "${path.module}/../../expense-report-app/target/report.jar"
  pkg = "org.ricardoemm.expense.report.handler"

  table_env = {
    TABLE_NAME = aws_dynamodb_table.reports.name
  }

  file_env = merge(local.table_env, {
    BUCKET_NAME = aws_s3_bucket.reports.bucket
  })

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
    DownloadFileHandler = {
      method      = "GET",
      path        = "/reports/{id}/file",
      handler     = "${local.pkg}.DownloadFileHandler"
      environment = local.file_env
    },
    GenerateFileHandler = {
      method      = "POST",
      path        = "/reports/{id}/file",
      handler     = "${local.pkg}.GenerateFileHandler"
      environment = local.file_env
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
      environment = local.file_env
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
